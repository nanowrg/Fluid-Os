package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.security.BiometricAuthHelper
import com.example.ui.components.BiometricLockOverlay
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
    val openProjectId: String? = null,
    val openFasting: Boolean = false,
    val confirmEndFast: Boolean = false,
    val openMiniApp: String? = null,
    val openMiniTab: String? = null
) {
    val hasAction: Boolean
        get() = !sharedText.isNullOrBlank() ||
            sharedUris.isNotEmpty() ||
            openCaptureFocus ||
            openVoiceCapture ||
            !openIdeaId.isNullOrBlank() ||
            openFasting ||
            confirmEndFast ||
            !openMiniApp.isNullOrBlank()
}

class MainActivity : FragmentActivity() {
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
        val openFasting = intent.getBooleanOrStringExtra(EXTRA_OPEN_FASTING)
        val confirmEndFast = intent.getBooleanOrStringExtra(EXTRA_CONFIRM_END_FAST)
        val openMiniApp = intent.getStringExtra(EXTRA_OPEN_MINI_APP)?.trim()?.takeIf { it.isNotEmpty() }
        val openMiniTab = intent.getStringExtra(EXTRA_OPEN_MINI_TAB)?.trim()?.takeIf { it.isNotEmpty() }

        val req = LaunchRequest(
            sharedText = sharedText,
            sharedUris = sharedUris,
            openCaptureFocus = openCapture,
            openVoiceCapture = openVoice,
            openIdeaId = openIdeaId,
            openProjectId = openProjectId,
            openFasting = openFasting,
            confirmEndFast = confirmEndFast,
            openMiniApp = openMiniApp,
            openMiniTab = openMiniTab
        )
        return req.takeIf { it.hasAction }
    }

    private fun isSafeIncomingUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme == "content") return true
        if (scheme == "file") {
            val rawPath = uri.path ?: return false
            return runCatching {
                val targetPath = java.io.File(rawPath).canonicalPath
                val dataRoot = java.io.File(applicationInfo.dataDir).canonicalPath
                !targetPath.startsWith(dataRoot + java.io.File.separator) && targetPath != dataRoot
            }.getOrDefault(false)
        }
        return false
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
        const val EXTRA_OPEN_FASTING = "extra_open_fasting"
        const val EXTRA_CONFIRM_END_FAST = "extra_confirm_end_fast"
        const val EXTRA_OPEN_MINI_APP = "extra_open_mini_app"
        const val EXTRA_OPEN_MINI_TAB = "extra_open_mini_tab"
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
    val preferencesOrNull by preferencesRepository.preferencesFlow
        .collectAsStateWithLifecycle(initialValue = null)
    val preferences = preferencesOrNull ?: UserVisualPreferences()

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

    var isUnlocked by remember { mutableStateOf(false) }
    var previousLockSetting by remember { mutableStateOf<Boolean?>(null) }
    var isPromptShowing by remember { mutableStateOf(false) }
    var bioErrorMessage by remember { mutableStateOf<String?>(null) }
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current

    fun requestUnlock() {
        val host = activity ?: run {
            isUnlocked = true
            return
        }
        if (isPromptShowing) return
        if (!BiometricAuthHelper.canAuthenticate(host)) {
            bioErrorMessage = BiometricAuthHelper.availabilityMessage(host)
            return
        }
        bioErrorMessage = null
        isPromptShowing = true
        BiometricAuthHelper.authenticate(
            activity = host,
            title = "Desbloquear Fluid OS",
            subtitle = "Usa tu huella, rostro o PIN para continuar",
            onSuccess = {
                isPromptShowing = false
                bioErrorMessage = null
                isUnlocked = true
            },
            onError = { msg ->
                isPromptShowing = false
                bioErrorMessage = msg
            }
        )
    }

    DisposableEffect(lifecycleOwner, preferences.biometricLockEnabled) {
        val window = activity?.window
        if (preferences.biometricLockEnabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && preferences.biometricLockEnabled && !isPromptShowing) {
                isUnlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(preferencesOrNull?.biometricLockEnabled, isUnlocked) {
        val loaded = preferencesOrNull ?: return@LaunchedEffect
        val enabled = loaded.biometricLockEnabled
        val prev = previousLockSetting
        previousLockSetting = enabled
        if (prev == false && enabled) {
            isUnlocked = true
            return@LaunchedEffect
        }
        if (enabled && !isUnlocked) {
            requestUnlock()
        }
    }

    FluidOsTheme(
        appearanceMode = preferences.appearanceMode
    ) {
        val loaded = preferencesOrNull
        val shouldShowLock = loaded != null && loaded.biometricLockEnabled && !isUnlocked
        Box(modifier = Modifier.fillMaxSize()) {
            if (loaded != null && (!loaded.biometricLockEnabled || isUnlocked)) {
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
            if (shouldShowLock) {
                BiometricLockOverlay(
                    errorMessage = bioErrorMessage,
                    onUnlockClick = { requestUnlock() }
                )
            }
        }
    }
}
