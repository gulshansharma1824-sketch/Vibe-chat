package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AppTab(val label: String) {
  MAP("Map"),
  CHATS("Chats"),
  CAMERA("Camera"),
  STORIES("Stories"),
  PROFILE("Profile"),
}

enum class CaptureMode(val label: String) {
  SNAP("Snap"),
  TIME_CAPSULE("Capsule"),
  VOICE_MOMENT("Voice"),
}

enum class MoodVibe(
  val label: String,
  val badge: String,
  val tagline: String,
) {
  HYPE("Hype", "⚡", "Full energy mode"),
  CHILL("Chill", "🌊", "Easy vibes only"),
  LATE_NIGHT("Late Night", "🌙", "After-hours crew"),
  STUDY("Study", "📚", "Heads down, locked in"),
  DESI_SWAG("Desi Swag", "✨", "Main character glow"),
}

enum class SnapType {
  PHOTO,
  VIDEO,
  VOICE,
  SYSTEM,
}

enum class ZoneType(val label: String, val emoji: String) {
  COFFEE("Coffee Spot", "☕"),
  PARK("Chill Park", "🌿"),
  STUDY("Study Mode", "🎧"),
  CHAI("Chai Adda", "🫖"),
  DRIVE("Night Drive", "🚗"),
}

enum class ChatFilter(val label: String) {
  ALL("All"),
  SQUADS("Squads"),
  DIRECT("Direct"),
  UNOPENED("Unread"),
}

@Immutable
data class Friend(
  val id: String,
  val displayName: String,
  val handle: String,
  val initials: String,
  val currentMood: MoodVibe,
  val lastActiveLabel: String,
)

@Immutable
data class Squad(
  val id: String,
  val name: String,
  val memberIds: List<String>,
  val snappedTodayMemberIds: List<String>,
  val streakDays: Int,
  val streakExpiresAtMillis: Long,
  val freezesRemaining: Int,
  val freezeActiveUntilMillis: Long,
) {
  val isFreezeActive: Boolean
    get() = freezeActiveUntilMillis > System.currentTimeMillis()
}

@Immutable
data class SnapMessage(
  val id: String,
  val conversationId: String,
  val senderId: String,
  val type: SnapType,
  val mediaKey: String,
  val localAudioPath: String? = null,
  val localImageUri: String? = null,
  val voiceDurationSec: Int = 0,
  val caption: String,
  val mood: MoodVibe,
  val isOpened: Boolean,
  val isAutoDeleted: Boolean,
  val createdAtMillis: Long,
  val isRealMoment: Boolean = false,
)

@Immutable
data class StoryItem(
  val id: String,
  val authorId: String,
  val mediaKey: String,
  val localImageUri: String? = null,
  val caption: String,
  val mood: MoodVibe,
  val createdAtMillis: Long,
  val expiresAtMillis: Long,
  val isViewed: Boolean,
  val isRealMoment: Boolean = false,
)

@Immutable
data class TimeCapsule(
  val id: String,
  val authorId: String,
  val title: String,
  val mediaKey: String,
  val localImageUri: String? = null,
  val mood: MoodVibe,
  val createdAtMillis: Long,
  val unlockAtMillis: Long,
  val isUnlocked: Boolean,
  val recipientSummary: String,
)

@Immutable
data class VibeZone(
  val id: String,
  val label: String,
  val zoneType: ZoneType,
  val normX: Float,
  val normY: Float,
  val radiusFactor: Float,
  val activeMood: MoodVibe,
  val friendIds: List<String>,
  val expiresAtMillis: Long,
  val subtitle: String,
)

@Immutable
data class UserPreferences(
  val activeMood: MoodVibe = MoodVibe.HYPE,
  val ghostMode: Boolean = false,
  val blurShieldAlwaysOn: Boolean = true,
  val autoExpireZone: Boolean = true,
  val realMomentAlerts: Boolean = true,
  val myZoneId: String? = "zone_coffee",
  val realMomentCompletedToday: Boolean = false,
  val promptIndex: Int = 0,
)

object RealMomentPrompts {
  val list = listOf(
    "Show what's in front of you right now",
    "Drop your current snack or drink check",
    "Point your camera at the sky or street",
    "One honest frame of your desk or hangout",
    "What song or vibe is playing right now?",
  )

  fun forIndex(index: Int): String = list[index.mod(list.size)]
}

const val CURRENT_USER_ID = "user_you"
const val CURRENT_USER_HANDLE = "@you"
const val CURRENT_USER_NAME = "You"
const val TWO_HOURS_MILLIS = 2L * 60L * 60L * 1000L
const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L
