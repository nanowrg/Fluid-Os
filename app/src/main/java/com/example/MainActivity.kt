package com.example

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
import com.example.data.firebase.configureAppCheck
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.UserVisualPreferences
import com.example.ui.screens.MainScaffold
import com.example.ui.theme.FluidOsTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FluidOsAppRoot()
        }
    }
}

@Composable
fun FluidOsAppRoot() {
    val context = LocalContext.current
    val auth = remember(context) {
        if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
    }
    val preferencesRepository = remember(context) { ThemePreferencesRepository(context) }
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
                onAuthSuccess = { currentUser = auth?.currentUser }
            )
        }
    }
}
