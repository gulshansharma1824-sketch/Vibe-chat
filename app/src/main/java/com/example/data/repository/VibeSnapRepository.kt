package com.example.data.repository

import com.example.data.local.PreferencesStore
import com.example.data.local.SeedData
import com.example.data.local.VibeDao
import com.example.data.local.toEntity
import com.example.data.local.toModel
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.Friend
import com.example.data.model.MoodVibe
import com.example.data.model.ONE_DAY_MILLIS
import com.example.data.model.SnapMessage
import com.example.data.model.SnapType
import com.example.data.model.Squad
import com.example.data.model.StoryItem
import com.example.data.model.TWO_HOURS_MILLIS
import com.example.data.model.TimeCapsule
import com.example.data.model.UserPreferences
import com.example.data.model.VibeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

/**
 * Backend-swappable data contract for VibeSnap.
 * Swap [LocalVibeSnapRepository] for a Firebase or Supabase implementation later
 * without modifying any ViewModel or Compose screen.
 */
interface VibeSnapRepository {
  val friends: Flow<List<Friend>>
  val squads: Flow<List<Squad>>
  val messages: Flow<List<SnapMessage>>
  val stories: Flow<List<StoryItem>>
  val capsules: Flow<List<TimeCapsule>>
  val zones: Flow<List<VibeZone>>
  val preferences: Flow<UserPreferences>

  suspend fun seedIfEmpty()
  suspend fun setActiveMood(mood: MoodVibe)
  suspend fun setGhostMode(enabled: Boolean)
  suspend fun setBlurShieldAlwaysOn(enabled: Boolean)
  suspend fun setAutoExpireZone(enabled: Boolean)
  suspend fun setRealMomentAlerts(enabled: Boolean)
  suspend fun cycleDailyPrompt()

  suspend fun sendSnap(
    conversationIds: List<String>,
    postToStory: Boolean,
    type: SnapType,
    mediaKey: String,
    localImageUri: String?,
    localAudioPath: String?,
    voiceDurationSec: Int,
    caption: String,
    mood: MoodVibe,
    isRealMoment: Boolean,
  )

  suspend fun createTimeCapsule(
    title: String,
    mediaKey: String,
    localImageUri: String?,
    mood: MoodVibe,
    unlockAtMillis: Long,
    recipientSummary: String,
  )

  suspend fun unlockCapsule(capsuleId: String)
  suspend fun markSnapOpened(messageId: String)
  suspend fun autoDeleteVoiceSnap(messageId: String)
  suspend fun markStoryViewed(storyId: String)
  suspend fun useStreakFreeze(squadId: String): Boolean
  suspend fun joinVibeZone(zoneId: String, mood: MoodVibe)
}

class LocalVibeSnapRepository(
  private val dao: VibeDao,
  private val prefs: PreferencesStore,
) : VibeSnapRepository {

  override val friends: Flow<List<Friend>> =
    dao.observeFriends().map { list -> list.map { it.toModel() } }

  override val squads: Flow<List<Squad>> =
    dao.observeSquads().map { list -> list.map { it.toModel() } }

  override val messages: Flow<List<SnapMessage>> =
    dao.observeMessages().map { list -> list.map { it.toModel() } }

  override val stories: Flow<List<StoryItem>> =
    dao.observeStories().map { list -> list.map { it.toModel() } }

  override val capsules: Flow<List<TimeCapsule>> =
    dao.observeCapsules().map { list -> list.map { it.toModel() } }

  override val zones: Flow<List<VibeZone>> =
    dao.observeZones().map { list -> list.map { it.toModel() } }

  override val preferences: Flow<UserPreferences> = prefs.preferences

  override suspend fun seedIfEmpty() {
    if (dao.countFriends() == 0) {
      val now = System.currentTimeMillis()
      dao.upsertFriends(SeedData.friends().map { it.toEntity() })
      dao.upsertSquads(SeedData.squads(now).map { it.toEntity() })
      dao.upsertMessages(SeedData.messages(now).map { it.toEntity() })
      dao.upsertStories(SeedData.stories(now).map { it.toEntity() })
      dao.upsertCapsules(SeedData.capsules(now).map { it.toEntity() })
      dao.upsertZones(SeedData.zones(now).map { it.toEntity() })
    }
  }

  override suspend fun setActiveMood(mood: MoodVibe) = prefs.setActiveMood(mood)

  override suspend fun setGhostMode(enabled: Boolean) {
    prefs.setGhostMode(enabled)
    if (enabled) {
      val updated = dao.getZonesSnapshot().map { zone ->
        val filtered = zone.toModel().friendIds.filterNot { it == CURRENT_USER_ID }
        zone.copy(friendIdsCsv = filtered.joinToString(","))
      }
      dao.upsertZones(updated)
    }
  }

  override suspend fun setBlurShieldAlwaysOn(enabled: Boolean) = prefs.setBlurShieldAlwaysOn(enabled)

  override suspend fun setAutoExpireZone(enabled: Boolean) = prefs.setAutoExpireZone(enabled)

  override suspend fun setRealMomentAlerts(enabled: Boolean) = prefs.setRealMomentAlerts(enabled)

  override suspend fun cycleDailyPrompt() = prefs.cyclePrompt()

  override suspend fun sendSnap(
    conversationIds: List<String>,
    postToStory: Boolean,
    type: SnapType,
    mediaKey: String,
    localImageUri: String?,
    localAudioPath: String?,
    voiceDurationSec: Int,
    caption: String,
    mood: MoodVibe,
    isRealMoment: Boolean,
  ) {
    val now = System.currentTimeMillis()
    conversationIds.forEach { targetId ->
      val message = SnapMessage(
        id = "msg_${UUID.randomUUID().toString().take(8)}",
        conversationId = targetId,
        senderId = CURRENT_USER_ID,
        type = type,
        mediaKey = mediaKey,
        localImageUri = localImageUri,
        localAudioPath = localAudioPath,
        voiceDurationSec = voiceDurationSec,
        caption = caption.ifBlank {
          if (type == SnapType.VOICE) "Voice moment • ${voiceDurationSec}s" else "Fresh snap"
        },
        mood = mood,
        isOpened = false,
        isAutoDeleted = false,
        createdAtMillis = now,
        isRealMoment = isRealMoment,
      )
      dao.upsertMessage(message.toEntity())

      // Update Squad Streak check-in if targeting a squad
      val squadEntity = dao.getSquadById(targetId)
      if (squadEntity != null) {
        val squad = squadEntity.toModel()
        val alreadySnapped = squad.snappedTodayMemberIds.contains(CURRENT_USER_ID)
        val updatedMembers = if (alreadySnapped) {
          squad.snappedTodayMemberIds
        } else {
          squad.snappedTodayMemberIds + CURRENT_USER_ID
        }
        val everyoneDone = squad.memberIds.all { updatedMembers.contains(it) }
        val newStreak = if (everyoneDone && !alreadySnapped) squad.streakDays + 1 else squad.streakDays
        val newExpiry = if (everyoneDone && !alreadySnapped) now + ONE_DAY_MILLIS else squad.streakExpiresAtMillis
        dao.upsertSquad(
          squad.copy(
            snappedTodayMemberIds = updatedMembers,
            streakDays = newStreak,
            streakExpiresAtMillis = newExpiry,
          ).toEntity()
        )
      }
    }

    if (postToStory) {
      val story = StoryItem(
        id = "story_${UUID.randomUUID().toString().take(8)}",
        authorId = CURRENT_USER_ID,
        mediaKey = mediaKey,
        localImageUri = localImageUri,
        caption = caption.ifBlank { if (isRealMoment) "Real Moment check" else "Right now" },
        mood = mood,
        createdAtMillis = now,
        expiresAtMillis = now + ONE_DAY_MILLIS,
        isViewed = false,
        isRealMoment = isRealMoment,
      )
      dao.upsertStory(story.toEntity())
    }

    if (isRealMoment) {
      prefs.markRealMomentCompleted(true)
    }
  }

  override suspend fun createTimeCapsule(
    title: String,
    mediaKey: String,
    localImageUri: String?,
    mood: MoodVibe,
    unlockAtMillis: Long,
    recipientSummary: String,
  ) {
    val now = System.currentTimeMillis()
    val capsule = TimeCapsule(
      id = "capsule_${UUID.randomUUID().toString().take(8)}",
      authorId = CURRENT_USER_ID,
      title = title.ifBlank { "Untitled Capsule" },
      mediaKey = mediaKey,
      localImageUri = localImageUri,
      mood = mood,
      createdAtMillis = now,
      unlockAtMillis = unlockAtMillis,
      isUnlocked = false,
      recipientSummary = recipientSummary,
    )
    dao.upsertCapsule(capsule.toEntity())
  }

  override suspend fun unlockCapsule(capsuleId: String) = dao.unlockCapsule(capsuleId)

  override suspend fun markSnapOpened(messageId: String) = dao.markMessageOpened(messageId)

  override suspend fun autoDeleteVoiceSnap(messageId: String) {
    val existing = dao.getMessageById(messageId)
    existing?.localAudioPath?.let { path ->
      runCatching { File(path).delete() }
    }
    dao.markMessageAutoDeleted(messageId)
  }

  override suspend fun markStoryViewed(storyId: String) = dao.markStoryViewed(storyId)

  override suspend fun useStreakFreeze(squadId: String): Boolean {
    val entity = dao.getSquadById(squadId) ?: return false
    val squad = entity.toModel()
    if (squad.freezesRemaining <= 0) return false
    val now = System.currentTimeMillis()
    dao.upsertSquad(
      squad.copy(
        freezesRemaining = squad.freezesRemaining - 1,
        freezeActiveUntilMillis = now + ONE_DAY_MILLIS,
        streakExpiresAtMillis = maxOf(squad.streakExpiresAtMillis, now) + ONE_DAY_MILLIS,
      ).toEntity()
    )
    return true
  }

  override suspend fun joinVibeZone(zoneId: String, mood: MoodVibe) {
    val now = System.currentTimeMillis()
    val zones = dao.getZonesSnapshot().map { entity ->
      val zone = entity.toModel()
      val withoutMe = zone.friendIds.filterNot { it == CURRENT_USER_ID }
      if (zone.id == zoneId) {
        zone.copy(
          friendIds = listOf(CURRENT_USER_ID) + withoutMe,
          activeMood = mood,
          expiresAtMillis = now + TWO_HOURS_MILLIS,
        ).toEntity()
      } else {
        zone.copy(friendIds = withoutMe).toEntity()
      }
    }
    dao.upsertZones(zones)
    prefs.setMyZoneId(zoneId)
    prefs.setActiveMood(mood)
  }
}
