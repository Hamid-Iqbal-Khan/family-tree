package com.hikmat.familytree

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.photos.PhotoStore
import com.hikmat.familytree.data.repository.FamilyTreeRepository
import com.hikmat.familytree.ui.AppLockScreen
import com.hikmat.familytree.ui.FamilyTreeScreen
import com.hikmat.familytree.ui.theme.MyApplicationTheme
import com.hikmat.familytree.ui.viewmodel.FamilyTreeViewModel
import com.hikmat.familytree.ui.viewmodel.StoreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class MainActivity : FragmentActivity() {

  private val viewModel: FamilyTreeViewModel by viewModels {
    val database = FamilyTreeDatabase.getInstance(applicationContext)
    FamilyTreeViewModel.factory(FamilyTreeRepository(database), PhotoStore(applicationContext))
  }
  private val storeViewModel: StoreViewModel by viewModels()

  private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
  private var appLockEnabled by mutableStateOf(false)
  private var locked by mutableStateOf(false)
  private var backgroundedAt = 0L

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    biometricPrompt = BiometricPrompt(
      this,
      ContextCompat.getMainExecutor(this),
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          locked = false
        }
      }
    )
    appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false)
    locked = appLockEnabled && (savedInstanceState?.getBoolean(STATE_UNLOCKED) != true)

    if (savedInstanceState == null) handleIncomingIntent(intent)

    setContent {
      MyApplicationTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          if (locked) {
            AppLockScreen(onUnlock = ::promptUnlock)
          } else {
            FamilyTreeScreen(
              viewModel = viewModel,
              storeViewModel = storeViewModel,
              appLockEnabled = appLockEnabled,
              onToggleAppLock = ::toggleAppLock
            )
          }
        }
      }
    }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putBoolean(STATE_UNLOCKED, !locked)
  }

  override fun onStart() {
    super.onStart()
    // Re-lock after the app has been in the background for a while. A short trip to the photo
    // picker or share sheet doesn't count.
    if (appLockEnabled && backgroundedAt != 0L &&
      SystemClock.elapsedRealtime() - backgroundedAt > RELOCK_AFTER_MS
    ) {
      locked = true
    }
    if (locked) promptUnlock()
  }

  override fun onStop() {
    super.onStop()
    backgroundedAt = SystemClock.elapsedRealtime()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  private val authenticators = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

  // Created during onCreate, as BiometricPrompt requires, so it survives configuration changes.
  private lateinit var biometricPrompt: BiometricPrompt

  private fun promptUnlock() {
    if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
      // Screen lock was removed after the app lock was enabled: don't lock the user out of their data.
      locked = false
      return
    }
    biometricPrompt.authenticate(
      BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock Family Tree")
        .setSubtitle("Your family's private details are protected")
        .setAllowedAuthenticators(authenticators)
        .build()
    )
  }

  /** Returns an error message, or null on success. */
  private fun toggleAppLock(enable: Boolean): String? {
    if (enable &&
      BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS
    ) {
      return "Set up a screen lock (PIN, pattern or fingerprint) on your phone first."
    }
    appLockEnabled = enable
    prefs.edit().putBoolean(KEY_APP_LOCK, enable).apply()
    return null
  }

  /** Handles a .json file opened from WhatsApp, Files, Gmail, etc. */
  private fun handleIncomingIntent(intent: Intent?) {
    intent ?: return
    val uri: Uri = when (intent.action) {
      Intent.ACTION_VIEW -> intent.data
      Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
      else -> null
    } ?: return
    lifecycleScope.launch {
      val text = withContext(Dispatchers.IO) {
        runCatching {
          contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
              val n = input.read(buf)
              if (n < 0) break
              total += n
              if (total > MAX_INCOMING_BYTES) return@runCatching null
              out.write(buf, 0, n)
            }
            out.toString(Charsets.UTF_8.name())
          }
        }.getOrNull()
      }
      if (text != null) viewModel.onIncomingFile(text)
      else viewModel.showMessage("Couldn't open that file. Is it a Family Tree .json export under 5 MB?")
    }
  }

  companion object {
    private const val KEY_APP_LOCK = "app_lock_enabled"
    private const val STATE_UNLOCKED = "unlocked"
    private const val RELOCK_AFTER_MS = 60_000L
    private const val MAX_INCOMING_BYTES = 5 * 1024 * 1024
  }
}
