package com.example.ui.components

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ai.AiUiState
import com.example.ai.GeneratedVibeIdea
import com.example.data.model.CURRENT_USER_HANDLE
import com.example.data.model.CURRENT_USER_ID
import com.example.data.model.CaptureMode
import com.example.data.model.Friend
import com.example.data.model.SnapMessage
import com.example.data.model.Squad
import com.example.data.model.StoryItem
import com.example.data.model.TimeCapsule
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostedSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.PendingCapture
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

/**
 * Anti-Screenshot Blur Shield ("Hold to Reveal") full-screen snap viewer.
 * Snap remains sharply visible ONLY while pressing and holding the screen.
 */
@Composable
fun HoldToRevealViewer(
  snap: SnapMessage,
  senderName: String,
  alwaysBlurShield: Boolean,
  onDismiss: (markOpened: Boolean) -> Unit,
) {
  BackHandler { onDismiss(false) }

  val view = LocalView.current
  var isHolding by remember { mutableStateOf(!alwaysBlurShield) }
  var hasRevealed by remember { mutableStateOf(false) }
  var remainingMs by remember { mutableIntStateOf(6_000) }
  val timeStampLabel = remember {
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
  }

  LaunchedEffect(isHolding) {
    if (isHolding) {
      hasRevealed = true
      while (isHolding && remainingMs > 0) {
        delay(80L)
        remainingMs = (remainingMs - 80).coerceAtLeast(0)
      }
      if (remainingMs <= 0) {
        onDismiss(true)
      }
    }
  }

  val blurRadius by animateDpAsState(
    targetValue = if (isHolding) 0.dp else 28.dp,
    animationSpec = tween(durationMillis = 160),
    label = "shield_blur",
  )
  val veilAlpha by animateFloatAsState(
    targetValue = if (isHolding) 0f else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.35f else 0.92f,
    animationSpec = tween(durationMillis = 160),
    label = "shield_veil",
  )

  Dialog(
    onDismissRequest = { onDismiss(hasRevealed) },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg)
        .pointerInput(Unit) {
          detectTapGestures(
            onPress = {
              view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
              isHolding = true
              tryAwaitRelease()
              isHolding = false
            },
          )
        }
        .testTag("hold_to_reveal_surface"),
    ) {
      VibeMediaImage(
        mediaKey = snap.mediaKey,
        localImageUri = snap.localImageUri,
        contentDescription = "Disappearing snap from $senderName",
        modifier = Modifier
          .fillMaxSize()
          .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier),
      )

      // Dark frost fallback veil for pre-API-31 & extra privacy contrast
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(ObsidianBg.copy(alpha = veilAlpha)),
      )

      // Subtle diagonal watermark overlay while revealed
      AnimatedVisibility(
        visible = isHolding,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .rotate(-22f),
          verticalArrangement = Arrangement.SpaceEvenly,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          repeat(5) {
            Text(
              text = "$CURRENT_USER_HANDLE  •  VIBESNAP SHIELD  •  $timeStampLabel",
              style = MonoTimerStyle.copy(fontSize = 11.sp),
              color = Color.White.copy(alpha = 0.22f),
              maxLines = 1,
            )
          }
        }
      }

      // Top bar
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LinearProgressIndicator(
          progress = { remainingMs / 6_000f },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = NeonLimeYellow,
          trackColor = Color.White.copy(alpha = 0.22f),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            VibeAvatar(
              userId = snap.senderId,
              initials = senderName.take(2).uppercase(),
              size = 38.dp,
              ringColor = snap.mood.accentColor(),
            )
            Column {
              Text(
                text = senderName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                MoodPillBadge(mood = snap.mood)
                if (snap.isRealMoment) {
                  Text(
                    text = "REAL",
                    style = MonoTimerStyle.copy(fontSize = 10.sp),
                    color = ElectricCyan,
                  )
                }
              }
            }
          }

          Surface(
            color = ObsidianBg.copy(alpha = 0.65f),
            shape = CircleShape,
          ) {
            IconButton(
              onClick = { onDismiss(hasRevealed) },
              modifier = Modifier.testTag("close_reveal_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.cd_close_viewer),
                tint = TextPrimary,
              )
            }
          }
        }
      }

      // Center shield prompt when NOT holding
      AnimatedVisibility(
        visible = !isHolding,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = ObsidianBg.copy(alpha = 0.84f),
          border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.7f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Security,
              contentDescription = null,
              tint = ElectricCyan,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = stringResource(R.string.hold_to_reveal_hint),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = NeonLimeYellow,
            )
            Text(
              text = stringResource(R.string.hold_to_reveal_sub),
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Bottom caption when revealed
      AnimatedVisibility(
        visible = isHolding,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 16.dp, vertical = 24.dp),
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = ObsidianBg.copy(alpha = 0.76f),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, BorderHairline),
        ) {
          Text(
            text = snap.caption,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          )
        }
      }
    }
  }
}

/**
 * 10-second animated waveform Voice Moment player layered over a blurry background photo.
 * Automatically deletes the moment after listening completes.
 */
@Composable
fun VoiceMomentPlayer(
  snap: SnapMessage,
  senderName: String,
  onCompleteAutoDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler { onDismiss() }

  val durationSec = snap.voiceDurationSec.coerceIn(3, 10)
  val playerHelper = remember { VoicePlayerHelper() }
  var isPlaying by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0f) }
  var dissolving by remember { mutableStateOf(false) }
  val bars = remember {
    List(24) { idx -> (0.28f + 0.58f * kotlin.math.abs(sin(idx * 0.65f))) }
  }

  DisposableEffect(Unit) {
    onDispose { playerHelper.stop() }
  }

  LaunchedEffect(isPlaying) {
    if (isPlaying) {
      val startedReal = playerHelper.play(snap.localAudioPath) {
        progress = 1f
      }
      val totalMs = durationSec * 1_000L
      val stepMs = 80L
      var elapsed = (progress * totalMs).toLong()
      while (isPlaying && elapsed < totalMs) {
        delay(stepMs)
        elapsed += stepMs
        progress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
      }
      if (progress >= 1f || !startedReal && elapsed >= totalMs) {
        dissolving = true
        delay(450L)
        onCompleteAutoDelete()
      }
    }
  }

  val scale by animateFloatAsState(
    targetValue = if (dissolving) 0.85f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "voice_dissolve_scale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (dissolving) 0f else 1f,
    animationSpec = tween(420),
    label = "voice_dissolve_alpha",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg)
        .alpha(alpha)
        .scale(scale),
    ) {
      // Blurry background photo
      VibeMediaImage(
        mediaKey = snap.mediaKey,
        localImageUri = snap.localImageUri,
        contentDescription = null,
        modifier = Modifier
          .fillMaxSize()
          .blur(26.dp),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(ObsidianBg.copy(alpha = 0.68f)),
      )

      // Top bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          VibeAvatar(
            userId = snap.senderId,
            initials = senderName.take(2).uppercase(),
            size = 40.dp,
            ringColor = ElectricCyan,
          )
          Column {
            Text(senderName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
              "Voice Moment • Auto-deletes after play",
              style = MaterialTheme.typography.bodySmall,
              color = ElectricCyan,
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_viewer), tint = TextPrimary)
        }
      }

      // Center waveform player card
      Surface(
        modifier = Modifier
          .align(Alignment.Center)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(28.dp),
        color = ObsidianElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          MoodPillBadge(mood = snap.mood)
          Text(
            text = snap.caption,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
          )

          // Animated waveform bars
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(64.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            bars.forEachIndexed { idx, baseAmp ->
              val barPos = idx.toFloat() / bars.size
              val active = barPos <= progress
              val wobble = if (isPlaying) {
                (0.75f + 0.35f * kotlin.math.abs(sin(progress * 28f + idx)))
              } else 1f
              Box(
                modifier = Modifier
                  .width(5.dp)
                  .height((10 + baseAmp * 46 * wobble).dp.coerceAtMost(60.dp))
                  .clip(RoundedCornerShape(999.dp))
                  .background(
                    if (active) Brush.verticalGradient(listOf(NeonLimeYellow, ElectricCyan))
                    else Brush.verticalGradient(listOf(BorderHairline, FrostedSlate))
                  ),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = String.format("0:%02d", (progress * durationSec).toInt()),
              style = MonoTimerStyle,
              color = ElectricCyan,
            )
            Text(
              text = String.format("0:%02d", durationSec),
              style = MonoTimerStyle,
              color = TextSecondary,
            )
          }

          Button(
            onClick = { isPlaying = !isPlaying },
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("voice_play_button"),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (dissolving) CoralPulse else ElectricCyan,
              contentColor = TextOnNeon,
            ),
          ) {
            Icon(
              imageVector = when {
                dissolving -> Icons.Filled.DeleteOutline
                isPlaying -> Icons.Filled.GraphicEq
                else -> Icons.Filled.PlayArrow
              },
              contentDescription = stringResource(R.string.cd_voice_play),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = when {
                dissolving -> "Auto-Deleting..."
                isPlaying -> "Listening..."
                else -> "Play & Auto-Delete"
              },
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

/**
 * Full-screen 24-hour Friend Story viewer.
 */
@Composable
fun StoryViewerOverlay(
  story: StoryItem,
  authorName: String,
  onDismiss: () -> Unit,
) {
  BackHandler { onDismiss() }
  var progress by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(story.id) {
    val step = 50L
    var elapsed = 0L
    while (elapsed < 5_000L) {
      delay(step)
      elapsed += step
      progress = (elapsed / 5_000f).coerceIn(0f, 1f)
    }
    onDismiss()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg)
        .clickable { onDismiss() },
    ) {
      VibeMediaImage(
        mediaKey = story.mediaKey,
        localImageUri = story.localImageUri,
        contentDescription = "Story by $authorName",
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(ObsidianBg.copy(alpha = 0.65f), Color.Transparent, ObsidianBg.copy(alpha = 0.85f))
            )
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp)),
          color = story.mood.accentColor(),
          trackColor = Color.White.copy(alpha = 0.25f),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            VibeAvatar(
              userId = story.authorId,
              initials = authorName.take(2).uppercase(),
              size = 38.dp,
              ringColor = story.mood.accentColor(),
            )
            Column {
              Text(authorName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
              MoodPillBadge(mood = story.mood)
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_viewer), tint = TextPrimary)
          }
        }
      }

      Surface(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(16.dp),
        color = ObsidianBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, story.mood.accentColor().copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (story.isRealMoment) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonLimeYellow, modifier = Modifier.size(16.dp))
          }
          Text(story.caption, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        }
      }
    }
  }
}

/**
 * Time-Capsule Viewer with live countdown blur lock + smooth spring unlock reveal.
 */
@Composable
fun CapsuleViewerOverlay(
  capsule: TimeCapsule,
  authorName: String,
  nowMillis: Long,
  onUnlock: (TimeCapsule) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler { onDismiss() }

  val isUnlocked = capsule.isUnlocked || nowMillis >= capsule.unlockAtMillis
  val blurDp by animateDpAsState(
    targetValue = if (isUnlocked) 0.dp else 28.dp,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "capsule_blur",
  )
  val revealScale by animateFloatAsState(
    targetValue = if (isUnlocked) 1f else 0.94f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "capsule_scale",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg),
    ) {
      VibeMediaImage(
        mediaKey = capsule.mediaKey,
        localImageUri = capsule.localImageUri,
        contentDescription = capsule.title,
        modifier = Modifier
          .fillMaxSize()
          .scale(revealScale)
          .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier),
      )

      if (!isUnlocked) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.45f else 0.88f)),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(ObsidianBg.copy(alpha = 0.55f), Color.Transparent, ObsidianBg.copy(alpha = 0.88f))
              )
            ),
        )
      }

      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
            contentDescription = null,
            tint = if (isUnlocked) NeonLimeYellow else ElectricCyan,
          )
          Text(
            text = if (isUnlocked) "CAPSULE UNLOCKED" else "TIME-CAPSULE LOCKED",
            style = MaterialTheme.typography.labelLarge,
            color = if (isUnlocked) NeonLimeYellow else ElectricCyan,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_viewer), tint = TextPrimary)
        }
      }

      if (!isUnlocked) {
        Surface(
          modifier = Modifier
            .align(Alignment.Center)
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
          shape = RoundedCornerShape(28.dp),
          color = ObsidianElevated.copy(alpha = 0.88f),
          border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.6f)),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = capsule.title,
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "From $authorName • For ${capsule.recipientSummary}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = formatCountdown(capsule.unlockAtMillis, nowMillis),
              style = MonoTimerStyle.copy(fontSize = 32.sp, letterSpacing = 2.sp),
              color = ElectricCyan,
            )
            Text(
              text = "Blurred until unlock time arrives",
              style = MaterialTheme.typography.bodySmall,
              color = TextTertiary,
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = { onUnlock(capsule) },
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("preview_unlock_capsule_button"),
              shape = RoundedCornerShape(999.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = NeonLimeYellow,
                contentColor = TextOnNeon,
              ),
            ) {
              Icon(Icons.Filled.LockOpen, contentDescription = stringResource(R.string.cd_unlock_capsule))
              Spacer(Modifier.width(8.dp))
              Text("Preview Unlock Now", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      } else {
        Surface(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(16.dp),
          shape = RoundedCornerShape(22.dp),
          color = ObsidianBg.copy(alpha = 0.80f),
          border = BorderStroke(1.dp, NeonLimeYellow.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MoodPillBadge(mood = capsule.mood)
              Text(
                text = "For ${capsule.recipientSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            Text(capsule.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
              text = "Captured by $authorName",
              style = MaterialTheme.typography.bodyMedium,
              color = MintGlow,
            )
          }
        }
      }
    }
  }
}

/**
 * Post-capture composer for Snaps, 10s Voice Moments, and locked Time-Capsules.
 */
@Composable
fun PendingCaptureSheet(
  pending: PendingCapture,
  squads: List<Squad>,
  friends: List<Friend>,
  aiCaptionState: AiUiState<String>,
  onGenerateAiCaption: (Context) -> Unit,
  onSendSnap: (targets: List<String>, postToStory: Boolean, caption: String) -> Unit,
  onLockCapsule: (title: String, recipientSummary: String, unlockAtMillis: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler { onDismiss() }

  val context = LocalContext.current
  val isCapsule = pending.mode == CaptureMode.TIME_CAPSULE
  var caption by remember { mutableStateOf(if (pending.isRealMoment) "Real Moment check" else "") }
  var capsuleTitle by remember { mutableStateOf("") }
  var postToStory by remember { mutableStateOf(true) }
  var selectedUnlockOption by remember { mutableIntStateOf(0) }
  val unlockOptions = listOf(
    "+1 min demo" to 60_000L,
    "In 3 hours" to 3L * 3600_000L,
    "Tomorrow" to 24L * 3600_000L,
    "In 3 days" to 3L * 24L * 3600_000L,
  )
  val selectedTargets = remember {
    mutableStateListOf<String>().apply {
      squads.firstOrNull()?.id?.let { add(it) }
    }
  }

  // Stream Gemini caption/title live into the input field
  LaunchedEffect(aiCaptionState) {
    when (aiCaptionState) {
      is AiUiState.Streaming -> {
        if (isCapsule) capsuleTitle = aiCaptionState.partialText else caption = aiCaptionState.partialText
      }
      is AiUiState.Success -> {
        if (isCapsule) capsuleTitle = aiCaptionState.data else caption = aiCaptionState.data
      }
      else -> Unit
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg.copy(alpha = 0.96f))
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = when (pending.mode) {
              CaptureMode.SNAP -> "Send Snap"
              CaptureMode.TIME_CAPSULE -> "Lock Time-Capsule"
              CaptureMode.VOICE_MOMENT -> "Send Voice Moment"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_viewer), tint = TextPrimary)
          }
        }

        // Captured preview card
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, pending.mood.accentColor().copy(alpha = 0.65f), RoundedCornerShape(22.dp)),
        ) {
          VibeMediaImage(
            mediaKey = pending.mediaKey,
            localImageUri = pending.localImageUri,
            contentDescription = "Captured moment preview",
            modifier = Modifier
              .fillMaxSize()
              .then(if (isCapsule || pending.mode == CaptureMode.VOICE_MOMENT) Modifier.blur(12.dp) else Modifier),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(ObsidianBg.copy(alpha = if (isCapsule) 0.42f else 0.25f)),
          )
          Row(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MoodPillBadge(mood = pending.mood)
            if (pending.isRealMoment) {
              Surface(color = NeonLimeYellow, shape = RoundedCornerShape(999.dp)) {
                Text(
                  text = "REAL MOMENT",
                  style = MonoTimerStyle.copy(fontSize = 10.sp),
                  color = TextOnNeon,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
          if (pending.mode == CaptureMode.VOICE_MOMENT) {
            Row(
              modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianBg.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCyan)
              Text(
                text = "Voice note • ${pending.voiceDurationSec}s • Auto-deletes",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
              )
            }
          } else if (isCapsule) {
            Column(
              modifier = Modifier.align(Alignment.Center),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
              Text("Sealed Until Unlock", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
          }
        }

        // Caption / Title input + Gemini AI Magic Spark
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isCapsule) "Capsule Title" else "Caption",
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
            )
            val isAiBusy = aiCaptionState is AiUiState.Loading || aiCaptionState is AiUiState.Streaming
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(enabled = !isAiBusy) { onGenerateAiCaption(context) }
                .testTag("ai_magic_caption_button"),
              color = ElectricCyan.copy(alpha = 0.16f),
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                if (isAiBusy) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.8.dp,
                    color = ElectricCyan,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(14.dp),
                  )
                }
                Text(
                  text = if (isAiBusy) "Writing..." else "AI Magic",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = ElectricCyan,
                )
              }
            }
          }

          OutlinedTextField(
            value = if (isCapsule) capsuleTitle else caption,
            onValueChange = { if (isCapsule) capsuleTitle = it else caption = it },
            label = { Text(if (isCapsule) "Lock title for later" else "Add a quick vibe caption") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("capture_caption_input"),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = NeonLimeYellow,
              unfocusedBorderColor = BorderHairline,
              focusedLabelColor = NeonLimeYellow,
              unfocusedLabelColor = TextSecondary,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              focusedContainerColor = GraphiteCard,
              unfocusedContainerColor = GraphiteCard,
            ),
          )

          if (aiCaptionState is AiUiState.Error) {
            Text(
              text = aiCaptionState.message,
              style = MaterialTheme.typography.bodySmall,
              color = CoralPulse,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
          }
        }

        if (isCapsule) {
          Text("Unlock Schedule", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(unlockOptions.indices.toList()) { idx ->
              val selected = idx == selectedUnlockOption
              Surface(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { selectedUnlockOption = idx }
                  .testTag("capsule_time_chip_$idx"),
                color = if (selected) ElectricCyan else GraphiteCard,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (selected) ElectricCyan else BorderHairline),
              ) {
                Text(
                  text = unlockOptions[idx].first,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) TextOnNeon else TextPrimary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
              }
            }
          }
        } else {
          // Story toggle chip
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { postToStory = !postToStory },
            color = if (postToStory) NeonLimeYellow.copy(alpha = 0.14f) else GraphiteCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (postToStory) NeonLimeYellow else BorderHairline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonLimeYellow)
                Column {
                  Text("My 24h Story", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                  Text("Visible in Stories & Capsules", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
              }
              if (postToStory) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = NeonLimeYellow)
              }
            }
          }

          // Squads section
          Text("Send to Squads (keeps streak alive!)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            squads.forEach { squad ->
              val selected = selectedTargets.contains(squad.id)
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    if (selected) selectedTargets.remove(squad.id) else selectedTargets.add(squad.id)
                  }
                  .testTag("target_squad_${squad.id}"),
                color = if (selected) ElectricCyan.copy(alpha = 0.14f) else GraphiteCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (selected) ElectricCyan else BorderHairline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.2f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.Filled.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    }
                    Column {
                      Text(squad.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                      Text(
                        "🔥 ${squad.streakDays}d streak • ${squad.snappedTodayMemberIds.size}/${squad.memberIds.size} today",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                      )
                    }
                  }
                  if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = ElectricCyan)
                  }
                }
              }
            }
          }

          // Friends quick picker
          Text("Direct Friends", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(friends) { friend ->
              val selected = selectedTargets.contains(friend.id)
              Column(
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    if (selected) selectedTargets.remove(friend.id) else selectedTargets.add(friend.id)
                  }
                  .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                VibeAvatar(
                  userId = friend.id,
                  initials = friend.initials,
                  size = 48.dp,
                  ringColor = if (selected) NeonLimeYellow else null,
                )
                Text(
                  text = friend.displayName,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) NeonLimeYellow else TextSecondary,
                  maxLines = 1,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(6.dp))
        Button(
          onClick = {
            if (isCapsule) {
              val durationMs = unlockOptions[selectedUnlockOption].second
              val label = squads.firstOrNull()?.name ?: "Close Friends"
              onLockCapsule(
                capsuleTitle.ifBlank { "${pending.mood.label} Capsule" },
                label,
                System.currentTimeMillis() + durationMs,
              )
            } else {
              onSendSnap(selectedTargets.toList(), postToStory, caption)
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("confirm_send_button"),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isCapsule) ElectricCyan else NeonLimeYellow,
            contentColor = TextOnNeon,
          ),
        ) {
          Icon(
            imageVector = if (isCapsule) Icons.Filled.Lock else Icons.AutoMirrored.Filled.Send,
            contentDescription = null,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isCapsule) "Lock Time-Capsule" else "Send Vibe",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
          )
        }
      }
    }
  }
}

/**
 * Daily "Real Moment" prompt dialog to trigger authentic unedited capture.
 */
@Composable
fun RealMomentPromptSheet(
  prompt: String,
  completedToday: Boolean,
  aiIdeaState: AiUiState<GeneratedVibeIdea>,
  onGenerateAiIdeas: () -> Unit,
  onStartCapture: () -> Unit,
  onShufflePrompt: () -> Unit,
  onDismiss: () -> Unit,
) {
  val isAiLoading = aiIdeaState is AiUiState.Loading
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = ObsidianElevated,
      border = BorderStroke(1.5.dp, NeonLimeYellow.copy(alpha = 0.6f)),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = ElectricCyan.copy(alpha = 0.16f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
            Text("DAILY REAL MOMENT", style = MonoTimerStyle.copy(fontSize = 10.sp), color = ElectricCyan)
          }
        }
        Text(
          text = prompt,
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = if (completedToday) {
            "You already dropped today's Real Moment — spark a bonus vibe below!"
          } else {
            "No filters, no overthinking. Share one genuine frame with your squads."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )

        // Gemini structured vibe ideas card
        when (aiIdeaState) {
          is AiUiState.Success -> {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = GraphiteCard,
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "SQUAD CHALLENGE",
                  style = MonoTimerStyle.copy(fontSize = 9.sp),
                  color = NeonLimeYellow,
                )
                Text(
                  text = aiIdeaState.data.squadChallenge,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = "CAPSULE IDEA",
                  style = MonoTimerStyle.copy(fontSize = 9.sp),
                  color = ElectricCyan,
                )
                Text(
                  text = aiIdeaState.data.capsuleIdea,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary,
                )
              }
            }
          }
          is AiUiState.Error -> {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = CoralPulse.copy(alpha = 0.14f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, CoralPulse.copy(alpha = 0.5f)),
            ) {
              Text(
                text = aiIdeaState.message,
                style = MaterialTheme.typography.bodySmall,
                color = CoralPulse,
                modifier = Modifier.padding(12.dp),
                textAlign = TextAlign.Center,
              )
            }
          }
          else -> Unit
        }

        Spacer(Modifier.height(2.dp))
        Button(
          onClick = onStartCapture,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("start_real_moment_button"),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = NeonLimeYellow,
            contentColor = TextOnNeon,
          ),
        ) {
          Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Shoot Real Moment", style = MaterialTheme.typography.labelLarge)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable(enabled = !isAiLoading) { onGenerateAiIdeas() }
              .testTag("gemini_spark_prompt_button"),
            color = ElectricCyan.copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (isAiLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = ElectricCyan,
                )
              } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
              }
              Text(
                text = if (isAiLoading) "Sparking..." else "Spark with Gemini",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = ElectricCyan,
              )
            }
          }

          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { onShufflePrompt() },
            color = Color.Transparent,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
              Text("Shuffle", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = TextSecondary)
            }
          }
        }
      }
    }
  }
}
