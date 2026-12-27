package com.example.data.remote

import com.example.data.local.SeedData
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
import com.example.data.model.ZoneType
import com.example.data.repository.VibeSnapRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.UUID

class FirestoreVibeSnapRepository(
  private val db: FirebaseFirestore,
  private val userId: String,
  private val userDisplayName: String?,
  private val userEmail: String?,
) : VibeSnapRepository {

  private val userDoc get() = db.collection("users").document(userId)
  private val friendsCol get() = userDoc.collection("friends")
  private val squadsCol get() = userDoc.collection("squads")
  private val messagesCol get() = userDoc.collection("messages")
  private val storiesCol get() = userDoc.collection("stories")
  private val capsulesCol get() = userDoc.collection("capsules")
  private val zonesCol get() = userDoc.collection("zones")
  private val prefsDoc get() = userDoc.collection("prefs").document("settings")

  override val friends: Flow<List<Friend>> =
    friendsCol.snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toFriend() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/friends", emptyList()) }

  override val squads: Flow<List<Squad>> =
    squadsCol.snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toSquad() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/squads", emptyList()) }

  override val messages: Flow<List<SnapMessage>> =
    messagesCol.orderBy("createdAtMillis", Query.Direction.DESCENDING).snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toSnapMessage() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/messages", emptyList()) }

  override val stories: Flow<List<StoryItem>> =
    storiesCol.orderBy("createdAtMillis", Query.Direction.DESCENDING).snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toStoryItem() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/stories", emptyList()) }

  override val capsules: Flow<List<TimeCapsule>> =
    capsulesCol.orderBy("unlockAtMillis", Query.Direction.ASCENDING).snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toTimeCapsule() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/capsules", emptyList()) }

  override val zones: Flow<List<VibeZone>> =
    zonesCol.snapshots()
      .map { snap -> snap.documents.mapNotNull { it.toVibeZone() } }
      .catch { e -> handleFlowError(e, OperationType.LIST, "users/$userId/zones", emptyList()) }

  override val preferences: Flow<UserPreferences> =
    prefsDoc.snapshots()
      .map { snap -> snap.toUserPreferences() ?: UserPreferences() }
      .catch { e -> handleFlowError(e, OperationType.GET, "users/$userId/prefs/settings", UserPreferences()) }

  private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.handleFlowError(
    error: Throwable,
    op: OperationType,
    path: String,
    fallback: T,
  ) {
    val firestoreCause = unwrapFirestoreException(error)
    if (error is CancellationException && firestoreCause == null) {
      throw error
    }
    handleFirestoreError(firestoreCause ?: error, op, path)
    emit(fallback)
  }

  private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
    var current: Throwable? = error
    while (current != null) {
      if (current is FirebaseFirestoreException) return current
      current = current.cause
    }
    return null
  }

  override suspend fun seedIfEmpty() {
    try {
      // 1. Ensure user profile doc exists
      val profileSnap = userDoc.get().await()
      val safeName = userDisplayName?.trim()?.take(100)?.ifEmpty { "VibeSnap User" } ?: "VibeSnap User"
      val safeEmail = userEmail?.trim()?.take(160)
      if (!profileSnap.exists()) {
        val profileMap = buildMap<String, Any> {
          put("displayName", safeName)
          if (!safeEmail.isNullOrEmpty()) put("email", safeEmail)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        userDoc.set(profileMap).await()
      }

      // 2. Ensure preferences doc exists
      val prefsSnap = prefsDoc.get().await()
      if (!prefsSnap.exists()) {
        prefsDoc.set(UserPreferences().toCreateMap()).await()
      }

      // 3. Seed realistic starter data once for new users so every screen feels alive
      val existingFriends = friendsCol.limit(1).get().await()
      if (existingFriends.isEmpty) {
        val now = System.currentTimeMillis()
        val batch = db.batch()
        SeedData.friends().forEach { friend ->
          batch.set(friendsCol.document(friend.id), friend.toCreateMap())
        }
        SeedData.squads(now).forEach { squad ->
          batch.set(squadsCol.document(squad.id), squad.toCreateMap())
        }
        SeedData.messages(now).forEach { message ->
          batch.set(messagesCol.document(message.id), message.toCreateMap())
        }
        SeedData.stories(now).forEach { story ->
          batch.set(storiesCol.document(story.id), story.toCreateMap())
        }
        SeedData.capsules(now).forEach { capsule ->
          batch.set(capsulesCol.document(capsule.id), capsule.toCreateMap())
        }
        SeedData.zones(now).forEach { zone ->
          batch.set(zonesCol.document(zone.id), zone.toCreateMap())
        }
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId")
      throw e
    }
  }

  override suspend fun setActiveMood(mood: MoodVibe) {
    updatePrefs(mapOf("activeMood" to mood.name))
  }

  override suspend fun setGhostMode(enabled: Boolean) {
    updatePrefs(mapOf("ghostMode" to enabled))
    if (enabled) {
      try {
        val snapshot = zonesCol.get().await()
        val batch = db.batch()
        var hasChanges = false
        snapshot.documents.forEach { doc ->
          val zone = doc.toVibeZone() ?: return@forEach
          if (zone.friendIds.contains(CURRENT_USER_ID)) {
            hasChanges = true
            batch.update(
              doc.reference,
              mapOf(
                "friendIds" to zone.friendIds.filterNot { it == CURRENT_USER_ID },
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
        if (hasChanges) batch.commit().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId/zones")
      }
    }
  }

  override suspend fun setBlurShieldAlwaysOn(enabled: Boolean) {
    updatePrefs(mapOf("blurShieldAlwaysOn" to enabled))
  }

  override suspend fun setAutoExpireZone(enabled: Boolean) {
    updatePrefs(mapOf("autoExpireZone" to enabled))
  }

  override suspend fun setRealMomentAlerts(enabled: Boolean) {
    updatePrefs(mapOf("realMomentAlerts" to enabled))
  }

  override suspend fun cycleDailyPrompt() {
    try {
      val current = prefsDoc.get().await().toUserPreferences() ?: UserPreferences()
      val nextIndex = (current.promptIndex + 1).coerceIn(0, 1000)
      updatePrefs(mapOf("promptIndex" to nextIndex))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/prefs/settings")
    }
  }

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
    try {
      val batch = db.batch()
      conversationIds.forEach { targetId ->
        val safeCaption = caption.ifBlank {
          if (type == SnapType.VOICE) "Voice moment • ${voiceDurationSec}s" else "Fresh snap"
        }.take(500)
        val message = SnapMessage(
          id = "msg_${UUID.randomUUID().toString().take(8)}",
          conversationId = targetId,
          senderId = CURRENT_USER_ID,
          type = type,
          mediaKey = mediaKey.take(80),
          localImageUri = localImageUri?.take(512),
          localAudioPath = localAudioPath?.take(512),
          voiceDurationSec = voiceDurationSec.coerceIn(0, 120),
          caption = safeCaption,
          mood = mood,
          isOpened = false,
          isAutoDeleted = false,
          createdAtMillis = now,
          isRealMoment = isRealMoment,
        )
        batch.set(messagesCol.document(message.id), message.toCreateMap())

        // Update Squad Streak check-in if targeting a squad
        val squadSnap = squadsCol.document(targetId).get().await()
        val squad = squadSnap.toSquad()
        if (squad != null) {
          val alreadySnapped = squad.snappedTodayMemberIds.contains(CURRENT_USER_ID)
          val updatedMembers = if (alreadySnapped) {
            squad.snappedTodayMemberIds
          } else {
            (squad.snappedTodayMemberIds + CURRENT_USER_ID).take(12)
          }
          val everyoneDone = squad.memberIds.all { updatedMembers.contains(it) }
          val newStreak = if (everyoneDone && !alreadySnapped) squad.streakDays + 1 else squad.streakDays
          val newExpiry = if (everyoneDone && !alreadySnapped) now + ONE_DAY_MILLIS else squad.streakExpiresAtMillis
          batch.update(
            squadsCol.document(squad.id),
            mapOf(
              "snappedTodayMemberIds" to updatedMembers,
              "streakDays" to newStreak,
              "streakExpiresAtMillis" to newExpiry,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }

      if (postToStory) {
        val story = StoryItem(
          id = "story_${UUID.randomUUID().toString().take(8)}",
          authorId = CURRENT_USER_ID,
          mediaKey = mediaKey.take(80),
          localImageUri = localImageUri?.take(512),
          caption = caption.ifBlank { if (isRealMoment) "Real Moment check" else "Right now" }.take(500),
          mood = mood,
          createdAtMillis = now,
          expiresAtMillis = now + ONE_DAY_MILLIS,
          isViewed = false,
          isRealMoment = isRealMoment,
        )
        batch.set(storiesCol.document(story.id), story.toCreateMap())
      }

      batch.commit().await()

      if (isRealMoment) {
        updatePrefs(mapOf("realMomentCompletedToday" to true))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId/messages")
      throw e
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
      title = title.ifBlank { "Untitled Capsule" }.take(120),
      mediaKey = mediaKey.take(80),
      localImageUri = localImageUri?.take(512),
      mood = mood,
      createdAtMillis = now,
      unlockAtMillis = unlockAtMillis,
      isUnlocked = false,
      recipientSummary = recipientSummary.take(120),
    )
    try {
      capsulesCol.document(capsule.id).set(capsule.toCreateMap()).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$userId/capsules/${capsule.id}")
      throw e
    }
  }

  override suspend fun unlockCapsule(capsuleId: String) {
    try {
      capsulesCol.document(capsuleId)
        .update(mapOf("unlocked" to true, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/capsules/$capsuleId")
    }
  }

  override suspend fun markSnapOpened(messageId: String) {
    try {
      messagesCol.document(messageId)
        .update(mapOf("opened" to true, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/messages/$messageId")
    }
  }

  override suspend fun autoDeleteVoiceSnap(messageId: String) {
    try {
      val docRef = messagesCol.document(messageId)
      val snap = docRef.get().await()
      val audioPath = snap.getString("localAudioPath")
      if (!audioPath.isNullOrBlank()) {
        runCatching { File(audioPath).delete() }
      }
      docRef.update(
        mapOf(
          "opened" to true,
          "autoDeleted" to true,
          "localAudioPath" to null,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/messages/$messageId")
    }
  }

  override suspend fun markStoryViewed(storyId: String) {
    try {
      storiesCol.document(storyId)
        .update(mapOf("viewed" to true, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/stories/$storyId")
    }
  }

  override suspend fun useStreakFreeze(squadId: String): Boolean {
    return try {
      val docRef = squadsCol.document(squadId)
      val squad = docRef.get().await().toSquad() ?: return false
      if (squad.freezesRemaining <= 0) return false
      val now = System.currentTimeMillis()
      docRef.update(
        mapOf(
          "freezesRemaining" to squad.freezesRemaining - 1,
          "freezeActiveUntilMillis" to now + ONE_DAY_MILLIS,
          "streakExpiresAtMillis" to maxOf(squad.streakExpiresAtMillis, now) + ONE_DAY_MILLIS,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/squads/$squadId")
      false
    }
  }

  override suspend fun joinVibeZone(zoneId: String, mood: MoodVibe) {
    val now = System.currentTimeMillis()
    try {
      val snapshot = zonesCol.get().await()
      val batch = db.batch()
      snapshot.documents.forEach { doc ->
        val zone = doc.toVibeZone() ?: return@forEach
        val withoutMe = zone.friendIds.filterNot { it == CURRENT_USER_ID }
        if (zone.id == zoneId) {
          batch.update(
            doc.reference,
            mapOf(
              "friendIds" to (listOf(CURRENT_USER_ID) + withoutMe).take(50),
              "activeMood" to mood.name,
              "expiresAtMillis" to now + TWO_HOURS_MILLIS,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else if (zone.friendIds.contains(CURRENT_USER_ID)) {
          batch.update(
            doc.reference,
            mapOf(
              "friendIds" to withoutMe,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.commit().await()
      updatePrefs(mapOf("myZoneId" to zoneId, "activeMood" to mood.name))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/zones/$zoneId")
    }
  }

  private suspend fun updatePrefs(fields: Map<String, Any?>) {
    try {
      val payload = fields.toMutableMap()
      payload["updatedAt"] = FieldValue.serverTimestamp()
      prefsDoc.update(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
        val defaults = UserPreferences().toCreateMap().toMutableMap()
        fields.forEach { (k, v) -> if (v != null) defaults[k] = v else defaults.remove(k) }
        runCatching { prefsDoc.set(defaults).await() }
      } else {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId/prefs/settings")
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId/prefs/settings")
    }
  }
}

// --- Safe Mappers ---

private fun parseMood(raw: Any?): MoodVibe =
  runCatching { MoodVibe.valueOf(raw as? String ?: "") }.getOrDefault(MoodVibe.HYPE)

private fun parseSnapType(raw: Any?): SnapType =
  runCatching { SnapType.valueOf(raw as? String ?: "") }.getOrDefault(SnapType.PHOTO)

private fun parseZoneType(raw: Any?): ZoneType =
  runCatching { ZoneType.valueOf(raw as? String ?: "") }.getOrDefault(ZoneType.COFFEE)

private fun DocumentSnapshot.estimatedData(): Map<String, Any>? =
  getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

private fun DocumentSnapshot.toFriend(): Friend? {
  val d = estimatedData() ?: return null
  return Friend(
    id = id,
    displayName = d["displayName"] as? String ?: return null,
    handle = d["handle"] as? String ?: "@friend",
    initials = d["initials"] as? String ?: "VS",
    currentMood = parseMood(d["currentMood"]),
    lastActiveLabel = d["lastActiveLabel"] as? String ?: "",
  )
}

private fun DocumentSnapshot.toSquad(): Squad? {
  val d = estimatedData() ?: return null
  return Squad(
    id = id,
    name = d["name"] as? String ?: return null,
    memberIds = (d["memberIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
    snappedTodayMemberIds = (d["snappedTodayMemberIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
    streakDays = (d["streakDays"] as? Number)?.toInt() ?: 0,
    streakExpiresAtMillis = (d["streakExpiresAtMillis"] as? Number)?.toLong() ?: 0L,
    freezesRemaining = (d["freezesRemaining"] as? Number)?.toInt() ?: 0,
    freezeActiveUntilMillis = (d["freezeActiveUntilMillis"] as? Number)?.toLong() ?: 0L,
  )
}

private fun DocumentSnapshot.toSnapMessage(): SnapMessage? {
  val d = estimatedData() ?: return null
  return SnapMessage(
    id = id,
    conversationId = d["conversationId"] as? String ?: return null,
    senderId = d["senderId"] as? String ?: return null,
    type = parseSnapType(d["type"]),
    mediaKey = d["mediaKey"] as? String ?: "night_cafe",
    localAudioPath = d["localAudioPath"] as? String,
    localImageUri = d["localImageUri"] as? String,
    voiceDurationSec = (d["voiceDurationSec"] as? Number)?.toInt() ?: 0,
    caption = d["caption"] as? String ?: "",
    mood = parseMood(d["mood"]),
    isOpened = d["opened"] as? Boolean ?: false,
    isAutoDeleted = d["autoDeleted"] as? Boolean ?: false,
    createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    isRealMoment = d["realMoment"] as? Boolean ?: false,
  )
}

private fun DocumentSnapshot.toStoryItem(): StoryItem? {
  val d = estimatedData() ?: return null
  return StoryItem(
    id = id,
    authorId = d["authorId"] as? String ?: return null,
    mediaKey = d["mediaKey"] as? String ?: "night_cafe",
    localImageUri = d["localImageUri"] as? String,
    caption = d["caption"] as? String ?: "",
    mood = parseMood(d["mood"]),
    createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    expiresAtMillis = (d["expiresAtMillis"] as? Number)?.toLong() ?: 0L,
    isViewed = d["viewed"] as? Boolean ?: false,
    isRealMoment = d["realMoment"] as? Boolean ?: false,
  )
}

private fun DocumentSnapshot.toTimeCapsule(): TimeCapsule? {
  val d = estimatedData() ?: return null
  return TimeCapsule(
    id = id,
    authorId = d["authorId"] as? String ?: return null,
    title = d["title"] as? String ?: return null,
    mediaKey = d["mediaKey"] as? String ?: "rooftop_jam",
    localImageUri = d["localImageUri"] as? String,
    mood = parseMood(d["mood"]),
    createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    unlockAtMillis = (d["unlockAtMillis"] as? Number)?.toLong() ?: 0L,
    isUnlocked = d["unlocked"] as? Boolean ?: false,
    recipientSummary = d["recipientSummary"] as? String ?: "",
  )
}

private fun DocumentSnapshot.toVibeZone(): VibeZone? {
  val d = estimatedData() ?: return null
  return VibeZone(
    id = id,
    label = d["label"] as? String ?: return null,
    zoneType = parseZoneType(d["zoneType"]),
    normX = (d["normX"] as? Number)?.toFloat() ?: 0.5f,
    normY = (d["normY"] as? Number)?.toFloat() ?: 0.5f,
    radiusFactor = (d["radiusFactor"] as? Number)?.toFloat() ?: 0.2f,
    activeMood = parseMood(d["activeMood"]),
    friendIds = (d["friendIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
    expiresAtMillis = (d["expiresAtMillis"] as? Number)?.toLong() ?: 0L,
    subtitle = d["subtitle"] as? String ?: "",
  )
}

private fun DocumentSnapshot.toUserPreferences(): UserPreferences? {
  val d = estimatedData() ?: return null
  return UserPreferences(
    activeMood = parseMood(d["activeMood"]),
    ghostMode = d["ghostMode"] as? Boolean ?: false,
    blurShieldAlwaysOn = d["blurShieldAlwaysOn"] as? Boolean ?: true,
    autoExpireZone = d["autoExpireZone"] as? Boolean ?: true,
    realMomentAlerts = d["realMomentAlerts"] as? Boolean ?: true,
    myZoneId = d["myZoneId"] as? String,
    realMomentCompletedToday = d["realMomentCompletedToday"] as? Boolean ?: false,
    promptIndex = (d["promptIndex"] as? Number)?.toInt() ?: 0,
  )
}

private fun Friend.toCreateMap(): Map<String, Any> = mapOf(
  "displayName" to displayName.take(80),
  "handle" to handle.take(60),
  "initials" to initials.take(4),
  "currentMood" to currentMood.name,
  "lastActiveLabel" to lastActiveLabel.take(40),
  "createdAt" to FieldValue.serverTimestamp(),
)

private fun Squad.toCreateMap(): Map<String, Any> = mapOf(
  "name" to name.take(80),
  "memberIds" to memberIds.take(12),
  "snappedTodayMemberIds" to snappedTodayMemberIds.take(12),
  "streakDays" to streakDays.coerceIn(0, 100000),
  "streakExpiresAtMillis" to streakExpiresAtMillis.coerceAtLeast(0L),
  "freezesRemaining" to freezesRemaining.coerceIn(0, 10),
  "freezeActiveUntilMillis" to freezeActiveUntilMillis.coerceAtLeast(0L),
  "createdAt" to FieldValue.serverTimestamp(),
  "updatedAt" to FieldValue.serverTimestamp(),
)

private fun SnapMessage.toCreateMap(): Map<String, Any> =
  mapOf<String, Any?>(
    "conversationId" to conversationId.take(100),
    "senderId" to senderId.take(128),
    "type" to type.name,
    "mediaKey" to mediaKey.take(80),
    "localAudioPath" to localAudioPath?.take(512),
    "localImageUri" to localImageUri?.take(512),
    "voiceDurationSec" to voiceDurationSec.coerceIn(0, 120),
    "caption" to caption.take(500),
    "mood" to mood.name,
    "opened" to isOpened,
    "autoDeleted" to isAutoDeleted,
    "realMoment" to isRealMoment,
    "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null }.mapValues { it.value!! }

private fun StoryItem.toCreateMap(): Map<String, Any> =
  mapOf<String, Any?>(
    "authorId" to authorId.take(128),
    "mediaKey" to mediaKey.take(80),
    "localImageUri" to localImageUri?.take(512),
    "caption" to caption.take(500),
    "mood" to mood.name,
    "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
    "expiresAtMillis" to expiresAtMillis.coerceAtLeast(0L),
    "viewed" to isViewed,
    "realMoment" to isRealMoment,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null }.mapValues { it.value!! }

private fun TimeCapsule.toCreateMap(): Map<String, Any> =
  mapOf<String, Any?>(
    "authorId" to authorId.take(128),
    "title" to title.take(120),
    "mediaKey" to mediaKey.take(80),
    "localImageUri" to localImageUri?.take(512),
    "mood" to mood.name,
    "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
    "unlockAtMillis" to unlockAtMillis.coerceAtLeast(0L),
    "unlocked" to isUnlocked,
    "recipientSummary" to recipientSummary.take(120),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null }.mapValues { it.value!! }

private fun VibeZone.toCreateMap(): Map<String, Any> = mapOf(
  "label" to label.take(80),
  "zoneType" to zoneType.name,
  "normX" to normX.coerceIn(0f, 1f).toDouble(),
  "normY" to normY.coerceIn(0f, 1f).toDouble(),
  "radiusFactor" to radiusFactor.coerceIn(0.05f, 1f).toDouble(),
  "activeMood" to activeMood.name,
  "friendIds" to friendIds.take(50),
  "expiresAtMillis" to expiresAtMillis.coerceAtLeast(0L),
  "subtitle" to subtitle.take(200),
  "updatedAt" to FieldValue.serverTimestamp(),
)

private fun UserPreferences.toCreateMap(): Map<String, Any> =
  mapOf<String, Any?>(
    "activeMood" to activeMood.name,
    "ghostMode" to ghostMode,
    "blurShieldAlwaysOn" to blurShieldAlwaysOn,
    "autoExpireZone" to autoExpireZone,
    "realMomentAlerts" to realMomentAlerts,
    "myZoneId" to myZoneId?.take(80),
    "realMomentCompletedToday" to realMomentCompletedToday,
    "promptIndex" to promptIndex.coerceIn(0, 1000),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null }.mapValues { it.value!! }
