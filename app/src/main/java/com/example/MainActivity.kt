package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.ui.screens.MainScaffold
import com.example.ui.theme.FluidOsTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val sharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase softly for Auth/Firestore (Gemini uses direct REST API key).
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        sharedTextState.value = extractSharedText(intent)

        enableEdgeToEdge()
        setContent {
            val pendingSharedText by sharedTextState
            FluidOsAppRoot(
                initialSharedText = pendingSharedText,
                onSharedTextConsumed = { sharedTextState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { sharedTextState.value = it }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type?.startsWith("text/") != true) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        return text.takeIf { it.isNotEmpty() }?.take(1200)
    }
}

@Composable
fun FluidOsAppRoot(
    initialSharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {}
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
                initialSharedText = initialSharedText,
                onSharedTextConsumed = onSharedTextConsumed,
                onAuthSuccess = { currentUser = auth?.currentUser }
            )
        }
    }
}
