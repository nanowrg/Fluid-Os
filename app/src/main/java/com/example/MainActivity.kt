package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.ui.screens.MainScaffold
import com.example.ui.theme.FluidOsTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

data class LaunchRequest(
    val id: Long = System.nanoTime(),
    val sharedText: String? = null,
    val sharedUris: List<Uri> = emptyList(),
    val openCaptureFocus: Boolean = false,
    val openVoiceCapture: Boolean = false,
    val openIdeaId: String? = null,
    val openProjectId: String? = null
) {
    val hasAction: Boolean
        get() = !sharedText.isNullOrBlank() ||
            sharedUris.isNotEmpty() ||
            openCaptureFocus ||
            openVoiceCapture ||
            !openIdeaId.isNullOrBlank()
}

class MainActivity : ComponentActivity() {
    private val launchRequestState = mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase softly for Auth/Firestore (Gemini uses direct REST API key).
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        launchRequestState.value = extractLaunchRequest(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applyImmersiveSystemBars()

        setContent {
            val pendingRequest by launchRequestState
            FluidOsAppRoot(
                launchRequest = pendingRequest,
                onLaunchRequestConsumed = { launchRequestState.value = null }
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveSystemBars()
        }
    }

    private fun applyImmersiveSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractLaunchRequest(intent)?.let { launchRequestState.value = it }
    }

    private fun extractLaunchRequest(intent: Intent?): LaunchRequest? {
        if (intent == null) return null

        val action = intent.action
        val sharedText = if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() }?.take(1200)
        } else {
            null
        }

        val sharedUris = when (action) {
            Intent.ACTION_SEND -> {
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
                    .filter(::isSafeIncomingUri)
                    .take(15)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    .orEmpty()
                    .filter(::isSafeIncomingUri)
                    .distinct()
                    .take(15)
            }
            else -> emptyList()
        }

        val openCapture = intent.getBooleanOrStringExtra(EXTRA_OPEN_CAPTURE)
        val openVoice = intent.getBooleanOrStringExtra(EXTRA_OPEN_VOICE)
        val openIdeaId = intent.getStringExtra(EXTRA_OPEN_IDEA_ID)?.trim()?.takeIf { it.isNotEmpty() }
        val openProjectId = intent.getStringExtra(EXTRA_OPEN_PROJECT_ID)?.trim()?.takeIf { it.isNotEmpty() }

        val req = LaunchRequest(
            sharedText = sharedText,
            sharedUris = sharedUris,
            openCaptureFocus = openCapture,
            openVoiceCapture = openVoice,
            openIdeaId = openIdeaId,
            openProjectId = openProjectId
        )
        return req.takeIf { it.hasAction }
    }

    private fun isSafeIncomingUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "content" || scheme == "file"
    }

    private fun Intent.getBooleanOrStringExtra(key: String): Boolean {
        if (getBooleanExtra(key, false)) return true
        return getStringExtra(key).equals("true", ignoreCase = true)
    }

    companion object {
        const val EXTRA_OPEN_CAPTURE = "extra_open_capture"
        const val EXTRA_OPEN_VOICE = "extra_open_voice"
        const val EXTRA_OPEN_IDEA_ID = "extra_open_idea_id"
        const val EXTRA_OPEN_PROJECT_ID = "extra_open_project_id"
    }
}

@Composable
fun FluidOsAppRoot(
    launchRequest: LaunchRequest? = null,
    onLaunchRequestConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val auth = remember(appContext) {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) Firebase.auth else null
    }
    val preferencesRepository = remember(appContext) { ThemePreferencesRepository(appContext) }
    val preferences by preferencesRepository.preferencesFlow
        .collectAsStateWithLifecycle(initialValue = UserVisualPreferences())

    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    DisposableEffect(auth) {
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    FluidOsTheme(
        themeStyle = preferences.themeStyle,
        appearanceMode = preferences.appearanceMode
    ) {
        val user = currentUser
        key(user?.uid ?: "local_guest") {
            MainScaffold(
                currentUserId = user?.uid,
                userEmail = user?.email,
                preferences = preferences,
                preferencesRepository = preferencesRepository,
                launchRequest = launchRequest,
                onLaunchRequestConsumed = onLaunchRequestConsumed,
                onAuthSuccess = { currentUser = auth?.currentUser }
            )
        }
    }
}
