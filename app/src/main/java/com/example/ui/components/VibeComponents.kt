package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.MoodVibe
import com.example.ui.theme.AvatarPairAarav
import com.example.ui.theme.AvatarPairElena
import com.example.ui.theme.AvatarPairKabir
import com.example.ui.theme.AvatarPairMaya
import com.example.ui.theme.AvatarPairYou
import com.example.ui.theme.AvatarPairZoe
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostedSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.accentColor
import java.io.File

fun resolveSceneDrawable(mediaKey: String): Int = when (mediaKey) {
  "night_cafe" -> R.drawable.img_scene_night_cafe
  "rooftop_jam" -> R.drawable.img_scene_rooftop_jam
  "study_desk" -> R.drawable.img_scene_study_desk
  "park_sunset" -> R.drawable.img_scene_park_sunset
  else -> R.drawable.img_scene_night_cafe
}

fun avatarGradientFor(userId: String): Pair<Color, Color> = when (userId) {
  CURRENT_USER_ID -> AvatarPairYou
  "friend_maya" -> AvatarPairMaya
  "friend_aarav" -> AvatarPairAarav
  "friend_zoe" -> AvatarPairZoe
  "friend_kabir" -> AvatarPairKabir
  "friend_elena" -> AvatarPairElena
  else -> AvatarPairAarav
}

fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
  val diffSec = ((targetMillis - nowMillis) / 1_000L).coerceAtLeast(0L)
  val hours = diffSec / 3_600L
  val minutes = (diffSec % 3_600L) / 60L
  val seconds = diffSec % 60L
  return if (hours > 0) {
    String.format("%02d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}

fun formatRelativeTime(timestampMillis: Long, nowMillis: Long): String {
  val diffMin = ((nowMillis - timestampMillis) / 60_000L).coerceAtLeast(0L)
  return when {
    diffMin < 1 -> "now"
    diffMin < 60 -> "${diffMin}m"
    diffMin < 1440 -> "${diffMin / 60}h"
    else -> "${diffMin / 1440}d"
  }
}

@Composable
fun VibeMediaImage(
  mediaKey: String,
  localImageUri: String?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val fallbackRes = resolveSceneDrawable(mediaKey)
  val model: Any = when {
    !localImageUri.isNullOrBlank() && File(localImageUri).exists() -> File(localImageUri)
    !localImageUri.isNullOrBlank() -> localImageUri
    else -> fallbackRes
  }
  val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
  AsyncImage(
    model = model,
    contentDescription = contentDescription,
    placeholder = previewPainter,
    error = previewPainter,
    contentScale = contentScale,
    modifier = modifier,
  )
}

@Composable
fun VibeAvatar(
  userId: String,
  initials: String,
  size: Dp = 44.dp,
  ringColor: Color? = null,
  isLit: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val pair = avatarGradientFor(userId)
  val borderColor = ringColor ?: Color.Transparent
  val ringWidth = if (ringColor != null) 2.5.dp else 0.dp

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .then(
        if (ringColor != null) Modifier.border(ringWidth, borderColor, CircleShape) else Modifier
      )
      .padding(if (ringColor != null) 3.dp else 0.dp)
      .clip(CircleShape)
      .background(
        Brush.linearGradient(
          colors = if (isLit) listOf(pair.first, pair.second)
          else listOf(FrostedSlate, GraphiteCard)
        )
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style = MaterialTheme.typography.labelLarge.copy(
        fontSize = (size.value * 0.34f).sp,
        fontWeight = FontWeight.Bold,
      ),
      color = if (isLit) TextOnNeon else TextSecondary,
    )
  }
}

@Composable
fun MoodPillBadge(
  mood: MoodVibe,
  modifier: Modifier = Modifier,
) {
  val color = mood.accentColor()
  Surface(
    modifier = modifier,
    color = color.copy(alpha = 0.16f),
    shape = RoundedCornerShape(999.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(text = mood.badge, fontSize = 11.sp)
      Text(
        text = mood.label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun CountdownChip(
  targetMillis: Long,
  nowMillis: Long,
  tint: Color = ElectricCyan,
  prefix: String? = null,
  modifier: Modifier = Modifier,
) {
  val text = formatCountdown(targetMillis, nowMillis)
  Surface(
    modifier = modifier,
    color = ObsidianBg.copy(alpha = 0.72f),
    shape = RoundedCornerShape(999.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(tint)
      )
      Text(
        text = if (prefix != null) "$prefix $text" else text,
        style = MonoTimerStyle.copy(fontSize = 11.sp),
        color = tint,
        maxLines = 1,
      )
    }
  }
}

private fun AppTab.icon(selected: Boolean): ImageVector = when (this) {
  AppTab.MAP -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
  AppTab.CHATS -> if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
  AppTab.CAMERA -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
  AppTab.STORIES -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
  AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.PersonOutline
}

@Composable
fun VibeBottomNavBar(
  currentTab: AppTab,
  unreadChats: Int,
  lockedCapsules: Int,
  onSelectTab: (AppTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 14.dp, vertical = 8.dp),
    shape = RoundedCornerShape(28.dp),
    color = ObsidianElevated.copy(alpha = 0.94f),
    border = androidx.compose.foundation.BorderStroke(1.dp, BorderHairline.copy(alpha = 0.8f)),
    tonalElevation = 8.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AppTab.entries.forEach { tab ->
        val selected = tab == currentTab
        val isCamera = tab == AppTab.CAMERA
        val badgeCount = when (tab) {
          AppTab.CHATS -> unreadChats
          AppTab.STORIES -> lockedCapsules
          else -> 0
        }
        val scale by animateFloatAsState(
          targetValue = if (selected) 1.06f else 1f,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          label = "nav_scale_${tab.name}",
        )
        val iconTint by animateColorAsState(
          targetValue = when {
            isCamera && selected -> TextOnNeon
            isCamera -> NeonLimeYellow
            selected -> NeonLimeYellow
            else -> TextSecondary
          },
          label = "nav_tint_${tab.name}",
        )

        Box(
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onSelectTab(tab) }
            .testTag("nav_tab_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          if (isCamera) {
            Box(
              modifier = Modifier
                .scale(scale)
                .size(46.dp)
                .clip(CircleShape)
                .background(
                  if (selected) NeonLimeYellow else FrostedSlate
                )
                .border(
                  width = 1.5.dp,
                  color = if (selected) ElectricCyan.copy(alpha = 0.8f) else NeonLimeYellow.copy(alpha = 0.65f),
                  shape = CircleShape,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = tab.icon(selected),
                contentDescription = tab.label,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
              )
            }
          } else {
            Column(
              modifier = Modifier.scale(scale),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Box {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) NeonLimeYellow.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                ) {
                  Icon(
                    imageVector = tab.icon(selected),
                    contentDescription = tab.label,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp),
                  )
                }
                if (badgeCount > 0) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .size(16.dp)
                      .clip(CircleShape)
                      .background(if (tab == AppTab.CHATS) CoralPulse else ElectricCyan),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = badgeCount.coerceAtMost(9).toString(),
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = TextOnNeon,
                    )
                  }
                }
              }
              Spacer(Modifier.height(1.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = 10.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) TextPrimary else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun VibeNavRail(
  currentTab: AppTab,
  unreadChats: Int,
  lockedCapsules: Int,
  onSelectTab: (AppTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    modifier = modifier,
    containerColor = ObsidianElevated,
    contentColor = TextPrimary,
  ) {
    Spacer(Modifier.height(16.dp))
    AppTab.entries.forEach { tab ->
      val selected = tab == currentTab
      val badgeCount = when (tab) {
        AppTab.CHATS -> unreadChats
        AppTab.STORIES -> lockedCapsules
        else -> 0
      }
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
        icon = {
          Box {
            Icon(
              imageVector = tab.icon(selected),
              contentDescription = tab.label,
            )
            if (badgeCount > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(if (tab == AppTab.CHATS) CoralPulse else ElectricCyan)
              )
            }
          }
        },
        label = { Text(tab.label) },
        colors = NavigationRailItemDefaults.colors(
          selectedIconColor = TextOnNeon,
          selectedTextColor = NeonLimeYellow,
          indicatorColor = NeonLimeYellow,
          unselectedIconColor = TextSecondary,
          unselectedTextColor = TextTertiary,
        ),
      )
    }
  }
}

@Composable
fun EmptyVibeState(
  icon: ImageVector,
  title: String,
  tip: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = GraphiteCard,
    border = androidx.compose.foundation.BorderStroke(1.dp, BorderHairline),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(ElectricCyan.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(26.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Text(
        text = tip,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(6.dp))
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onAction() },
          color = NeonLimeYellow,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = TextOnNeon,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
          )
        }
      }
    }
  }
}
