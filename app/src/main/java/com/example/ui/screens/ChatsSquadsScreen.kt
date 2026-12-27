package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.ChatFilter
import com.example.data.model.Friend
import com.example.data.model.MoodVibe
import com.example.data.model.SnapMessage
import com.example.data.model.SnapType
import com.example.data.model.Squad
import com.example.ui.components.EmptyVibeState
import com.example.ui.components.MoodPillBadge
import com.example.ui.components.VibeAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostedSlate
import com.example.ui.theme.GraphiteCard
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
fun ChatsSquadsScreen(
  state: VibeSnapUiState,
  onSelectFilter: (ChatFilter) -> Unit,
  onOpenConversation: (String?) -> Unit,
  onOpenSnap: (SnapMessage) -> Unit,
  onQuickReply: (String, MoodVibe) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedId = state.nav.selectedConversationId
  if (selectedId != null) {
    ConversationDetailView(
      conversationId = selectedId,
      state = state,
      onBack = { onOpenConversation(null) },
      onOpenSnap = onOpenSnap,
      onQuickReply = { onQuickReply(selectedId, state.preferences.activeMood) },
      modifier = modifier,
    )
    return
  }

  val filter = state.nav.chatFilter
  val friendById = state.friendById
  val unreadSnaps = state.messages.filter {
    !it.isOpened && !it.isAutoDeleted && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM
  }

  val showSquads = filter == ChatFilter.ALL || filter == ChatFilter.SQUADS ||
    (filter == ChatFilter.UNOPENED && state.squads.any { sq ->
      state.messages.any { it.conversationId == sq.id && !it.isOpened && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM }
    })

  val filteredFriends = state.friends.filter { friend ->
    when (filter) {
      ChatFilter.ALL, ChatFilter.DIRECT -> true
      ChatFilter.SQUADS -> false
      ChatFilter.UNOPENED -> state.messages.any {
        it.conversationId == friend.id && !it.isOpened && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM
      }
    }
  }

  val filteredSquads = if (showSquads) {
    state.squads.filter { sq ->
      filter != ChatFilter.UNOPENED || state.messages.any {
        it.conversationId == sq.id && !it.isOpened && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM
      }
    }
  } else emptyList()

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Chats & Squads",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
          )
          Text(
            text = "${state.unreadSnapCount} unread disappearing moments",
            style = MaterialTheme.typography.bodySmall,
            color = if (state.unreadSnapCount > 0) ElectricCyan else TextSecondary,
          )
        }
        Surface(
          color = GraphiteCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
            Text("Shield On", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
          }
        }
      }
    }

    // Filter chips
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ChatFilter.entries) { item ->
          val selected = item == filter
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { onSelectFilter(item) }
              .testTag("chat_filter_${item.name.lowercase()}"),
            color = if (selected) NeonLimeYellow else GraphiteCard,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (selected) NeonLimeYellow else BorderHairline),
          ) {
            Text(
              text = item.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) TextOnNeon else TextSecondary,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
          }
        }
      }
    }

    // Quick-open Unread Demo Snaps strip
    if (unreadSnaps.isNotEmpty() && filter != ChatFilter.SQUADS) {
      item {
        Text(
          text = "Tap to Open Now",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(unreadSnaps, key = { it.id }) { snap ->
            val sender = friendById[snap.senderId]
            val isVoice = snap.type == SnapType.VOICE
            val accent = if (isVoice) ElectricCyan else CoralPulse
            Surface(
              modifier = Modifier
                .width(216.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable { onOpenSnap(snap) }
                .testTag("quick_open_snap_${snap.id}"),
              color = accent.copy(alpha = 0.12f),
              shape = RoundedCornerShape(20.dp),
              border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                VibeAvatar(
                  userId = snap.senderId,
                  initials = sender?.initials ?: "VS",
                  size = 42.dp,
                  ringColor = accent,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = sender?.displayName ?: "Friend",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = if (isVoice) Icons.Filled.GraphicEq else Icons.Filled.Security,
                      contentDescription = null,
                      tint = accent,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = if (isVoice) "Voice ${snap.voiceDurationSec}s" else "Hold to Reveal",
                      style = MonoTimerStyle.copy(fontSize = 10.sp),
                      color = accent,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    if (filteredSquads.isNotEmpty()) {
      item {
        Text(
          text = "Squads (Group Streaks)",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
      items(filteredSquads, key = { it.id }) { squad ->
        val latest = state.messages.firstOrNull { it.conversationId == squad.id }
        SquadThreadCard(
          squad = squad,
          latestMessage = latest,
          nowMillis = state.nowMillis,
          onClick = { onOpenConversation(squad.id) },
        )
      }
    }

    if (filteredFriends.isNotEmpty()) {
      item {
        Text(
          text = "Direct Chats",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
      items(filteredFriends, key = { it.id }) { friend ->
        val latest = state.messages.firstOrNull { it.conversationId == friend.id }
        val unread = state.messages.firstOrNull {
          it.conversationId == friend.id && !it.isOpened && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM
        }
        FriendThreadRow(
          friend = friend,
          latestMessage = latest,
          unreadSnap = unread,
          nowMillis = state.nowMillis,
          onRowClick = {
            if (unread != null) onOpenSnap(unread) else onOpenConversation(friend.id)
          },
          onThreadOpen = { onOpenConversation(friend.id) },
        )
      }
    }

    if (filteredSquads.isEmpty() && filteredFriends.isEmpty()) {
      item {
        EmptyVibeState(
          icon = Icons.Filled.ChatBubbleOutline,
          title = stringResource(R.string.empty_chats_title),
          tip = stringResource(R.string.empty_chats_tip),
          actionLabel = "Show All Chats",
          onAction = { onSelectFilter(ChatFilter.ALL) },
        )
      }
    }
  }
}

@Composable
private fun SquadThreadCard(
  squad: Squad,
  latestMessage: SnapMessage?,
  nowMillis: Long,
  onClick: () -> Unit,
) {
  val done = squad.snappedTodayMemberIds.size
  val total = squad.memberIds.size
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable { onClick() }
      .testTag("squad_card_${squad.id}"),
    shape = RoundedCornerShape(20.dp),
    color = GraphiteCard,
    border = BorderStroke(
      width = 1.dp,
      color = if (done == total) MintGlow.copy(alpha = 0.5f) else BorderHairline,
    ),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(50.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(NeonLimeYellow.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Filled.Groups, contentDescription = null, tint = NeonLimeYellow, modifier = Modifier.size(26.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = squad.name,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            color = WarmAmber.copy(alpha = 0.18f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(12.dp))
              Text(
                text = "${squad.streakDays}d",
                style = MonoTimerStyle.copy(fontSize = 10.sp),
                color = WarmAmber,
              )
            }
          }
        }
        Text(
          text = latestMessage?.caption ?: "$done/$total snapped today",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "$done/$total checked in today • ${if (squad.isFreezeActive) "Freeze active" else "${squad.freezesRemaining} freeze ready"}",
          style = MaterialTheme.typography.labelSmall,
          color = if (done == total) MintGlow else ElectricCyan,
        )
      }
      if (latestMessage != null) {
        Text(
          text = formatRelativeTime(latestMessage.createdAtMillis, nowMillis),
          style = MaterialTheme.typography.labelSmall,
          color = TextTertiary,
        )
      }
    }
  }
}

@Composable
private fun FriendThreadRow(
  friend: Friend,
  latestMessage: SnapMessage?,
  unreadSnap: SnapMessage?,
  nowMillis: Long,
  onRowClick: () -> Unit,
  onThreadOpen: () -> Unit,
) {
  val accent = when {
    unreadSnap?.type == SnapType.VOICE -> ElectricCyan
    unreadSnap != null -> CoralPulse
    else -> friend.currentMood.accentColor()
  }
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable { onRowClick() }
      .testTag("friend_row_${friend.id}"),
    shape = RoundedCornerShape(18.dp),
    color = GraphiteCard,
    border = BorderStroke(
      width = 1.dp,
      color = if (unreadSnap != null) accent.copy(alpha = 0.55f) else BorderHairline,
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      VibeAvatar(
        userId = friend.id,
        initials = friend.initials,
        size = 48.dp,
        ringColor = if (unreadSnap != null) accent else friend.currentMood.accentColor().copy(alpha = 0.4f),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = friend.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Text(text = friend.currentMood.badge, fontSize = 12.sp)
        }
        when {
          unreadSnap?.type == SnapType.VOICE -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
              Text(
                text = "New Voice Moment • ${unreadSnap.voiceDurationSec}s",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = ElectricCyan,
              )
            }
          }
          unreadSnap != null -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.Security, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(14.dp))
              Text(
                text = "Tap & Hold to Reveal Snap",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = CoralPulse,
              )
            }
          }
          else -> {
            Text(
              text = latestMessage?.caption ?: "${friend.currentMood.label} • ${friend.lastActiveLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (latestMessage != null) {
          Text(
            text = formatRelativeTime(latestMessage.createdAtMillis, nowMillis),
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
          )
        }
        if (unreadSnap != null) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(accent),
          )
        } else {
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { onThreadOpen() },
            color = FrostedSlate,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "Open",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ConversationDetailView(
  conversationId: String,
  state: VibeSnapUiState,
  onBack: () -> Unit,
  onOpenSnap: (SnapMessage) -> Unit,
  onQuickReply: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  val squad = state.squadById[conversationId]
  val friend = state.friendById[conversationId]
  val title = squad?.name ?: friend?.displayName ?: "Chat"
  val threadMessages = state.messages
    .filter { it.conversationId == conversationId }
    .sortedBy { it.createdAtMillis }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
        }
        Column {
          Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
          if (squad != null) {
            Text(
              text = "🔥 ${squad.streakDays}d Squad Streak • ${squad.snappedTodayMemberIds.size}/${squad.memberIds.size} today",
              style = MaterialTheme.typography.bodySmall,
              color = WarmAmber,
            )
          } else if (friend != null) {
            Text(
              text = "${friend.handle} • ${friend.currentMood.label}",
              style = MaterialTheme.typography.bodySmall,
              color = friend.currentMood.accentColor(),
            )
          }
        }
      }
      if (friend != null) {
        MoodPillBadge(mood = friend.currentMood, modifier = Modifier.padding(end = 8.dp))
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(threadMessages, key = { it.id }) { msg ->
        val isMine = msg.senderId == CURRENT_USER_ID
        val senderName = if (isMine) "You" else state.friendById[msg.senderId]?.displayName ?: "Friend"
        if (msg.type == SnapType.SYSTEM) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = NeonLimeYellow.copy(alpha = 0.09f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NeonLimeYellow.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = NeonLimeYellow, modifier = Modifier.size(16.dp))
              Text(msg.caption, style = MaterialTheme.typography.bodySmall, color = NeonLimeYellow)
            }
          }
        } else {
          val accent = when {
            msg.type == SnapType.VOICE -> ElectricCyan
            !msg.isOpened && !isMine -> CoralPulse
            else -> msg.mood.accentColor()
          }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .clickable { onOpenSnap(msg) },
            shape = RoundedCornerShape(18.dp),
            color = if (isMine) FrostedSlate else GraphiteCard,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = when (msg.type) {
                    SnapType.VOICE -> Icons.Filled.GraphicEq
                    SnapType.PHOTO, SnapType.VIDEO -> Icons.Filled.Security
                    SnapType.SYSTEM -> Icons.Filled.CheckCircle
                  },
                  contentDescription = stringResource(R.string.cd_open_snap),
                  tint = accent,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "$senderName • ${if (msg.type == SnapType.VOICE) "Voice ${msg.voiceDurationSec}s" else if (msg.isOpened) "Viewed Snap" else "Hold to Reveal"}",
                  style = MaterialTheme.typography.labelLarge,
                  color = accent,
                )
                Text(
                  text = msg.caption,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary,
                )
              }
              Text(
                text = formatRelativeTime(msg.createdAtMillis, state.nowMillis),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
              )
            }
          }
        }
      }
    }

    Button(
      onClick = onQuickReply,
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, bottom = 108.dp)
        .height(50.dp)
        .testTag("thread_reply_snap_button"),
      shape = RoundedCornerShape(999.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = NeonLimeYellow,
        contentColor = TextOnNeon,
      ),
    ) {
      Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("Snap Back", style = MaterialTheme.typography.labelLarge)
    }
  }
}
