package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.StoryItem
import com.example.data.model.TimeCapsule
import com.example.ui.components.CountdownChip
import com.example.ui.components.EmptyVibeState
import com.example.ui.components.MoodPillBadge
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeMediaImage
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.VibeSnapUiState

@Composable
fun StoriesCapsulesScreen(
  state: VibeSnapUiState,
  onOpenStory: (StoryItem) -> Unit,
  onOpenCapsule: (TimeCapsule) -> Unit,
  onDropCapsule: () -> Unit,
  onOpenRealMoment: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeStories = state.stories.filter { it.expiresAtMillis > state.nowMillis }
  val lockedCount = state.capsules.count { !it.isUnlocked && it.unlockAtMillis > state.nowMillis }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Stories & Capsules",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
          )
          Text(
            text = "${activeStories.size} live stories • $lockedCount locked capsules",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onDropCapsule() }
            .testTag("drop_capsule_button"),
          color = NeonLimeYellow,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = TextOnNeon, modifier = Modifier.size(16.dp))
            Text("Capsule", style = MaterialTheme.typography.labelLarge, color = TextOnNeon)
          }
        }
      }
    }

    // 24h Stories Ring Strip
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Column(
            modifier = Modifier
              .width(74.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenRealMoment() }
              .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(GraphiteCard)
                .border(2.dp, Brush.sweepGradient(listOf(NeonLimeYellow, ElectricCyan, NeonLimeYellow)), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = "Add Real Moment Story", tint = NeonLimeYellow, modifier = Modifier.size(24.dp))
            }
            Text(
              text = "Real Now",
              style = MaterialTheme.typography.labelMedium,
              color = NeonLimeYellow,
              maxLines = 1,
            )
          }
        }
        items(activeStories, key = { it.id }) { story ->
          val author = state.friendById[story.authorId]
          val authorName = if (story.authorId == CURRENT_USER_ID) "You" else author?.displayName ?: "Friend"
          val ringColor = if (story.isViewed) BorderHairline else story.mood.accentColor()
          Column(
            modifier = Modifier
              .width(74.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenStory(story) }
              .padding(vertical = 4.dp)
              .testTag("story_ring_${story.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            VibeAvatar(
              userId = story.authorId,
              initials = if (story.authorId == CURRENT_USER_ID) "ME" else author?.initials ?: "VS",
              size = 64.dp,
              ringColor = ringColor,
            )
            Text(
              text = authorName,
              style = MaterialTheme.typography.labelMedium,
              color = if (story.isViewed) TextSecondary else TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Highlighted Real Moment Banner
    item {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .clip(RoundedCornerShape(22.dp))
          .clickable { onOpenRealMoment() }
          .testTag("stories_real_moment_banner"),
        shape = RoundedCornerShape(22.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, NeonLimeYellow.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier
            .background(
              Brush.horizontalGradient(
                listOf(NeonLimeYellow.copy(alpha = 0.12f), ElectricCyan.copy(alpha = 0.08f))
              )
            )
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(NeonLimeYellow),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TextOnNeon, modifier = Modifier.size(22.dp))
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "DAILY REAL MOMENT PROMPT",
              style = MonoTimerStyle.copy(fontSize = 10.sp),
              color = NeonLimeYellow,
            )
            Text(
              text = state.currentPrompt,
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Time-Capsules Section
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
          Text(
            text = "Time-Capsules",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
        }
        Text(
          text = "Tap locked cards to preview",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }

    if (state.capsules.isEmpty()) {
      item {
        EmptyVibeState(
          icon = Icons.Filled.HourglassTop,
          title = stringResource(R.string.empty_capsules_title),
          tip = stringResource(R.string.empty_capsules_tip),
          actionLabel = "Create Capsule",
          onAction = onDropCapsule,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    } else {
      val rows = state.capsules.chunked(2)
      items(rows) { pair ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          pair.forEach { capsule ->
            TimeCapsuleGridCard(
              capsule = capsule,
              authorName = if (capsule.authorId == CURRENT_USER_ID) "You" else state.friendById[capsule.authorId]?.displayName ?: "Friend",
              nowMillis = state.nowMillis,
              onClick = { onOpenCapsule(capsule) },
              modifier = Modifier.weight(1f),
            )
          }
          if (pair.size == 1) {
            Spacer(Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
private fun TimeCapsuleGridCard(
  capsule: TimeCapsule,
  authorName: String,
  nowMillis: Long,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val unlocked = capsule.isUnlocked || nowMillis >= capsule.unlockAtMillis
  val accent = if (unlocked) MintGlow else ElectricCyan

  Surface(
    modifier = modifier
      .aspectRatio(0.76f)
      .clip(RoundedCornerShape(22.dp))
      .clickable { onClick() }
      .testTag("capsule_card_${capsule.id}"),
    shape = RoundedCornerShape(22.dp),
    color = GraphiteCard,
    border = BorderStroke(1.2.dp, accent.copy(alpha = if (unlocked) 0.7f else 0.5f)),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      VibeMediaImage(
        mediaKey = capsule.mediaKey,
        localImageUri = capsule.localImageUri,
        contentDescription = capsule.title,
        modifier = Modifier
          .fillMaxSize()
          .then(if (!unlocked) Modifier.blur(20.dp) else Modifier),
      )

      // Frost veil on locked capsules
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            if (unlocked) {
              Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f)))
            } else {
              Brush.verticalGradient(
                listOf(
                  ObsidianBg.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.42f else 0.84f),
                  ObsidianBg.copy(alpha = 0.88f),
                )
              )
            }
          ),
      )

      // Top status pill
      Row(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (unlocked) {
          Surface(
            color = MintGlow.copy(alpha = 0.22f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, MintGlow),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(Icons.Filled.LockOpen, contentDescription = null, tint = MintGlow, modifier = Modifier.size(12.dp))
              Text("OPENED", style = MonoTimerStyle.copy(fontSize = 9.sp), color = MintGlow)
            }
          }
        } else {
          CountdownChip(
            targetMillis = capsule.unlockAtMillis,
            nowMillis = nowMillis,
            tint = ElectricCyan,
          )
        }
      }

      if (!unlocked) {
        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .size(48.dp)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.72f))
            .border(1.5.dp, ElectricCyan, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
        }
      }

      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        MoodPillBadge(mood = capsule.mood)
        Text(
          text = capsule.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "By $authorName",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
        )
      }
    }
  }
}
