package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.MoodVibe
import com.example.data.model.VibeZone
import com.example.ui.components.CountdownChip
import com.example.ui.components.VibeAvatar
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MintGlow
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.VibeSnapUiState
import kotlin.math.roundToInt

@Composable
fun VibeMapScreen(
  state: VibeSnapUiState,
  onSelectZone: (String?) -> Unit,
  onJoinZone: (String, MoodVibe) -> Unit,
  onToggleGhostMode: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedZone = state.zones.firstOrNull { it.id == state.nav.selectedZoneId }
  val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
  val pulse by pulseTransition.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.16f,
    animationSpec = infiniteRepeatable(
      animation = tween(2200, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_factor",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
  ) {
    // Stylized Privacy-First Approximate Zone Map Canvas (Zero exact GPS!)
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = 72.dp, bottom = 92.dp),
    ) {
      val widthPx = constraints.maxWidth.toFloat()
      val heightPx = constraints.maxHeight.toFloat()

      Canvas(modifier = Modifier.fillMaxSize()) {
        // Deep atmosphere radial glow
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF10202C), ObsidianBg),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.maxDimension * 0.72f,
          )
        )

        // Subtle radar rings around center
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        listOf(0.18f, 0.34f, 0.50f, 0.68f).forEach { factor ->
          drawCircle(
            color = ElectricCyan.copy(alpha = 0.08f),
            radius = size.minDimension * factor,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
          )
        }

        // Abstract stylized river / parkway vector lines (deliberately non-GPS)
        val roadColor = Color(0xFF1D2836)
        val strokeRoad = 14.dp.toPx()
        val riverPath = Path().apply {
          moveTo(0f, size.height * 0.55f)
          cubicTo(
            size.width * 0.32f, size.height * 0.42f,
            size.width * 0.65f, size.height * 0.64f,
            size.width, size.height * 0.46f,
          )
        }
        drawPath(
          path = riverPath,
          color = ElectricCyan.copy(alpha = 0.11f),
          style = Stroke(width = 34.dp.toPx()),
        )
        drawLine(
          color = roadColor,
          start = Offset(size.width * 0.14f, 0f),
          end = Offset(size.width * 0.52f, size.height),
          strokeWidth = strokeRoad * 0.55f,
        )
        drawLine(
          color = roadColor,
          start = Offset(size.width * 0.86f, 0f),
          end = Offset(size.width * 0.45f, size.height),
          strokeWidth = strokeRoad * 0.55f,
        )
        drawLine(
          color = roadColor.copy(alpha = 0.7f),
          start = Offset(0f, size.height * 0.28f),
          end = Offset(size.width, size.height * 0.22f),
          strokeWidth = 6.dp.toPx(),
        )

        // Draw approximate hangout zone halos
        state.zones.forEach { zone ->
          val zCenter = Offset(zone.normX * size.width, zone.normY * size.height)
          val zRadius = zone.radiusFactor * size.minDimension * (if (zone.id == selectedZone?.id) 1.12f else pulse)
          val zColor = zone.activeMood.accentColor()
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(zColor.copy(alpha = 0.24f), zColor.copy(alpha = 0.04f), Color.Transparent),
              center = zCenter,
              radius = zRadius,
            ),
            radius = zRadius,
            center = zCenter,
          )
          drawCircle(
            color = zColor.copy(alpha = if (zone.id == selectedZone?.id) 0.75f else 0.3f),
            radius = zRadius * 0.62f,
            center = zCenter,
            style = Stroke(width = 1.5.dp.toPx()),
          )
        }
      }

      // Interactive Zone Nodes
      state.zones.forEach { zone ->
        val nodeColor = zone.activeMood.accentColor()
        val isMeHere = zone.friendIds.contains(CURRENT_USER_ID) && !state.preferences.ghostMode
        val xPx = (zone.normX * widthPx).roundToInt()
        val yPx = (zone.normY * heightPx).roundToInt()

        Box(
          modifier = Modifier
            .offset { IntOffset(xPx - 78, yPx - 48) }
            .clickable { onSelectZone(zone.id) }
            .testTag("map_zone_${zone.id}"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = ObsidianElevated.copy(alpha = 0.92f),
              border = BorderStroke(
                width = if (isMeHere || zone.id == selectedZone?.id) 2.dp else 1.2.dp,
                color = if (isMeHere) NeonLimeYellow else nodeColor,
              ),
              tonalElevation = 6.dp,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(text = zone.zoneType.emoji, fontSize = 14.sp)
                Text(
                  text = zone.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                  color = TextPrimary,
                  maxLines = 1,
                )
              }
            }

            if (zone.friendIds.isNotEmpty()) {
              Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                zone.friendIds.take(3).forEach { uid ->
                  val initials = if (uid == CURRENT_USER_ID) "ME"
                  else state.friendById[uid]?.initials ?: "FR"
                  VibeAvatar(
                    userId = uid,
                    initials = initials,
                    size = 28.dp,
                    ringColor = if (uid == CURRENT_USER_ID) NeonLimeYellow else nodeColor,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Header overlay
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Vibe Map",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
          )
          Text(
            text = stringResource(R.string.privacy_zone_note),
            style = MaterialTheme.typography.bodySmall,
            color = ElectricCyan,
          )
        }
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onToggleGhostMode(!state.preferences.ghostMode) }
            .testTag("ghost_mode_toggle"),
          color = if (state.preferences.ghostMode) MintGlow.copy(alpha = 0.22f) else GraphiteCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(
            1.dp,
            if (state.preferences.ghostMode) MintGlow else BorderHairline,
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = if (state.preferences.ghostMode) Icons.Filled.VisibilityOff else Icons.Filled.MyLocation,
              contentDescription = stringResource(R.string.cd_ghost_mode),
              tint = if (state.preferences.ghostMode) MintGlow else TextPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (state.preferences.ghostMode) "Ghost ON" else "Ghost Off",
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
              color = if (state.preferences.ghostMode) MintGlow else TextPrimary,
            )
          }
        }
      }
    }

    // Selected Zone Bottom Card
    AnimatedVisibility(
      visible = selectedZone != null,
      enter = slideInVertically { it } + fadeIn(),
      exit = slideOutVertically { it } + fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(start = 16.dp, end = 16.dp, bottom = 104.dp),
    ) {
      if (selectedZone != null) {
        ZoneDetailCard(
          zone = selectedZone,
          state = state,
          onJoin = { mood -> onJoinZone(selectedZone.id, mood) },
          onClose = { onSelectZone(null) },
        )
      }
    }

    // Quick Zone Summary Pill when nothing selected
    if (selectedZone == null) {
      val myZone = state.zones.firstOrNull { it.friendIds.contains(CURRENT_USER_ID) }
      Surface(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(start = 16.dp, end = 16.dp, bottom = 106.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .clickable { onSelectZone(myZone?.id ?: state.zones.firstOrNull()?.id) },
        color = ObsidianElevated.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (state.preferences.ghostMode || myZone == null) {
                "Hidden in Ghost Mode"
              } else {
                "You're at ${myZone.zoneType.emoji} ${myZone.label}"
              },
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Tap any glowing bubble to switch zone",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
          if (!state.preferences.ghostMode && myZone != null) {
            CountdownChip(
              targetMillis = myZone.expiresAtMillis,
              nowMillis = state.nowMillis,
              tint = ElectricCyan,
              prefix = "EXP",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ZoneDetailCard(
  zone: VibeZone,
  state: VibeSnapUiState,
  onJoin: (MoodVibe) -> Unit,
  onClose: () -> Unit,
) {
  var pickMood by remember(zone.id) { mutableStateOf(state.preferences.activeMood) }
  val isMeHere = zone.friendIds.contains(CURRENT_USER_ID) && !state.preferences.ghostMode

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = ObsidianElevated.copy(alpha = 0.96f),
    border = BorderStroke(1.5.dp, zone.activeMood.accentColor().copy(alpha = 0.65f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(text = zone.zoneType.emoji, fontSize = 24.sp)
          Column {
            Text(zone.label, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(zone.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
        }
        IconButton(onClick = onClose) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CountdownChip(
          targetMillis = zone.expiresAtMillis,
          nowMillis = state.nowMillis,
          tint = zone.activeMood.accentColor(),
          prefix = "AUTO-EXP",
        )
        Text(
          text = "${zone.friendIds.size} here now",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
      }

      if (zone.friendIds.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(zone.friendIds) { uid ->
            val name = if (uid == CURRENT_USER_ID) "You" else state.friendById[uid]?.displayName ?: "Friend"
            val initials = if (uid == CURRENT_USER_ID) "ME" else state.friendById[uid]?.initials ?: "FR"
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(GraphiteCard)
                .border(1.dp, BorderHairline, RoundedCornerShape(999.dp))
                .padding(end = 10.dp, start = 4.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              VibeAvatar(userId = uid, initials = initials, size = 26.dp)
              Text(name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
          }
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(MoodVibe.entries) { mood ->
          val selected = mood == pickMood
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { pickMood = mood },
            color = if (selected) mood.accentColor().copy(alpha = 0.22f) else GraphiteCard,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (selected) mood.accentColor() else BorderHairline),
          ) {
            Text(
              text = "${mood.badge} ${mood.label}",
              style = MaterialTheme.typography.labelSmall,
              color = if (selected) mood.accentColor() else TextSecondary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      Button(
        onClick = { onJoin(pickMood) },
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("join_zone_button"),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = NeonLimeYellow,
          contentColor = TextOnNeon,
        ),
      ) {
        Text(
          text = if (isMeHere) "Refresh My 2h Timer" else "Set My Vibe Here (2h)",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
