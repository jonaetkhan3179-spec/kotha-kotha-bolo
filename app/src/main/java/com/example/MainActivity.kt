package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.data.AdminRepository
import com.example.data.AiRepository
import com.example.data.KothaRepository
import com.example.ui.screens.MainAppContent
import com.example.ui.screens.OpeningScreen
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.KothaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        val openedAdminLink = isAdminDeepLink(intent)

        setContent {
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val scope = rememberCoroutineScope()
            val credentialManager = remember(this) { CredentialManager.create(this) }
            var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

            LaunchedEffect(currentUser) {
                if (currentUser == null) {
                    attemptAutoSignIn(
                        context = this@MainActivity,
                        credentialManager = credentialManager,
                        onAuthSuccess = { checkingAutoSignIn = false },
                        onUnauthenticated = { checkingAutoSignIn = false },
                        scope = scope
                    )
                } else {
                    checkingAutoSignIn = false
                }
            }

            if (currentUser == null) {
                KothaTheme(darkTheme = false) {
                    if (checkingAutoSignIn) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = KothaPink)
                        }
                    } else {
                        OpeningScreen(onAuthSuccess = {})
                    }
                }
            } else {
                val signedInUser = currentUser!!
                key(signedInUser.uid) {
                    val db = remember {
                        FirebaseFirestore.getInstance(
                            applicationContext.getString(R.string.firestore_database_id)
                        )
                    }
                    val kothaVm: KothaViewModel = viewModel(
                        key = signedInUser.uid,
                        factory = viewModelFactory {
                            initializer {
                                KothaViewModel(
                                    repo = KothaRepository(db),
                                    aiRepo = AiRepository(),
                                    currentUserId = signedInUser.uid
                                )
                            }
                        }
                    )
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_${signedInUser.uid}",
                        factory = viewModelFactory {
                            initializer {
                                AdminViewModel(
                                    adminRepo = AdminRepository(db),
                                    currentUserId = signedInUser.uid
                                )
                            }
                        }
                    )
                    MainAppContent(
                        firebaseUser = signedInUser,
                        viewModel = kothaVm,
                        adminViewModel = adminVm,
                        initialAdminRoute = openedAdminLink
                    )
                }
            }
        }
    }

    private fun isAdminDeepLink(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return data.host.equals("admin", ignoreCase = true) ||
            data.path.orEmpty().startsWith("/admin", ignoreCase = true)
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
