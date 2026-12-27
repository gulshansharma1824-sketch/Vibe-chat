package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CURRENT_USER_HANDLE
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.CURRENT_USER_NAME
import com.example.data.model.MoodVibe
import com.example.data.model.Squad
import com.example.ui.components.CountdownChip
import com.example.ui.components.MoodPillBadge
import com.example.ui.components.VibeAvatar
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostedSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.LocalMoodTheme
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.VibeSnapUiState

@Composable
fun ProfileStreaksScreen(
  state: VibeSnapUiState,
  onSelectMood: (MoodVibe) -> Unit,
  onUseStreakFreeze: (String) -> Unit,
  onToggleBlurShield: (Boolean) -> Unit,
  onToggleAutoExpireZone: (Boolean) -> Unit,
  onToggleGhostMode: (Boolean) -> Unit,
  onToggleRealMomentAlerts: (Boolean) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val moodTheme = LocalMoodTheme.current
  val myZone = state.zones.firstOrNull { it.friendIds.contains(CURRENT_USER_ID) }
  val sentCount = state.messages.count { it.senderId == CURRENT_USER_ID } + 14
  val bestStreak = state.squads.maxOfOrNull { it.streakDays } ?: 0
  val displayName = state.userDisplayName.ifBlank { CURRENT_USER_NAME }
  val initials = displayName
    .split(" ")
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercaseChar().toString() }
    .ifBlank { "ME" }
  val subHandle = state.userEmail?.takeIf { it.isNotBlank() } ?: CURRENT_USER_HANDLE

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Hero profile card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = GraphiteCard,
        border = BorderStroke(1.2.dp, moodTheme.accent.copy(alpha = 0.55f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(
                listOf(moodTheme.accent.copy(alpha = 0.14f), Color.Transparent)
              )
            )
            .padding(20.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              VibeAvatar(
                userId = CURRENT_USER_ID,
                initials = initials,
                size = 68.dp,
                ringColor = moodTheme.accent,
              )
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.headlineMedium,
                  color = TextPrimary,
                )
                Text(
                  text = "$subHandle • ${state.preferences.activeMood.tagline}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
                MoodPillBadge(mood = state.preferences.activeMood)
              }
            }

            // Quick stats row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ProfileStatPill(label = "Snaps Sent", value = sentCount.toString(), accent = NeonLimeYellow, modifier = Modifier.weight(1f))
              ProfileStatPill(label = "Best Squad", value = "${bestStreak}d", accent = WarmAmber, modifier = Modifier.weight(1f))
              ProfileStatPill(
                label = "Vibe Zone",
                value = if (state.preferences.ghostMode || myZone == null) "Ghost" else myZone.zoneType.emoji,
                accent = ElectricCyan,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    // Mood Status Selector
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Mood Theme & Status", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(MoodVibe.entries) { mood ->
            val selected = mood == state.preferences.activeMood
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onSelectMood(mood) }
                .testTag("profile_mood_${mood.name.lowercase()}"),
              color = if (selected) mood.accentColor().copy(alpha = 0.22f) else GraphiteCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.2.dp, if (selected) mood.accentColor() else BorderHairline),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(mood.badge, fontSize = 13.sp)
                Text(
                  text = mood.label,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) mood.accentColor() else TextPrimary,
                )
              }
            }
          }
        }
      }
    }

    // Squad Streak Trackers
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(20.dp))
        Text("Squad Streak Tracker", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
      }
    }

    items(state.squads, key = { it.id }) { squad ->
      SquadStreakCard(
        squad = squad,
        state = state,
        onUseFreeze = { onUseStreakFreeze(squad.id) },
      )
    }

    // Privacy Shield Controls
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Privacy Shield Controls",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
          )
          PrivacyToggleRow(
            icon = Icons.Filled.Security,
            title = "Anti-Screenshot Blur Shield",
            subtitle = "Require Hold-to-Reveal on every incoming snap",
            checked = state.preferences.blurShieldAlwaysOn,
            onCheckedChange = onToggleBlurShield,
          )
          PrivacyToggleRow(
            icon = Icons.Filled.Schedule,
            title = "Auto-Expire Vibe Zone (2h)",
            subtitle = "Clear hangout bubble automatically after 2 hours",
            checked = state.preferences.autoExpireZone,
            onCheckedChange = onToggleAutoExpireZone,
          )
          PrivacyToggleRow(
            icon = Icons.Filled.VisibilityOff,
            title = "Ghost Mode",
            subtitle = "Hide from Vibe Map hangout zones completely",
            checked = state.preferences.ghostMode,
            onCheckedChange = onToggleGhostMode,
          )
          PrivacyToggleRow(
            icon = Icons.Filled.NotificationsActive,
            title = "Daily Real Moment Alert",
            subtitle = "One gentle nudge per day for authentic check-ins",
            checked = state.preferences.realMomentAlerts,
            onCheckedChange = onToggleRealMomentAlerts,
          )
        }
      }
    }

    // Account sign-out button
    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("sign_out_button"),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, BorderHairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Logout,
          contentDescription = stringResource(R.string.auth_sign_out),
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.auth_sign_out),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun ProfileStatPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = ObsidianBg.copy(alpha = 0.6f),
    border = BorderStroke(1.dp, BorderHairline),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MonoTimerStyle.copy(fontSize = 18.sp),
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}

@Composable
private fun SquadStreakCard(
  squad: Squad,
  state: VibeSnapUiState,
  onUseFreeze: () -> Unit,
) {
  val doneCount = squad.snappedTodayMemberIds.size
  val total = squad.memberIds.size
  val freezeActive = squad.isFreezeActive

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = GraphiteCard,
    border = BorderStroke(
      width = 1.2.dp,
      color = when {
        freezeActive -> ElectricCyan.copy(alpha = 0.7f)
        doneCount == total -> MintGlow.copy(alpha = 0.6f)
        else -> WarmAmber.copy(alpha = 0.45f)
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(squad.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
          Text(
            text = "$doneCount/$total members snapped in last 24h",
            style = MaterialTheme.typography.bodySmall,
            color = if (doneCount == total) MintGlow else TextSecondary,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = if (freezeActive) Icons.Filled.AcUnit else Icons.Filled.LocalFireDepartment,
              contentDescription = null,
              tint = if (freezeActive) ElectricCyan else WarmAmber,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "${squad.streakDays}",
              style = MonoTimerStyle.copy(fontSize = 22.sp),
              color = if (freezeActive) ElectricCyan else WarmAmber,
            )
          }
          CountdownChip(
            targetMillis = squad.streakExpiresAtMillis,
            nowMillis = state.nowMillis,
            tint = if (freezeActive) ElectricCyan else WarmAmber,
          )
        }
      }

      // Member check-in avatars
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        squad.memberIds.forEach { uid ->
          val snapped = squad.snappedTodayMemberIds.contains(uid)
          val label = if (uid == CURRENT_USER_ID) "You" else state.friendById[uid]?.displayName ?: "Friend"
          val initials = if (uid == CURRENT_USER_ID) "ME" else state.friendById[uid]?.initials ?: "VS"
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box {
              VibeAvatar(
                userId = uid,
                initials = initials,
                size = 44.dp,
                ringColor = if (snapped) MintGlow else BorderHairline,
                isLit = snapped,
              )
              if (snapped) {
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MintGlow),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = TextOnNeon, modifier = Modifier.size(11.dp))
                }
              }
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              color = if (snapped) TextPrimary else TextTertiary,
            )
          }
        }
      }

      // Weekly Streak Freeze Action
      Button(
        onClick = onUseFreeze,
        enabled = squad.freezesRemaining > 0 && !freezeActive,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("streak_freeze_${squad.id}"),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = ElectricCyan.copy(alpha = 0.2f),
          contentColor = ElectricCyan,
          disabledContainerColor = FrostedSlate,
          disabledContentColor = TextTertiary,
        ),
        border = BorderStroke(1.dp, if (squad.freezesRemaining > 0 && !freezeActive) ElectricCyan else BorderHairline),
      ) {
        Icon(Icons.Filled.AcUnit, contentDescription = stringResource(R.string.cd_streak_freeze), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = when {
            freezeActive -> "Streak Freeze Active (+24h Protected)"
            squad.freezesRemaining > 0 -> "Use Free Streak Freeze (${squad.freezesRemaining}/1 left)"
            else -> "Weekly Freeze Used"
          },
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun PrivacyToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = null, tint = if (checked) ElectricCyan else TextSecondary, modifier = Modifier.size(20.dp))
      Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
    }
    Spacer(Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = TextOnNeon,
        checkedTrackColor = NeonLimeYellow,
        uncheckedThumbColor = TextSecondary,
        uncheckedTrackColor = FrostedSlate,
      ),
    )
  }
}
