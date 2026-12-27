package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.CaptureMode
import com.example.data.model.MoodVibe
import com.example.ui.components.VibeMediaImage
import com.example.ui.components.VoiceRecorderHelper
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalMoodTheme
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.accentColor
import com.example.ui.viewmodel.VibeSnapUiState
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.sin
import kotlin.random.Random

private fun MoodVibe.previewSceneKey(): String = when (this) {
  MoodVibe.HYPE -> "park_sunset"
  MoodVibe.CHILL -> "night_cafe"
  MoodVibe.LATE_NIGHT -> "study_desk"
  MoodVibe.STUDY -> "study_desk"
  MoodVibe.DESI_SWAG -> "rooftop_jam"
}

@Composable
fun CameraHomeScreen(
  state: VibeSnapUiState,
  onSelectMood: (MoodVibe) -> Unit,
  onSelectMode: (CaptureMode) -> Unit,
  onFlipCamera: () -> Unit,
  onToggleFlash: () -> Unit,
  onOpenRealMoment: () -> Unit,
  onCaptured: (mediaKey: String, localImageUri: String?, localAudioPath: String?, voiceDurationSec: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val view = LocalView.current
  val moodTheme = LocalMoodTheme.current
  val activeMood = state.preferences.activeMood
  val captureMode = state.nav.captureMode

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    )
  }
  var hasMicPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    )
  }
  var cameraBindFailed by remember { mutableStateOf(false) }
  var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
  var flashOverlayAlpha by remember { mutableFloatStateOf(0f) }

  // Voice recording state
  val voiceRecorder = remember { VoiceRecorderHelper(context) }
  var isRecordingVoice by remember { mutableStateOf(false) }
  var voiceSeconds by remember { mutableIntStateOf(0) }
  val waveBars = remember { mutableStateListOf<Float>().apply { repeat(22) { add(0.25f) } } }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
    if (granted) cameraBindFailed = false
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasMicPermission = granted
    if (granted && captureMode == CaptureMode.VOICE_MOMENT) {
      isRecordingVoice = true
      voiceSeconds = 0
      voiceRecorder.start()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      voiceRecorder.stop()
    }
  }

  // Trigger brief flash shutter shimmer
  LaunchedEffect(flashOverlayAlpha) {
    if (flashOverlayAlpha > 0f) {
      delay(110L)
      flashOverlayAlpha = 0f
    }
  }

  // Voice recording 10-second loop + live waveform
  LaunchedEffect(isRecordingVoice) {
    if (isRecordingVoice) {
      var elapsedMs = 0
      while (isRecordingVoice && elapsedMs < 10_000) {
        delay(120L)
        elapsedMs += 120
        voiceSeconds = (elapsedMs / 1_000).coerceAtMost(10)
        val liveAmp = if (hasMicPermission) {
          voiceRecorder.amplitudeNormalized()
        } else {
          (0.22f + 0.65f * kotlin.math.abs(sin(elapsedMs * 0.014f)) + Random.nextFloat() * 0.12f).coerceIn(0.15f, 1f)
        }
        waveBars.removeAt(0)
        waveBars.add(liveAmp)
      }
      if (isRecordingVoice) {
        isRecordingVoice = false
        val path = voiceRecorder.stop()
        onCaptured(activeMood.previewSceneKey(), null, path, voiceSeconds.coerceAtLeast(1))
      }
    }
  }

  val previewSceneKey = activeMood.previewSceneKey()

  fun triggerPhotoCapture() {
    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    flashOverlayAlpha = 0.72f
    val capture = imageCaptureRef
    if (hasCameraPermission && !cameraBindFailed && capture != null) {
      val file = File(context.cacheDir, "snap_${System.currentTimeMillis()}.jpg")
      val output = ImageCapture.OutputFileOptions.Builder(file).build()
      capture.takePicture(
        output,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
          override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            onCaptured(previewSceneKey, file.absolutePath, null, 0)
          }

          override fun onError(exception: ImageCaptureException) {
            onCaptured(previewSceneKey, null, null, 0)
          }
        },
      )
    } else {
      onCaptured(previewSceneKey, null, null, 0)
    }
  }

  fun toggleVoiceCapture() {
    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    if (isRecordingVoice) {
      isRecordingVoice = false
      val path = voiceRecorder.stop()
      onCaptured(previewSceneKey, null, path, voiceSeconds.coerceAtLeast(1))
    } else {
      if (hasMicPermission) {
        voiceSeconds = 0
        voiceRecorder.start()
        isRecordingVoice = true
      } else {
        // Request mic, or user can tap again to use waveform preview mode
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        voiceSeconds = 0
        isRecordingVoice = true
      }
    }
  }

  val previewView = remember(context) {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  // Update flash mode in-place without unbinding or reconfiguring CameraX
  LaunchedEffect(state.nav.isFlashOn, imageCaptureRef) {
    imageCaptureRef?.flashMode =
      if (state.nav.isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
  }

  // Bind CameraX ONLY when permission, lens selection, or lifecycle changes (never on recomposition!)
  LaunchedEffect(hasCameraPermission, state.nav.isFrontCamera, lifecycleOwner, cameraBindFailed) {
    if (!hasCameraPermission || cameraBindFailed) return@LaunchedEffect
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
      runCatching {
        val provider = providerFuture.get()
        val preferredSelector = if (state.nav.isFrontCamera) {
          CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
          CameraSelector.DEFAULT_BACK_CAMERA
        }
        val selector = when {
          provider.hasCamera(preferredSelector) -> preferredSelector
          provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
          provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
          else -> {
            cameraBindFailed = true
            return@addListener
          }
        }
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        val imageCapture = ImageCapture.Builder()
          .setFlashMode(
            if (state.nav.isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
          )
          .build()

        provider.unbindAll()
        val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        camera.cameraInfo.cameraState.observe(lifecycleOwner) { camState ->
          val error = camState.error
          if (error != null && camState.type == CameraState.Type.CLOSED) {
            Log.w("CameraHomeScreen", "CameraX closed with error ${error.code}; switching to studio preview")
            cameraBindFailed = true
          } else if (error != null && error.type == CameraState.ErrorType.CRITICAL) {
            Log.w("CameraHomeScreen", "CameraX critical error ${error.code}; switching to studio preview")
            cameraBindFailed = true
          }
        }
        imageCaptureRef = imageCapture
      }.onFailure { err ->
        Log.w("CameraHomeScreen", "Failed to bind CameraX; using studio preview fallback", err)
        cameraBindFailed = true
      }
    }, ContextCompat.getMainExecutor(context))
  }

  DisposableEffect(lifecycleOwner) {
    onDispose {
      runCatching {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        if (providerFuture.isDone) {
          providerFuture.get().unbindAll()
        }
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg),
  ) {
    // Layer 1: Live CameraX Viewfinder OR Aesthetic Studio Scene Fallback
    if (hasCameraPermission && !cameraBindFailed) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { previewView },
      )
    } else {
      VibeMediaImage(
        mediaKey = previewSceneKey,
        localImageUri = null,
        contentDescription = "Camera studio scene preview",
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Layer 2: Mood-reactive vignette & corner viewfinder brackets
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              ObsidianBg.copy(alpha = 0.65f),
              moodTheme.accent.copy(alpha = 0.08f),
              Color.Transparent,
              ObsidianBg.copy(alpha = 0.88f),
            )
          )
        ),
    )

    // Geometric neon viewfinder brackets
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp, vertical = 128.dp),
    ) {
      val cornerLen = 28.dp.toPx()
      val stroke = 2.5.dp.toPx()
      val color = moodTheme.accent.copy(alpha = if (state.nav.isRealMomentArmed) 0.95f else 0.55f)
      // Top-left
      drawLine(color, Offset(0f, 0f), Offset(cornerLen, 0f), stroke, StrokeCap.Round)
      drawLine(color, Offset(0f, 0f), Offset(0f, cornerLen), stroke, StrokeCap.Round)
      // Top-right
      drawLine(color, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), stroke, StrokeCap.Round)
      drawLine(color, Offset(size.width, 0f), Offset(size.width, cornerLen), stroke, StrokeCap.Round)
      // Bottom-left
      drawLine(color, Offset(0f, size.height), Offset(cornerLen, size.height), stroke, StrokeCap.Round)
      drawLine(color, Offset(0f, size.height), Offset(0f, size.height - cornerLen), stroke, StrokeCap.Round)
      // Bottom-right
      drawLine(color, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), stroke, StrokeCap.Round)
      drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), stroke, StrokeCap.Round)
    }

    // Flash shutter shimmer
    if (flashOverlayAlpha > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(NeonLimeYellow.copy(alpha = flashOverlayAlpha)),
      )
    }

    // Layer 3: Top floating bar
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Brand badge
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "VibeSnap",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.5).sp,
            ),
            color = TextPrimary,
          )
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(moodTheme.accent),
          )
        }

        // Camera control buttons (48dp touch targets)
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = ObsidianBg.copy(alpha = 0.62f),
            shape = CircleShape,
            border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.7f)),
          ) {
            IconButton(
              onClick = onToggleFlash,
              modifier = Modifier.testTag("camera_flash_button"),
            ) {
              Icon(
                imageVector = if (state.nav.isFlashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                contentDescription = stringResource(R.string.cd_toggle_flash),
                tint = if (state.nav.isFlashOn) NeonLimeYellow else TextPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Surface(
            color = ObsidianBg.copy(alpha = 0.62f),
            shape = CircleShape,
            border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.7f)),
          ) {
            IconButton(
              onClick = onFlipCamera,
              modifier = Modifier.testTag("camera_flip_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Cameraswitch,
                contentDescription = stringResource(R.string.cd_flip_camera),
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // One-Tap "Real Moment" Daily Prompt pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier
            .weight(1f, fill = false)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onOpenRealMoment() }
            .testTag("real_moment_pill"),
          color = ObsidianBg.copy(alpha = 0.72f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(
            width = 1.dp,
            color = if (state.nav.isRealMomentArmed) NeonLimeYellow else ElectricCyan.copy(alpha = 0.6f),
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = stringResource(R.string.cd_real_moment_prompt),
              tint = if (state.nav.isRealMomentArmed) NeonLimeYellow else ElectricCyan,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = if (state.nav.isRealMomentArmed) "REAL MOMENT ARMED" else state.currentPrompt,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (state.nav.isRealMomentArmed) NeonLimeYellow else TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (!hasCameraPermission || cameraBindFailed) {
          Spacer(Modifier.width(8.dp))
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
              .testTag("enable_camera_chip"),
            color = NeonLimeYellow.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, NeonLimeYellow.copy(alpha = 0.6f)),
          ) {
            Text(
              text = if (hasCameraPermission) "Studio Cam" else "Enable Cam",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = NeonLimeYellow,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
          }
        }
      }
    }

    // Center live waveform overlay while recording Voice Moment
    AnimatedVisibility(
      visible = isRecordingVoice,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = ObsidianBg.copy(alpha = 0.82f),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.7f)),
        modifier = Modifier.padding(horizontal = 28.dp),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(CoralPulse),
            )
            Text(
              text = String.format("REC 0:%02d / 0:10", voiceSeconds),
              style = MonoTimerStyle.copy(fontSize = 15.sp),
              color = ElectricCyan,
            )
          }
          Row(
            modifier = Modifier.height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            waveBars.forEach { amp ->
              Box(
                modifier = Modifier
                  .width(4.dp)
                  .height((8 + amp * 38).dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(
                    Brush.verticalGradient(listOf(NeonLimeYellow, ElectricCyan))
                  ),
              )
            }
          }
          Text(
            text = "Auto-deletes after friends listen",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }
    }

    // Layer 4: Bottom Camera Controls (Mood Filter Strip + Mode Selector + Shutter)
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(bottom = 104.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Live Mood Filter Strip
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(MoodVibe.entries) { mood ->
          val selected = mood == activeMood
          val color = mood.accentColor()
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { onSelectMood(mood) }
              .testTag("mood_chip_${mood.name.lowercase()}"),
            color = if (selected) color.copy(alpha = 0.24f) else ObsidianBg.copy(alpha = 0.62f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) color else BorderHairline.copy(alpha = 0.7f),
            ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(text = mood.badge, fontSize = 12.sp)
              Text(
                text = mood.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) color else TextPrimary,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Quick Mode Selector: Snap · Capsule · Voice
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianBg.copy(alpha = 0.74f),
        border = BorderStroke(1.dp, BorderHairline.copy(alpha = 0.75f)),
      ) {
        Row(
          modifier = Modifier.padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CaptureMode.entries.forEach { mode ->
            val selected = mode == captureMode
            val accent = when (mode) {
              CaptureMode.SNAP -> NeonLimeYellow
              CaptureMode.TIME_CAPSULE -> moodTheme.accent
              CaptureMode.VOICE_MOMENT -> ElectricCyan
            }
            val modeIcon = when (mode) {
              CaptureMode.SNAP -> Icons.Filled.PhotoCamera
              CaptureMode.TIME_CAPSULE -> Icons.Filled.HourglassTop
              CaptureMode.VOICE_MOMENT -> Icons.Filled.GraphicEq
            }
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                  if (isRecordingVoice) {
                    isRecordingVoice = false
                    voiceRecorder.stop()
                  }
                  onSelectMode(mode)
                }
                .testTag("capture_mode_${mode.name.lowercase()}"),
              color = if (selected) accent else Color.Transparent,
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = modeIcon,
                  contentDescription = mode.label,
                  tint = if (selected) TextOnNeon else TextSecondary,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (selected) TextOnNeon else TextSecondary,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      // Main Shutter Button
      val pulse = rememberInfiniteTransition(label = "shutter_pulse")
      val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
          animation = tween(1200, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
        label = "ring_scale",
      )
      val shutterAccent = when (captureMode) {
        CaptureMode.SNAP -> NeonLimeYellow
        CaptureMode.TIME_CAPSULE -> moodTheme.accent
        CaptureMode.VOICE_MOMENT -> if (isRecordingVoice) CoralPulse else ElectricCyan
      }
      val buttonScale by animateFloatAsState(
        targetValue = if (isRecordingVoice) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "shutter_btn_scale",
      )

      Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center,
      ) {
        // Outer glowing halo ring
        Box(
          modifier = Modifier
            .size(84.dp)
            .scale(if (isRecordingVoice) ringScale else 1f)
            .clip(CircleShape)
            .border(
              width = 3.5.dp,
              brush = Brush.sweepGradient(
                listOf(shutterAccent, ElectricCyan, shutterAccent)
              ),
              shape = CircleShape,
            ),
        )
        // Tappable inner shutter
        Box(
          modifier = Modifier
            .size(66.dp)
            .scale(buttonScale)
            .clip(CircleShape)
            .background(if (captureMode == CaptureMode.VOICE_MOMENT && isRecordingVoice) CoralPulse else shutterAccent)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              when (captureMode) {
                CaptureMode.SNAP, CaptureMode.TIME_CAPSULE -> triggerPhotoCapture()
                CaptureMode.VOICE_MOMENT -> toggleVoiceCapture()
              }
            }
            .testTag("camera_shutter_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = when (captureMode) {
              CaptureMode.SNAP -> Icons.Filled.PhotoCamera
              CaptureMode.TIME_CAPSULE -> Icons.Filled.HourglassTop
              CaptureMode.VOICE_MOMENT -> if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic
            },
            contentDescription = stringResource(
              if (captureMode == CaptureMode.VOICE_MOMENT) R.string.cd_voice_record else R.string.cd_shutter_button
            ),
            tint = TextOnNeon,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }
  }
}
