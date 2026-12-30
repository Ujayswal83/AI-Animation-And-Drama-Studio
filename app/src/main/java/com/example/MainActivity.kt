package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.CrashReportStore
import com.example.core.configureAppCheck
import com.example.ui.AnimeStudioApp
import com.example.ui.renderer.SceneRenderer2D
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.AnimeStudioTheme
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Install crash capture handler before anything else so crashes are never lost
        CrashReportStore.installHandler(this)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-edge dark studio UI (explicit dark bars so icons stay white even in phone Light Mode)
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        }
        runCatching { SceneRenderer2D.ensureFontLoaded(this) }

        setContent {
            AnimeStudioTheme {
                val auth = remember { runCatching { Firebase.auth }.getOrNull() }
                var currentUser by remember { mutableStateOf(runCatching { auth?.currentUser }.getOrNull()) }
                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = runCatching { firebaseAuth.currentUser }.getOrNull()
                    }
                    runCatching { auth?.addAuthStateListener(listener) }
                    onDispose { runCatching { auth?.removeAuthStateListener(listener) } }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthSuccess = { currentUser = runCatching { auth?.currentUser }.getOrNull() }
                    )
                } else {
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val credentialManager = remember(context) {
                        runCatching { CredentialManager.create(context) }.getOrNull()
                    }
                    key(user.uid) {
                        val studioViewModel: StudioViewModel = viewModel(key = user.uid)
                        AnimeStudioApp(
                            viewModel = studioViewModel,
                            userDisplayName = user.displayName ?: user.email.orEmpty(),
                            userEmail = user.email.orEmpty(),
                            onSignOut = {
                                if (credentialManager != null) {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null }
                                    )
                                } else {
                                    runCatching { auth?.signOut() }
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}
