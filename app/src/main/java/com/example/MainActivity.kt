package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.AppLang
import com.example.core.AppReleaseInfo
import com.example.core.LanguagePreferences
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.AiRepository
import com.example.data.KothaRepository
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.MainAppContent
import com.example.ui.screens.OpeningScreen
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaTheme
import com.example.viewmodel.KothaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            val db = remember {
                FirebaseFirestore.getInstance(
                    applicationContext.getString(R.string.firestore_database_id)
                )
            }
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val currentLang by remember { LanguagePreferences.observeLanguage(this) }
                .collectAsStateWithLifecycle(initialValue = AppLang.EN)

            val publicAppStatus by remember(db) {
                KothaRepository(db).observePublicAppStatus()
            }.collectAsStateWithLifecycle(initialValue = KothaRepository.PublicAppStatus())
            val maintenanceMode = publicAppStatus.maintenanceMode
            val maintenanceMessage = publicAppStatus.maintenanceMessage

            val scope = rememberCoroutineScope()
            val repo = remember(db) { KothaRepository(db) }
            val credentialManager = remember(this) { CredentialManager.create(this) }
            var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }
            var availableRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
            var dismissedTag by remember { mutableStateOf<String?>(null) }
            var checkingUpdates by remember { mutableStateOf(false) }
            val activeStrings = remember(currentLang) { stringsFor(currentLang) }

            suspend fun runServerUpdateCheck(includeGlobal: Boolean): AppReleaseInfo? {
                val fsInfo = runCatching {
                    repo.fetchLatestAppUpdateInfo(includeGlobalFallback = includeGlobal)
                }.getOrNull()
                val found = runCatching {
                    ApkShareAndUpdateHelper.checkForAppUpdate(firestoreInfo = fsInfo)
                }.getOrNull()
                if (found != null) {
                    val userEmail = Firebase.auth.currentUser?.email
                    if (userEmail != null &&
                        userEmail.equals(com.example.model.KothaConstants.ADMIN_EMAIL, ignoreCase = true) &&
                        found.versionCode > (fsInfo?.latestVersionCode ?: 0)
                    ) {
                        repo.syncLatestReleaseToFirestore(
                            versionCode = found.versionCode,
                            versionName = found.tagName,
                            apkUrl = found.downloadUrl
                        )
                    }
                    if (found.forceUpdate || found.tagName != dismissedTag) {
                        availableRelease = found
                    }
                } else if (fsInfo != null && fsInfo.latestVersionCode >= BuildConfig.VERSION_CODE) {
                    availableRelease = null
                }
                return found
            }

            LaunchedEffect(Unit) {
                runServerUpdateCheck(includeGlobal = Firebase.auth.currentUser != null)
            }

            LaunchedEffect(currentUser?.uid) {
                if (currentUser != null) {
                    runServerUpdateCheck(includeGlobal = true)
                }
            }

            val rootLifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(rootLifecycleOwner, currentUser?.uid) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        scope.launch {
                            runServerUpdateCheck(includeGlobal = Firebase.auth.currentUser != null)
                        }
                    }
                }
                rootLifecycleOwner.lifecycle.addObserver(obs)
                onDispose { rootLifecycleOwner.lifecycle.removeObserver(obs) }
            }

            LaunchedEffect(publicAppStatus.updateInfo) {
                val fsInfo = publicAppStatus.updateInfo ?: return@LaunchedEffect
                val release = runCatching {
                    ApkShareAndUpdateHelper.checkForAppUpdate(
                        firestoreInfo = fsInfo,
                        checkGitHubFallback = false
                    )
                }.getOrNull()
                if (release != null) {
                    if (release.forceUpdate || release.tagName != dismissedTag) {
                        availableRelease = release
                    }
                } else if (fsInfo.latestVersionCode > 0 && fsInfo.latestVersionCode <= BuildConfig.VERSION_CODE) {
                    val cur = availableRelease
                    if (cur != null && cur.versionCode <= BuildConfig.VERSION_CODE) {
                        availableRelease = null
                    }
                }
            }

            LaunchedEffect(currentUser, maintenanceMode) {
                if (currentUser == null) {
                    if (maintenanceMode) {
                        checkingAutoSignIn = false
                    } else {
                        attemptAutoSignIn(
                            context = this@MainActivity,
                            credentialManager = credentialManager,
                            onAuthSuccess = { checkingAutoSignIn = false },
                            onUnauthenticated = { checkingAutoSignIn = false },
                            scope = scope
                        )
                    }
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
                        OpeningScreen(
                            strings = activeStrings,
                            currentLang = currentLang,
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMessage,
                            onSelectLanguage = { lang ->
                                scope.launch { LanguagePreferences.setLanguage(this@MainActivity, lang) }
                            },
                            onAuthSuccess = {}
                        )
                    }
                    availableRelease?.let { release ->
                        UpdateAvailableDialog(
                            release = release,
                            strings = activeStrings,
                            onDismiss = {
                                if (!release.forceUpdate) {
                                    dismissedTag = release.tagName
                                    availableRelease = null
                                }
                            }
                        )
                    }
                }
            } else {
                val signedInUser = currentUser!!
                key(signedInUser.uid) {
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
                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, signedInUser.uid) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> kothaVm.setOnlinePresence(true)
                                Lifecycle.Event.ON_STOP -> kothaVm.setOnlinePresence(false)
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }
                    MainAppContent(
                        firebaseUser = signedInUser,
                        viewModel = kothaVm,
                        currentLang = currentLang,
                        onLanguageChange = { lang ->
                            scope.launch { LanguagePreferences.setLanguage(this@MainActivity, lang) }
                        },
                        checkingUpdates = checkingUpdates,
                        onCheckUpdates = { onNoUpdate ->
                            if (!checkingUpdates) {
                                checkingUpdates = true
                                scope.launch {
                                    dismissedTag = null
                                    val found = runServerUpdateCheck(includeGlobal = true)
                                    checkingUpdates = false
                                    if (found != null) {
                                        availableRelease = found
                                    } else {
                                        onNoUpdate(activeStrings.alreadyLatestVersionMsg)
                                    }
                                }
                            }
                        },
                        onRemoteUpdateFound = { fsInfo ->
                            scope.launch {
                                val release = runCatching {
                                    ApkShareAndUpdateHelper.checkForAppUpdate(
                                        firestoreInfo = fsInfo,
                                        checkGitHubFallback = false
                                    )
                                }.getOrNull()
                                if (release != null) {
                                    if (release.forceUpdate || release.tagName != dismissedTag) {
                                        availableRelease = release
                                    }
                                }
                            }
                        }
                    )
                }
                availableRelease?.let { release ->
                    KothaTheme(darkTheme = false) {
                        UpdateAvailableDialog(
                            release = release,
                            strings = activeStrings,
                            onDismiss = {
                                if (!release.forceUpdate) {
                                    dismissedTag = release.tagName
                                    availableRelease = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
