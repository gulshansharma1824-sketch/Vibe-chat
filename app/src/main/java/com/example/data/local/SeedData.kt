package com.example.data.local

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
import com.example.data.model.VibeZone
import com.example.data.model.ZoneType

object SeedData {
  fun friends(): List<Friend> = listOf(
    Friend("friend_maya", "Maya", "@maya.raw", "MR", MoodVibe.CHILL, "2m ago"),
    Friend("friend_aarav", "Aarav", "@aarav.v", "AV", MoodVibe.LATE_NIGHT, "5m ago"),
    Friend("friend_zoe", "Zoe", "@zoe.k", "ZK", MoodVibe.HYPE, "14m ago"),
    Friend("friend_kabir", "Kabir", "@kabir.s", "KS", MoodVibe.DESI_SWAG, "28m ago"),
    Friend("friend_elena", "Elena", "@elena.m", "EM", MoodVibe.STUDY, "1h ago"),
  )

  fun squads(now: Long): List<Squad> = listOf(
    Squad(
      id = "squad_midnight",
      name = "Midnight Crew",
      memberIds = listOf(CURRENT_USER_ID, "friend_maya", "friend_aarav", "friend_zoe"),
      snappedTodayMemberIds = listOf("friend_maya", "friend_aarav", "friend_zoe"),
      streakDays = 19,
      streakExpiresAtMillis = now + 5L * 3600_000L + 42L * 60_000L,
      freezesRemaining = 1,
      freezeActiveUntilMillis = 0L,
    ),
    Squad(
      id = "squad_study",
      name = "Study Grind",
      memberIds = listOf(CURRENT_USER_ID, "friend_elena", "friend_kabir"),
      snappedTodayMemberIds = listOf("friend_elena", "friend_kabir"),
      streakDays = 7,
      streakExpiresAtMillis = now + 11L * 3600_000L + 15L * 60_000L,
      freezesRemaining = 1,
      freezeActiveUntilMillis = 0L,
    ),
  )

  fun messages(now: Long): List<SnapMessage> = listOf(
    // Demo Snap 1: Unopened photo snap from Maya (Hold-to-Reveal Blur Shield)
    SnapMessage(
      id = "msg_demo_photo_maya",
      conversationId = "friend_maya",
      senderId = "friend_maya",
      type = SnapType.PHOTO,
      mediaKey = "night_cafe",
      caption = "Iced matcha at the rooftop before the rain hits ✨",
      mood = MoodVibe.CHILL,
      isOpened = false,
      isAutoDeleted = false,
      createdAtMillis = now - 3L * 60_000L,
      isRealMoment = true,
    ),
    // Demo Snap 2: Unopened 10s Voice Moment from Aarav (auto-deletes after listening)
    SnapMessage(
      id = "msg_demo_voice_aarav",
      conversationId = "friend_aarav",
      senderId = "friend_aarav",
      type = SnapType.VOICE,
      mediaKey = "study_desk",
      voiceDurationSec = 10,
      caption = "Late-night chai debrief — hold tight for the plot twist",
      mood = MoodVibe.LATE_NIGHT,
      isOpened = false,
      isAutoDeleted = false,
      createdAtMillis = now - 8L * 60_000L,
    ),
    // Squad Midnight Crew thread
    SnapMessage(
      id = "msg_squad_mid_1",
      conversationId = "squad_midnight",
      senderId = "friend_zoe",
      type = SnapType.PHOTO,
      mediaKey = "park_sunset",
      caption = "Golden hour hit different today 🔥",
      mood = MoodVibe.HYPE,
      isOpened = true,
      isAutoDeleted = false,
      createdAtMillis = now - 45L * 60_000L,
    ),
    SnapMessage(
      id = "msg_squad_mid_2",
      conversationId = "squad_midnight",
      senderId = "friend_maya",
      type = SnapType.SYSTEM,
      mediaKey = "night_cafe",
      caption = "3/4 snapped today! Your snap keeps the 19-day flame alive.",
      mood = MoodVibe.HYPE,
      isOpened = true,
      isAutoDeleted = false,
      createdAtMillis = now - 25L * 60_000L,
    ),
    // Squad Study Grind thread
    SnapMessage(
      id = "msg_squad_study_1",
      conversationId = "squad_study",
      senderId = "friend_elena",
      type = SnapType.PHOTO,
      mediaKey = "study_desk",
      caption = "Chapter 6 done, switching to lo-fi mode 🎧",
      mood = MoodVibe.STUDY,
      isOpened = true,
      isAutoDeleted = false,
      createdAtMillis = now - 90L * 60_000L,
    ),
    // Kabir direct message
    SnapMessage(
      id = "msg_kabir_1",
      conversationId = "friend_kabir",
      senderId = "friend_kabir",
      type = SnapType.PHOTO,
      mediaKey = "rooftop_jam",
      caption = "Acoustic jam at 9? Bring the playlist.",
      mood = MoodVibe.DESI_SWAG,
      isOpened = true,
      isAutoDeleted = false,
      createdAtMillis = now - 2L * 3600_000L,
    ),
  )

  fun stories(now: Long): List<StoryItem> = listOf(
    StoryItem(
      id = "story_maya",
      authorId = "friend_maya",
      mediaKey = "night_cafe",
      caption = "Rooftop lights + iced matcha check",
      mood = MoodVibe.CHILL,
      createdAtMillis = now - 25L * 60_000L,
      expiresAtMillis = now + ONE_DAY_MILLIS - 25L * 60_000L,
      isViewed = false,
      isRealMoment = true,
    ),
    StoryItem(
      id = "story_zoe",
      authorId = "friend_zoe",
      mediaKey = "park_sunset",
      caption = "No filter sunset with the crew",
      mood = MoodVibe.HYPE,
      createdAtMillis = now - 90L * 60_000L,
      expiresAtMillis = now + ONE_DAY_MILLIS - 90L * 60_000L,
      isViewed = false,
    ),
    StoryItem(
      id = "story_aarav",
      authorId = "friend_aarav",
      mediaKey = "study_desk",
      caption = "Rain outside, masala chai on deck",
      mood = MoodVibe.LATE_NIGHT,
      createdAtMillis = now - 3L * 3600_000L,
      expiresAtMillis = now + ONE_DAY_MILLIS - 3L * 3600_000L,
      isViewed = false,
    ),
    StoryItem(
      id = "story_kabir",
      authorId = "friend_kabir",
      mediaKey = "rooftop_jam",
      caption = "Soundcheck before the terrace night",
      mood = MoodVibe.DESI_SWAG,
      createdAtMillis = now - 5L * 3600_000L,
      expiresAtMillis = now + ONE_DAY_MILLIS - 5L * 3600_000L,
      isViewed = true,
    ),
  )

  fun capsules(now: Long): List<TimeCapsule> = listOf(
    TimeCapsule(
      id = "capsule_rooftop_locked",
      authorId = "friend_kabir",
      title = "Rooftop Jam Throwback",
      mediaKey = "rooftop_jam",
      mood = MoodVibe.DESI_SWAG,
      createdAtMillis = now - 4L * 3600_000L,
      unlockAtMillis = now + 3L * 3600_000L + 42L * 60_000L + 18_000L,
      isUnlocked = false,
      recipientSummary = "Midnight Crew",
    ),
    TimeCapsule(
      id = "capsule_park_soon",
      authorId = "friend_zoe",
      title = "Park Sunset Polaroid",
      mediaKey = "park_sunset",
      mood = MoodVibe.HYPE,
      createdAtMillis = now - 2L * 3600_000L,
      unlockAtMillis = now + 18L * 60_000L + 45_000L,
      isUnlocked = false,
      recipientSummary = "All Close Friends",
    ),
  )

  fun zones(now: Long): List<VibeZone> = listOf(
    VibeZone(
      id = "zone_coffee",
      label = "Coffee Spot",
      zoneType = ZoneType.COFFEE,
      normX = 0.28f,
      normY = 0.34f,
      radiusFactor = 0.21f,
      activeMood = MoodVibe.CHILL,
      friendIds = listOf(CURRENT_USER_ID, "friend_maya"),
      expiresAtMillis = now + TWO_HOURS_MILLIS - 14L * 60_000L,
      subtitle = "Quiet corner tables • Iced drinks & playlists",
    ),
    VibeZone(
      id = "zone_park",
      label = "Chill Park",
      zoneType = ZoneType.PARK,
      normX = 0.72f,
      normY = 0.29f,
      radiusFactor = 0.23f,
      activeMood = MoodVibe.HYPE,
      friendIds = listOf("friend_zoe"),
      expiresAtMillis = now + TWO_HOURS_MILLIS - 38L * 60_000L,
      subtitle = "Sunset lawn • Blanket hangout vibe",
    ),
    VibeZone(
      id = "zone_study",
      label = "Study Mode",
      zoneType = ZoneType.STUDY,
      normX = 0.27f,
      normY = 0.68f,
      radiusFactor = 0.20f,
      activeMood = MoodVibe.STUDY,
      friendIds = listOf("friend_elena"),
      expiresAtMillis = now + TWO_HOURS_MILLIS - 52L * 60_000L,
      subtitle = "Heads down • Lo-fi focus sprint",
    ),
    VibeZone(
      id = "zone_chai",
      label = "Chai Adda",
      zoneType = ZoneType.CHAI,
      normX = 0.70f,
      normY = 0.66f,
      radiusFactor = 0.22f,
      activeMood = MoodVibe.DESI_SWAG,
      friendIds = listOf("friend_kabir", "friend_aarav"),
      expiresAtMillis = now + TWO_HOURS_MILLIS - 23L * 60_000L,
      subtitle = "Steaming masala chai • Late talks",
    ),
    VibeZone(
      id = "zone_drive",
      label = "Night Drive",
      zoneType = ZoneType.DRIVE,
      normX = 0.50f,
      normY = 0.50f,
      radiusFactor = 0.18f,
      activeMood = MoodVibe.LATE_NIGHT,
      friendIds = emptyList(),
      expiresAtMillis = now + TWO_HOURS_MILLIS,
      subtitle = "Windows down • Neon skyline loop",
    ),
  )
}
