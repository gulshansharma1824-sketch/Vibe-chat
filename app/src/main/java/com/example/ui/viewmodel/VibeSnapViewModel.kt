package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiUiState
import com.example.ai.GeminiVibeService
import com.example.ai.GeneratedVibeIdea
import com.example.data.model.AppTab
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.CURRENT_USER_NAME
import com.example.data.model.CaptureMode
import com.example.data.model.ChatFilter
import com.example.data.model.Friend
import com.example.data.model.MoodVibe
import com.example.data.model.RealMomentPrompts
import com.example.data.model.SnapMessage
import com.example.data.model.SnapType
import com.example.data.model.Squad
import com.example.data.model.StoryItem
import com.example.data.model.TimeCapsule
import com.example.data.model.UserPreferences
import com.example.data.model.VibeZone
import com.example.data.repository.VibeSnapRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "VibeSnapViewModel"

@Immutable
data class PendingCapture(
  val mode: CaptureMode,
  val mediaKey: String,
  val localImageUri: String? = null,
  val localAudioPath: String? = null,
  val voiceDurationSec: Int = 0,
  val mood: MoodVibe,
  val isRealMoment: Boolean = false,
)

@Immutable
data class LocalNavState(
  val currentTab: AppTab = AppTab.CAMERA,
  val captureMode: CaptureMode = CaptureMode.SNAP,
  val isFrontCamera: Boolean = false,
  val isFlashOn: Boolean = false,
  val isRealMomentArmed: Boolean = false,
  val chatFilter: ChatFilter = ChatFilter.ALL,
  val selectedConversationId: String? = null,
  val selectedZoneId: String? = null,
  val activeRevealSnap: SnapMessage? = null,
  val activeVoiceSnap: SnapMessage? = null,
  val activeStory: StoryItem? = null,
  val activeCapsule: TimeCapsule? = null,
  val pendingCapture: PendingCapture? = null,
  val showRealMomentSheet: Boolean = false,
  val toastMessage: String? = null,
  val customPromptOverride: String? = null,
  val aiCaptionState: AiUiState<String> = AiUiState.Idle,
  val aiIdeaState: AiUiState<GeneratedVibeIdea> = AiUiState.Idle,
)

@Immutable
data class VibeSnapUiState(
  val isLoading: Boolean = true,
  val nowMillis: Long = System.currentTimeMillis(),
  val userDisplayName: String = CURRENT_USER_NAME,
  val userEmail: String? = null,
  val friends: List<Friend> = emptyList(),
  val squads: List<Squad> = emptyList(),
  val messages: List<SnapMessage> = emptyList(),
  val stories: List<StoryItem> = emptyList(),
  val capsules: List<TimeCapsule> = emptyList(),
  val zones: List<VibeZone> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
  val nav: LocalNavState = LocalNavState(),
) {
  val currentPrompt: String
    get() = nav.customPromptOverride ?: RealMomentPrompts.forIndex(preferences.promptIndex)

  val unreadSnapCount: Int
    get() = messages.count { !it.isOpened && !it.isAutoDeleted && it.senderId != CURRENT_USER_ID && it.type != SnapType.SYSTEM }

  val lockedCapsuleCount: Int
    get() = capsules.count { !it.isUnlocked && it.unlockAtMillis > nowMillis }

  val friendById: Map<String, Friend>
    get() = friends.associateBy { it.id }

  val squadById: Map<String, Squad>
    get() = squads.associateBy { it.id }
}

private data class DataSnapshot(
  val friends: List<Friend>,
  val squads: List<Squad>,
  val messages: List<SnapMessage>,
  val stories: List<StoryItem>,
  val capsules: List<TimeCapsule>,
  val zones: List<VibeZone>,
  val prefs: UserPreferences,
)

class VibeSnapViewModel(
  private val repository: VibeSnapRepository,
  private val geminiService: GeminiVibeService = GeminiVibeService(),
  private val userDisplayName: String = CURRENT_USER_NAME,
  private val userEmail: String? = null,
) : ViewModel() {

  private val navState = MutableStateFlow(LocalNavState())

  private val tickerFlow = flow {
    while (true) {
      emit(System.currentTimeMillis())
      delay(1_000L)
    }
  }

  private val dataFlow = combine(
    repository.friends,
    repository.squads,
    repository.messages,
    repository.stories,
    repository.capsules,
  ) { friends, squads, messages, stories, capsules ->
    Quint(friends, squads, messages, stories, capsules)
  }.combine(
    combine(repository.zones, repository.preferences) { zones, prefs -> zones to prefs }
  ) { q, (zones, prefs) ->
    DataSnapshot(
      friends = q.first,
      squads = q.second,
      messages = q.third,
      stories = q.fourth,
      capsules = q.fifth,
      zones = zones,
      prefs = prefs,
    )
  }

  val uiState: StateFlow<VibeSnapUiState> = combine(
    dataFlow,
    navState,
    tickerFlow,
  ) { data, nav, now ->
    VibeSnapUiState(
      isLoading = false,
      nowMillis = now,
      userDisplayName = userDisplayName,
      userEmail = userEmail,
      friends = data.friends,
      squads = data.squads,
      messages = data.messages,
      stories = data.stories,
      capsules = data.capsules,
      zones = data.zones,
      preferences = data.prefs,
      nav = nav,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = VibeSnapUiState(userDisplayName = userDisplayName, userEmail = userEmail),
  )

  init {
    viewModelScope.launch {
      try {
        repository.seedIfEmpty()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(VM_TAG, "Failed to initialize cloud VibeSnap data", e)
        showToast("Sync error: check your connection")
      }
    }
  }

  fun selectTab(tab: AppTab) {
    navState.update {
      it.copy(
        currentTab = tab,
        selectedConversationId = if (tab != AppTab.CHATS) null else it.selectedConversationId,
        selectedZoneId = if (tab != AppTab.MAP) null else it.selectedZoneId,
      )
    }
  }

  fun setCaptureMode(mode: CaptureMode) {
    navState.update { it.copy(captureMode = mode) }
  }

  fun toggleFrontCamera() {
    navState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
  }

  fun toggleFlash() {
    navState.update { it.copy(isFlashOn = !it.isFlashOn) }
  }

  fun setActiveMood(mood: MoodVibe) {
    viewModelScope.launch {
      repository.setActiveMood(mood)
    }
  }

  fun openRealMomentSheet(open: Boolean) {
    navState.update { it.copy(showRealMomentSheet = open) }
  }

  fun startRealMomentCapture() {
    navState.update {
      it.copy(
        currentTab = AppTab.CAMERA,
        captureMode = CaptureMode.SNAP,
        isRealMomentArmed = true,
        showRealMomentSheet = false,
        toastMessage = "Real Moment camera armed",
      )
    }
  }

  fun cycleDailyPrompt() {
    viewModelScope.launch {
      repository.cycleDailyPrompt()
      navState.update { it.copy(customPromptOverride = null) }
      showToast("New Real Moment prompt unlocked")
    }
  }

  fun openCapsuleCapture() {
    navState.update {
      it.copy(
        currentTab = AppTab.CAMERA,
        captureMode = CaptureMode.TIME_CAPSULE,
        isRealMomentArmed = false,
      )
    }
  }

  fun onCaptured(
    mediaKey: String,
    localImageUri: String? = null,
    localAudioPath: String? = null,
    voiceDurationSec: Int = 0,
  ) {
    val current = navState.value
    val activeMood = uiState.value.preferences.activeMood
    navState.update {
      it.copy(
        pendingCapture = PendingCapture(
          mode = current.captureMode,
          mediaKey = mediaKey,
          localImageUri = localImageUri,
          localAudioPath = localAudioPath,
          voiceDurationSec = voiceDurationSec,
          mood = activeMood,
          isRealMoment = current.isRealMomentArmed,
        ),
        isRealMomentArmed = false,
      )
    }
  }

  fun dismissPendingCapture() {
    navState.update { it.copy(pendingCapture = null, aiCaptionState = AiUiState.Idle) }
  }

  fun resetAiCaption() {
    navState.update { it.copy(aiCaptionState = AiUiState.Idle) }
  }

  fun generateAiCaption(context: Context) {
    val pending = navState.value.pendingCapture ?: return
    val appContext = context.applicationContext
    viewModelScope.launch {
      navState.update { it.copy(aiCaptionState = AiUiState.Loading) }
      try {
        val result = geminiService.streamSnapCaption(
          context = appContext,
          mode = pending.mode,
          mood = pending.mood,
          mediaKey = pending.mediaKey,
          localImageUri = pending.localImageUri,
          onStreaming = { partial ->
            navState.update { it.copy(aiCaptionState = AiUiState.Streaming(partial)) }
          },
        )
        if (result.isNotBlank()) {
          navState.update { it.copy(aiCaptionState = AiUiState.Success(result)) }
        } else {
          navState.update { it.copy(aiCaptionState = AiUiState.Error("Gemini returned an empty caption.")) }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(VM_TAG, "Caption generation timed out after fallback attempt", e)
        navState.update { it.copy(aiCaptionState = AiUiState.Error("Generation timed out. Please try again.")) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(VM_TAG, "Gemini caption generation failed", e)
        navState.update {
          it.copy(aiCaptionState = AiUiState.Error(e.localizedMessage ?: "AI caption failed."))
        }
      }
    }
  }

  fun generateAiVibeIdeas() {
    val activeMood = uiState.value.preferences.activeMood
    viewModelScope.launch {
      navState.update { it.copy(aiIdeaState = AiUiState.Loading) }
      try {
        val idea = geminiService.generateVibeIdeas(activeMood)
        navState.update {
          it.copy(
            aiIdeaState = AiUiState.Success(idea),
            customPromptOverride = idea.prompt,
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(VM_TAG, "Vibe idea generation timed out after fallback attempt", e)
        navState.update { it.copy(aiIdeaState = AiUiState.Error("Gemini timed out. Please try again.")) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(VM_TAG, "Gemini vibe idea generation failed", e)
        navState.update {
          it.copy(aiIdeaState = AiUiState.Error(e.localizedMessage ?: "Could not generate ideas."))
        }
      }
    }
  }

  fun sendPendingSnap(
    targetConversationIds: List<String>,
    postToStory: Boolean,
    caption: String,
  ) {
    val pending = navState.value.pendingCapture ?: return
    if (targetConversationIds.isEmpty() && !postToStory) {
      showToast("Pick at least one friend, squad, or Story")
      return
    }
    val type = if (pending.mode == CaptureMode.VOICE_MOMENT) SnapType.VOICE else SnapType.PHOTO
    viewModelScope.launch {
      try {
        repository.sendSnap(
          conversationIds = targetConversationIds,
          postToStory = postToStory,
          type = type,
          mediaKey = pending.mediaKey,
          localImageUri = pending.localImageUri,
          localAudioPath = pending.localAudioPath,
          voiceDurationSec = pending.voiceDurationSec,
          caption = caption,
          mood = pending.mood,
          isRealMoment = pending.isRealMoment,
        )
        navState.update {
          it.copy(
            pendingCapture = null,
            toastMessage = if (type == SnapType.VOICE) "Voice Moment sent • Auto-deletes after play" else "Snap sent! Streak updated",
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(VM_TAG, "Failed to send snap", e)
        showToast("Could not sync snap. Please try again.")
      }
    }
  }

  fun sendPendingCapsule(
    title: String,
    recipientSummary: String,
    unlockAtMillis: Long,
  ) {
    val pending = navState.value.pendingCapture ?: return
    if (unlockAtMillis <= System.currentTimeMillis()) {
      showToast("Choose a future unlock time")
      return
    }
    viewModelScope.launch {
      try {
        repository.createTimeCapsule(
          title = title,
          mediaKey = pending.mediaKey,
          localImageUri = pending.localImageUri,
          mood = pending.mood,
          unlockAtMillis = unlockAtMillis,
          recipientSummary = recipientSummary,
        )
        navState.update {
          it.copy(
            pendingCapture = null,
            currentTab = AppTab.STORIES,
            toastMessage = "Time-Capsule locked until reveal!",
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(VM_TAG, "Failed to create Time-Capsule", e)
        showToast("Could not lock Time-Capsule. Please try again.")
      }
    }
  }

  fun setChatFilter(filter: ChatFilter) {
    navState.update { it.copy(chatFilter = filter) }
  }

  fun openConversation(conversationId: String?) {
    navState.update { it.copy(selectedConversationId = conversationId) }
  }

  fun openSnapMessage(message: SnapMessage) {
    when (message.type) {
      SnapType.VOICE -> navState.update { it.copy(activeVoiceSnap = message) }
      SnapType.PHOTO, SnapType.VIDEO -> navState.update { it.copy(activeRevealSnap = message) }
      SnapType.SYSTEM -> Unit
    }
  }

  fun closeRevealSnap(markOpened: Boolean) {
    val snap = navState.value.activeRevealSnap
    navState.update { it.copy(activeRevealSnap = null) }
    if (markOpened && snap != null && !snap.isOpened) {
      viewModelScope.launch {
        repository.markSnapOpened(snap.id)
      }
    }
  }

  fun closeVoiceSnap(autoDelete: Boolean) {
    val snap = navState.value.activeVoiceSnap
    navState.update { it.copy(activeVoiceSnap = null) }
    if (autoDelete && snap != null) {
      viewModelScope.launch {
        repository.autoDeleteVoiceSnap(snap.id)
        showToast("Voice Moment listened & auto-deleted")
      }
    }
  }

  fun openStory(story: StoryItem?) {
    navState.update { it.copy(activeStory = story) }
    if (story != null && !story.isViewed) {
      viewModelScope.launch {
        repository.markStoryViewed(story.id)
      }
    }
  }

  fun openCapsule(capsule: TimeCapsule?) {
    navState.update { it.copy(activeCapsule = capsule) }
  }

  fun unlockCapsule(capsule: TimeCapsule) {
    viewModelScope.launch {
      repository.unlockCapsule(capsule.id)
      navState.update {
        it.copy(
          activeCapsule = capsule.copy(isUnlocked = true),
          toastMessage = "Capsule unlocked! ✨",
        )
      }
    }
  }

  fun selectZone(zoneId: String?) {
    navState.update { it.copy(selectedZoneId = zoneId) }
  }

  fun joinZone(zoneId: String, mood: MoodVibe) {
    viewModelScope.launch {
      repository.joinVibeZone(zoneId, mood)
      navState.update {
        it.copy(
          selectedZoneId = null,
          toastMessage = "Vibe live for 2h • Exact GPS never shared",
        )
      }
    }
  }

  fun toggleGhostMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.setGhostMode(enabled)
      showToast(if (enabled) "Ghost Mode ON • Hidden from Vibe Map" else "Ghost Mode OFF • Pick a hangout zone")
    }
  }

  fun toggleBlurShield(enabled: Boolean) {
    viewModelScope.launch {
      repository.setBlurShieldAlwaysOn(enabled)
    }
  }

  fun toggleAutoExpireZone(enabled: Boolean) {
    viewModelScope.launch {
      repository.setAutoExpireZone(enabled)
    }
  }

  fun toggleRealMomentAlerts(enabled: Boolean) {
    viewModelScope.launch {
      repository.setRealMomentAlerts(enabled)
    }
  }

  fun activateStreakFreeze(squadId: String) {
    viewModelScope.launch {
      val ok = repository.useStreakFreeze(squadId)
      showToast(if (ok) "Streak Freeze activated • Protected for 24h" else "Weekly Streak Freeze already used")
    }
  }

  fun sendQuickReplyToThread(conversationId: String, mood: MoodVibe) {
    navState.update {
      it.copy(
        currentTab = AppTab.CAMERA,
        captureMode = CaptureMode.SNAP,
        pendingCapture = PendingCapture(
          mode = CaptureMode.SNAP,
          mediaKey = "night_cafe",
          mood = mood,
          isRealMoment = false,
        ),
      )
    }
  }

  fun showToast(message: String) {
    navState.update { it.copy(toastMessage = message) }
  }

  fun clearToast() {
    navState.update { it.copy(toastMessage = null) }
  }

  class Factory(
    private val repository: VibeSnapRepository,
    private val geminiService: GeminiVibeService = GeminiVibeService(),
    private val userDisplayName: String = CURRENT_USER_NAME,
    private val userEmail: String? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      VibeSnapViewModel(repository, geminiService, userDisplayName, userEmail) as T
  }
}

private data class Quint<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
