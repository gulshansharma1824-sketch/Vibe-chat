package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.NeonLimeYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "VibeSnapAuth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

suspend fun signInWithGoogle(
  context: Context,
  isAutoSignIn: Boolean,
): Result<FirebaseUser> {
  val activity = context.findActivity()
    ?: return Result.failure(IllegalStateException("Unable to locate Activity for Google Sign-In."))
  val webClientId = context.getString(R.string.default_web_client_id)
  if (webClientId.isBlank()) {
    return Result.failure(IllegalStateException("Missing default_web_client_id configuration."))
  }

  val credentialManager = CredentialManager.create(activity)
  val request = if (isAutoSignIn) {
    GetCredentialRequest.Builder()
      .addCredentialOption(
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(webClientId)
          .setAutoSelectEnabled(true)
          .build(),
      )
      .build()
  } else {
    GetCredentialRequest.Builder()
      .addCredentialOption(
        GetSignInWithGoogleOption.Builder(webClientId).build(),
      )
      .build()
  }

  return try {
    val result = credentialManager.getCredential(request = request, context = activity)
    val credential = result.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
      val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
      val user = authResult.user
      if (user != null) {
        Result.success(user)
      } else {
        Result.failure(IllegalStateException("Sign-in completed without a Firebase user."))
      }
    } else {
      Result.failure(IllegalStateException("Unexpected credential type returned."))
    }
  } catch (e: GetCredentialCancellationException) {
    Log.w(AUTH_TAG, "Google Sign-In cancelled by user", e)
    Result.failure(e)
  } catch (e: NoCredentialException) {
    Log.w(AUTH_TAG, "No authorized Google credential available (auto=$isAutoSignIn)", e)
    Result.failure(e)
  } catch (e: CancellationException) {
    throw e
  } catch (e: GetCredentialException) {
    Log.e(AUTH_TAG, "Credential Manager error during Google Sign-In", e)
    Result.failure(e)
  } catch (e: Exception) {
    Log.e(AUTH_TAG, "Firebase Google Sign-In failed", e)
    Result.failure(e)
  }
}

suspend fun signOutFromGoogle(context: Context) {
  withContext(NonCancellable) {
    try {
      CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    } catch (e: Exception) {
      Log.w(AUTH_TAG, "clearCredentialState failed during sign-out", e)
    }
    Firebase.auth.signOut()
  }
}

@Composable
fun AuthScreen(
  onSignedIn: (FirebaseUser) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  // Attempt silent auto sign-in for previously authorized accounts once on launch
  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      val result = signInWithGoogle(context, isAutoSignIn = true)
      result.onSuccess { user -> onSignedIn(user) }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            ObsidianBg,
            NeonLimeYellow.copy(alpha = 0.06f),
            ElectricCyan.copy(alpha = 0.08f),
            ObsidianBg,
          ),
        ),
      )
      .windowInsetsPadding(WindowInsets.systemBars)
      .padding(horizontal = 24.dp, vertical = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Spacer(Modifier.height(12.dp))

      // Logo mark
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = GraphiteCard,
        border = BorderStroke(1.5.dp, NeonLimeYellow.copy(alpha = 0.65f)),
        shadowElevation = 12.dp,
      ) {
        Image(
          painter = painterResource(R.drawable.ic_vibesnap_logo),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(30.dp)),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displaySmall,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.auth_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      // Feature highlights card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, BorderHairline),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          AuthFeatureRow(
            icon = Icons.Filled.Security,
            tint = ElectricCyan,
            title = stringResource(R.string.auth_feature_privacy_title),
            subtitle = stringResource(R.string.auth_feature_privacy_sub),
          )
          AuthFeatureRow(
            icon = Icons.Filled.Schedule,
            tint = NeonLimeYellow,
            title = stringResource(R.string.auth_feature_capsule_title),
            subtitle = stringResource(R.string.auth_feature_capsule_sub),
          )
          AuthFeatureRow(
            icon = Icons.Filled.Lock,
            tint = WarmAmber,
            title = stringResource(R.string.auth_feature_sync_title),
            subtitle = stringResource(R.string.auth_feature_sync_sub),
          )
        }
      }

      errorMessage?.let { msg ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = WarmAmber.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.6f)),
        ) {
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }

      Button(
        onClick = {
          if (!isLoading) {
            isLoading = true
            errorMessage = null
            scope.launch {
              val result = signInWithGoogle(context, isAutoSignIn = false)
              isLoading = false
              result
                .onSuccess { user -> onSignedIn(user) }
                .onFailure { err ->
                  if (err !is GetCredentialCancellationException) {
                    errorMessage = err.localizedMessage
                      ?: context.getString(R.string.auth_error_generic)
                  }
                }
            }
          }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = NeonLimeYellow,
          contentColor = TextOnNeon,
          disabledContainerColor = NeonLimeYellow.copy(alpha = 0.5f),
          disabledContentColor = TextOnNeon,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.4.dp,
            color = TextOnNeon,
          )
        } else {
          Icon(
            imageVector = Icons.Filled.AccountCircle,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.auth_continue_google),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }

      Text(
        text = stringResource(R.string.auth_footer_note),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  tint: androidx.compose.ui.graphics.Color,
  title: String,
  subtitle: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = tint.copy(alpha = 0.14f),
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
  }
}
