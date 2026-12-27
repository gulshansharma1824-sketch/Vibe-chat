package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Friend
import com.example.data.model.MoodVibe
import com.example.data.model.SnapMessage
import com.example.data.model.SnapType
import com.example.data.model.Squad
import com.example.data.model.StoryItem
import com.example.data.model.TimeCapsule
import com.example.data.model.VibeZone
import com.example.data.model.ZoneType

@Entity(tableName = "friends")
data class FriendEntity(
  @PrimaryKey val id: String,
  val displayName: String,
  val handle: String,
  val initials: String,
  val currentMood: String,
  val lastActiveLabel: String,
)

@Entity(tableName = "squads")
data class SquadEntity(
  @PrimaryKey val id: String,
  val name: String,
  val memberIdsCsv: String,
  val snappedTodayCsv: String,
  val streakDays: Int,
  val streakExpiresAtMillis: Long,
  val freezesRemaining: Int,
  val freezeActiveUntilMillis: Long,
)

@Entity(tableName = "snap_messages")
data class SnapMessageEntity(
  @PrimaryKey val id: String,
  val conversationId: String,
  val senderId: String,
  val type: String,
  val mediaKey: String,
  val localAudioPath: String?,
  val localImageUri: String?,
  val voiceDurationSec: Int,
  val caption: String,
  val mood: String,
  val isOpened: Boolean,
  val isAutoDeleted: Boolean,
  val createdAtMillis: Long,
  val isRealMoment: Boolean,
)

@Entity(tableName = "stories")
data class StoryEntity(
  @PrimaryKey val id: String,
  val authorId: String,
  val mediaKey: String,
  val localImageUri: String?,
  val caption: String,
  val mood: String,
  val createdAtMillis: Long,
  val expiresAtMillis: Long,
  val isViewed: Boolean,
  val isRealMoment: Boolean,
)

@Entity(tableName = "time_capsules")
data class TimeCapsuleEntity(
  @PrimaryKey val id: String,
  val authorId: String,
  val title: String,
  val mediaKey: String,
  val localImageUri: String?,
  val mood: String,
  val createdAtMillis: Long,
  val unlockAtMillis: Long,
  val isUnlocked: Boolean,
  val recipientSummary: String,
)

@Entity(tableName = "vibe_zones")
data class VibeZoneEntity(
  @PrimaryKey val id: String,
  val label: String,
  val zoneType: String,
  val normX: Float,
  val normY: Float,
  val radiusFactor: Float,
  val activeMood: String,
  val friendIdsCsv: String,
  val expiresAtMillis: Long,
  val subtitle: String,
)

private fun parseMood(raw: String): MoodVibe =
  runCatching { MoodVibe.valueOf(raw) }.getOrDefault(MoodVibe.HYPE)

private fun parseCsv(csv: String): List<String> =
  if (csv.isBlank()) emptyList() else csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

fun FriendEntity.toModel() = Friend(
  id = id,
  displayName = displayName,
  handle = handle,
  initials = initials,
  currentMood = parseMood(currentMood),
  lastActiveLabel = lastActiveLabel,
)

fun Friend.toEntity() = FriendEntity(
  id = id,
  displayName = displayName,
  handle = handle,
  initials = initials,
  currentMood = currentMood.name,
  lastActiveLabel = lastActiveLabel,
)

fun SquadEntity.toModel() = Squad(
  id = id,
  name = name,
  memberIds = parseCsv(memberIdsCsv),
  snappedTodayMemberIds = parseCsv(snappedTodayCsv),
  streakDays = streakDays,
  streakExpiresAtMillis = streakExpiresAtMillis,
  freezesRemaining = freezesRemaining,
  freezeActiveUntilMillis = freezeActiveUntilMillis,
)

fun Squad.toEntity() = SquadEntity(
  id = id,
  name = name,
  memberIdsCsv = memberIds.joinToString(","),
  snappedTodayCsv = snappedTodayMemberIds.joinToString(","),
  streakDays = streakDays,
  streakExpiresAtMillis = streakExpiresAtMillis,
  freezesRemaining = freezesRemaining,
  freezeActiveUntilMillis = freezeActiveUntilMillis,
)

fun SnapMessageEntity.toModel() = SnapMessage(
  id = id,
  conversationId = conversationId,
  senderId = senderId,
  type = runCatching { SnapType.valueOf(type) }.getOrDefault(SnapType.PHOTO),
  mediaKey = mediaKey,
  localAudioPath = localAudioPath,
  localImageUri = localImageUri,
  voiceDurationSec = voiceDurationSec,
  caption = caption,
  mood = parseMood(mood),
  isOpened = isOpened,
  isAutoDeleted = isAutoDeleted,
  createdAtMillis = createdAtMillis,
  isRealMoment = isRealMoment,
)

fun SnapMessage.toEntity() = SnapMessageEntity(
  id = id,
  conversationId = conversationId,
  senderId = senderId,
  type = type.name,
  mediaKey = mediaKey,
  localAudioPath = localAudioPath,
  localImageUri = localImageUri,
  voiceDurationSec = voiceDurationSec,
  caption = caption,
  mood = mood.name,
  isOpened = isOpened,
  isAutoDeleted = isAutoDeleted,
  createdAtMillis = createdAtMillis,
  isRealMoment = isRealMoment,
)

fun StoryEntity.toModel() = StoryItem(
  id = id,
  authorId = authorId,
  mediaKey = mediaKey,
  localImageUri = localImageUri,
  caption = caption,
  mood = parseMood(mood),
  createdAtMillis = createdAtMillis,
  expiresAtMillis = expiresAtMillis,
  isViewed = isViewed,
  isRealMoment = isRealMoment,
)

fun StoryItem.toEntity() = StoryEntity(
  id = id,
  authorId = authorId,
  mediaKey = mediaKey,
  localImageUri = localImageUri,
  caption = caption,
  mood = mood.name,
  createdAtMillis = createdAtMillis,
  expiresAtMillis = expiresAtMillis,
  isViewed = isViewed,
  isRealMoment = isRealMoment,
)

fun TimeCapsuleEntity.toModel() = TimeCapsule(
  id = id,
  authorId = authorId,
  title = title,
  mediaKey = mediaKey,
  localImageUri = localImageUri,
  mood = parseMood(mood),
  createdAtMillis = createdAtMillis,
  unlockAtMillis = unlockAtMillis,
  isUnlocked = isUnlocked,
  recipientSummary = recipientSummary,
)

fun TimeCapsule.toEntity() = TimeCapsuleEntity(
  id = id,
  authorId = authorId,
  title = title,
  mediaKey = mediaKey,
  localImageUri = localImageUri,
  mood = mood.name,
  createdAtMillis = createdAtMillis,
  unlockAtMillis = unlockAtMillis,
  isUnlocked = isUnlocked,
  recipientSummary = recipientSummary,
)

fun VibeZoneEntity.toModel() = VibeZone(
  id = id,
  label = label,
  zoneType = runCatching { ZoneType.valueOf(zoneType) }.getOrDefault(ZoneType.COFFEE),
  normX = normX,
  normY = normY,
  radiusFactor = radiusFactor,
  activeMood = parseMood(activeMood),
  friendIds = parseCsv(friendIdsCsv),
  expiresAtMillis = expiresAtMillis,
  subtitle = subtitle,
)

fun VibeZone.toEntity() = VibeZoneEntity(
  id = id,
  label = label,
  zoneType = zoneType.name,
  normX = normX,
  normY = normY,
  radiusFactor = radiusFactor,
  activeMood = activeMood.name,
  friendIdsCsv = friendIds.joinToString(","),
  expiresAtMillis = expiresAtMillis,
  subtitle = subtitle,
)
