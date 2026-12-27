package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.model.AppTab
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.CURRENT_USER_NAME
import com.example.di.AppContainer
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.CapsuleViewerOverlay
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import com.example.ui.components.HoldToRevealViewer
import com.example.ui.components.PendingCaptureSheet
import com.example.ui.components.RealMomentPromptSheet
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.components.VibeBottomNavBar
import com.example.ui.components.VibeNavRail
import com.example.ui.components.VoiceMomentPlayer
import com.example.ui.screens.CameraHomeScreen
import com.example.ui.screens.ChatsSquadsScreen
import com.example.ui.screens.ProfileStreaksScreen
import com.example.ui.screens.StoriesCapsulesScreen
import com.example.ui.screens.VibeMapScreen
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VibeSnapTheme
import com.example.ui.viewmodel.VibeSnapViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase ops.
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    val container = AppContainer(applicationContext)
    setContent {
      val auth = remember { Firebase.auth }
      var currentUser by remember { mutableStateOf(auth.currentUser) }
      val context = LocalContext.current
      val scope = rememberCoroutineScope()

      DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
          currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
      }

      val user = currentUser
      if (user == null) {
        VibeSnapTheme {
          AuthScreen(
            onSignedIn = { signedInUser -> currentUser = signedInUser },
          )
        }
      } else {
        key(user.uid) {
          val repository = remember(user.uid) { container.createRepository(user) }
          val vm: VibeSnapViewModel = viewModel(
            key = user.uid,
            factory = VibeSnapViewModel.Factory(
              repository = repository,
              geminiService = container.geminiService,
              userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: CURRENT_USER_NAME,
              userEmail = user.email,
            ),
          )
          val state by vm.uiState.collectAsStateWithLifecycle()

          VibeSnapTheme(activeMood = state.preferences.activeMood) {
            VibeSnapApp(
              vm = vm,
              state = state,
              onSignOut = {
                scope.launch {
                  signOutFromGoogle(context)
                }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VibeSnapApp(
  vm: VibeSnapViewModel,
  state: com.example.ui.viewmodel.VibeSnapUiState,
  onSignOut: () -> Unit,
) {
  // Auto-dismiss transient toast banner
  LaunchedEffect(state.nav.toastMessage) {
    if (state.nav.toastMessage != null) {
      delay(2_600L)
      vm.clearToast()
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg),
  ) {
    val isExpanded = maxWidth >= 840.dp

    if (isExpanded) {
      Row(modifier = Modifier.fillMaxSize()) {
        VibeNavRail(
          currentTab = state.nav.currentTab,
          unreadChats = state.unreadSnapCount,
          lockedCapsules = state.lockedCapsuleCount,
          onSelectTab = vm::selectTab,
        )
        Box(modifier = Modifier.weight(1f)) {
          ScreenHost(vm = vm, state = state, onSignOut = onSignOut)
        }
      }
    } else {
      Box(modifier = Modifier.fillMaxSize()) {
        ScreenHost(vm = vm, state = state, onSignOut = onSignOut)
        VibeBottomNavBar(
          currentTab = state.nav.currentTab,
          unreadChats = state.unreadSnapCount,
          lockedCapsules = state.lockedCapsuleCount,
          onSelectTab = vm::selectTab,
          modifier = Modifier.align(Alignment.BottomCenter),
        )
      }
    }

    // Transient feedback toast pill
    AnimatedVisibility(
      visible = state.nav.toastMessage != null,
      enter = slideInVertically { -it } + fadeIn(),
      exit = slideOutVertically { -it } + fadeOut(),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(top = 64.dp, start = 24.dp, end = 24.dp),
    ) {
      state.nav.toastMessage?.let { msg ->
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = ObsidianElevated.copy(alpha = 0.96f),
          border = BorderStroke(1.2.dp, NeonLimeYellow.copy(alpha = 0.75f)),
          tonalElevation = 8.dp,
        ) {
          Text(
            text = msg,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
          )
        }
      }
    }
  }

  // Full-screen interactive overlays & modals
  state.nav.activeRevealSnap?.let { snap ->
    val senderName = if (snap.senderId == CURRENT_USER_ID) "You"
    else state.friendById[snap.senderId]?.displayName ?: "Friend"
    HoldToRevealViewer(
      snap = snap,
      senderName = senderName,
      alwaysBlurShield = state.preferences.blurShieldAlwaysOn,
      onDismiss = vm::closeRevealSnap,
    )
  }

  state.nav.activeVoiceSnap?.let { snap ->
    val senderName = if (snap.senderId == CURRENT_USER_ID) "You"
    else state.friendById[snap.senderId]?.displayName ?: "Friend"
    VoiceMomentPlayer(
      snap = snap,
      senderName = senderName,
      onCompleteAutoDelete = { vm.closeVoiceSnap(autoDelete = true) },
      onDismiss = { vm.closeVoiceSnap(autoDelete = false) },
    )
  }

  state.nav.activeStory?.let { story ->
    val authorName = if (story.authorId == CURRENT_USER_ID) "You"
    else state.friendById[story.authorId]?.displayName ?: "Friend"
    StoryViewerOverlay(
      story = story,
      authorName = authorName,
      onDismiss = { vm.openStory(null) },
    )
  }

  state.nav.activeCapsule?.let { capsule ->
    val authorName = if (capsule.authorId == CURRENT_USER_ID) "You"
    else state.friendById[capsule.authorId]?.displayName ?: "Friend"
    CapsuleViewerOverlay(
      capsule = capsule,
      authorName = authorName,
      nowMillis = state.nowMillis,
      onUnlock = vm::unlockCapsule,
      onDismiss = { vm.openCapsule(null) },
    )
  }

  state.nav.pendingCapture?.let { pending ->
    PendingCaptureSheet(
      pending = pending,
      squads = state.squads,
      friends = state.friends,
      aiCaptionState = state.nav.aiCaptionState,
      onGenerateAiCaption = vm::generateAiCaption,
      onSendSnap = vm::sendPendingSnap,
      onLockCapsule = vm::sendPendingCapsule,
      onDismiss = vm::dismissPendingCapture,
    )
  }

  if (state.nav.showRealMomentSheet) {
    RealMomentPromptSheet(
      prompt = state.currentPrompt,
      completedToday = state.preferences.realMomentCompletedToday,
      aiIdeaState = state.nav.aiIdeaState,
      onGenerateAiIdeas = vm::generateAiVibeIdeas,
      onStartCapture = vm::startRealMomentCapture,
      onShufflePrompt = vm::cycleDailyPrompt,
      onDismiss = { vm.openRealMomentSheet(false) },
    )
  }
}

@Composable
private fun ScreenHost(
  vm: VibeSnapViewModel,
  state: com.example.ui.viewmodel.VibeSnapUiState,
  onSignOut: () -> Unit,
) {
  Crossfade(
    targetState = state.nav.currentTab,
    animationSpec = tween(durationMillis = 200),
    label = "tab_crossfade",
  ) { tab ->
    when (tab) {
      AppTab.MAP -> VibeMapScreen(
        state = state,
        onSelectZone = vm::selectZone,
        onJoinZone = vm::joinZone,
        onToggleGhostMode = vm::toggleGhostMode,
      )
      AppTab.CHATS -> ChatsSquadsScreen(
        state = state,
        onSelectFilter = vm::setChatFilter,
        onOpenConversation = vm::openConversation,
        onOpenSnap = vm::openSnapMessage,
        onQuickReply = vm::sendQuickReplyToThread,
      )
      AppTab.CAMERA -> CameraHomeScreen(
        state = state,
        onSelectMood = vm::setActiveMood,
        onSelectMode = vm::setCaptureMode,
        onFlipCamera = vm::toggleFrontCamera,
        onToggleFlash = vm::toggleFlash,
        onOpenRealMoment = { vm.openRealMomentSheet(true) },
        onCaptured = vm::onCaptured,
      )
      AppTab.STORIES -> StoriesCapsulesScreen(
        state = state,
        onOpenStory = vm::openStory,
        onOpenCapsule = vm::openCapsule,
        onDropCapsule = vm::openCapsuleCapture,
        onOpenRealMoment = { vm.openRealMomentSheet(true) },
      )
      AppTab.PROFILE -> ProfileStreaksScreen(
        state = state,
        onSelectMood = vm::setActiveMood,
        onUseStreakFreeze = vm::activateStreakFreeze,
        onToggleBlurShield = vm::toggleBlurShield,
        onToggleAutoExpireZone = vm::toggleAutoExpireZone,
        onToggleGhostMode = vm::toggleGhostMode,
        onToggleRealMomentAlerts = vm::toggleRealMomentAlerts,
        onSignOut = onSignOut,
      )
    }
  }
}
