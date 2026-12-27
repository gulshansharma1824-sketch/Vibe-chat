package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.MoodVibe

@Immutable
data class MoodThemeTokens(
  val mood: MoodVibe = MoodVibe.HYPE,
  val accent: Color = NeonLimeYellow,
  val secondaryAccent: Color = ElectricCyan,
  val glowOverlay: Color = NeonLimeYellow.copy(alpha = 0.14f),
)

val LocalMoodTheme = staticCompositionLocalOf { MoodThemeTokens() }

private val VibeSnapShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

fun MoodVibe.accentColor(): Color = when (this) {
  MoodVibe.CHILL -> ElectricCyan
  MoodVibe.HYPE -> NeonLimeYellow
  MoodVibe.LATE_NIGHT -> ElectricIndigo
  MoodVibe.STUDY -> WarmAmber
  MoodVibe.DESI_SWAG -> SaffronCoral
}

fun MoodVibe.secondaryColor(): Color = when (this) {
  MoodVibe.CHILL -> MintGlow
  MoodVibe.HYPE -> ElectricCyan
  MoodVibe.LATE_NIGHT -> ElectricCyan
  MoodVibe.STUDY -> NeonLimeYellow
  MoodVibe.DESI_SWAG -> CoralPulse
}

@Composable
fun VibeSnapTheme(
  activeMood: MoodVibe = MoodVibe.HYPE,
  content: @Composable () -> Unit,
) {
  val animatedMoodAccent by animateColorAsState(
    targetValue = activeMood.accentColor(),
    animationSpec = tween(durationMillis = 280),
    label = "mood_accent",
  )
  val animatedMoodSecondary by animateColorAsState(
    targetValue = activeMood.secondaryColor(),
    animationSpec = tween(durationMillis = 280),
    label = "mood_secondary",
  )

  val colorScheme = darkColorScheme(
    primary = NeonLimeYellow,
    onPrimary = TextOnNeon,
    primaryContainer = FrostedSlate,
    onPrimaryContainer = NeonLimeYellow,
    secondary = ElectricCyan,
    onSecondary = TextOnNeon,
    secondaryContainer = Color(0xFF0C2A33),
    onSecondaryContainer = ElectricCyan,
    tertiary = animatedMoodAccent,
    onTertiary = TextOnNeon,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianElevated,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    outlineVariant = BorderSubtle,
    error = CoralPulse,
    onError = TextOnNeon,
  )

  val moodTokens = MoodThemeTokens(
    mood = activeMood,
    accent = animatedMoodAccent,
    secondaryAccent = animatedMoodSecondary,
    glowOverlay = animatedMoodAccent.copy(alpha = 0.16f),
  )

  CompositionLocalProvider(LocalMoodTheme provides moodTokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VibeSnapTypography,
      shapes = VibeSnapShapes,
      content = content,
    )
  }
}
