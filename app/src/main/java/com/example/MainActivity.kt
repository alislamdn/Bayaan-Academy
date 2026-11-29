package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutFromFirebase
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.DemoAcademyRepository
import com.example.data.repository.DemoAcademyStore
import com.example.data.repository.FirebaseAcademyRepository
import com.example.ui.screens.AcademyWorkspaceScreen
import com.example.ui.screens.LandingAuthScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.theme.BayaanAcademyTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.AcademyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    private var incomingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePreferences.load(this)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        incomingDeepLink = intent?.dataString
        setContent {
            val themeSettings by ThemePreferences.settings.collectAsStateWithLifecycle()
            BayaanAcademyTheme(
                palette = themeSettings.palette,
                displayMode = themeSettings.mode
            ) {
                BayaanAcademyApp(
                    pendingDeepLink = incomingDeepLink,
                    onSetPendingDeepLink = { incomingDeepLink = it },
                    onClearPendingDeepLink = { incomingDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val data = intent.dataString
        if (!data.isNullOrBlank()) {
            incomingDeepLink = data
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun BayaanAcademyApp(
    pendingDeepLink: String? = null,
    onSetPendingDeepLink: (String) -> Unit = {},
    onClearPendingDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var demoRole by remember { mutableStateOf<UserRole?>(null) }

    // Attempt silent Google Auto-Sign-In on cold start when not in demo mode
    LaunchedEffect(Unit) {
        if (demoRole == null && auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val activeDemoRole = demoRole
    val signedInUser = currentUser

    when {
        activeDemoRole != null -> {
            val demoUid = when (activeDemoRole) {
                UserRole.ADMIN -> DemoAcademyStore.ADMIN_UID
                UserRole.TEACHER -> DemoAcademyStore.TEACHER_UID
                UserRole.STUDENT, UserRole.CLASS_ASSISTANT -> DemoAcademyStore.STUDENT_UID
                UserRole.PARENT -> DemoAcademyStore.PARENT_UID
            }
            key(demoUid) {
                val demoVm: AcademyViewModel = viewModel(
                    key = demoUid,
                    factory = viewModelFactory {
                        initializer {
                            val demoRepo = DemoAcademyRepository()
                            val profile = DemoAcademyStore.profiles.value[demoUid]
                            AcademyViewModel(
                                repository = demoRepo,
                                currentUserId = demoUid,
                                authEmail = profile?.email.orEmpty(),
                                authDisplayName = profile?.name.orEmpty(),
                                isDemoMode = true
                            )
                        }
                    }
                )
                val profileState by demoVm.profileState.collectAsStateWithLifecycle()
                val profile = (profileState as? UiState.Success)?.data
                LaunchedEffect(pendingDeepLink, profile?.uid) {
                    val link = pendingDeepLink
                    if (!link.isNullOrBlank() && profile != null) {
                        demoVm.joinFromBaCodeOrInvite(link)
                        onClearPendingDeepLink()
                    }
                }
                if (profile != null) {
                    AcademyWorkspaceScreen(
                        viewModel = demoVm,
                        profile = profile,
                        onSwitchDemoRole = { nextRole -> demoRole = nextRole },
                        onSignOut = { demoRole = null },
                        isAuthenticatedSession = false
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }

        signedInUser == null -> {
            LandingAuthScreen(
                pendingBaJoinLink = pendingDeepLink,
                onJoinBaCodeWithDemoStudent = { linkOrCourse ->
                    onSetPendingDeepLink(linkOrCourse)
                    demoRole = UserRole.STUDENT
                },
                onGoogleAuthSuccess = {},
                onDemoLogin = { role, customName, customEmail, institution, dailyProgress, linkedStudent ->
                    val targetUid = when (role) {
                        UserRole.ADMIN -> DemoAcademyStore.ADMIN_UID
                        UserRole.TEACHER -> DemoAcademyStore.TEACHER_UID
                        UserRole.STUDENT, UserRole.CLASS_ASSISTANT -> DemoAcademyStore.STUDENT_UID
                        UserRole.PARENT -> DemoAcademyStore.PARENT_UID
                    }
                    if (customName != null || customEmail != null || institution != null || linkedStudent != null) {
                        val existing = DemoAcademyStore.profiles.value[targetUid] ?: UserProfile(uid = targetUid)
                        val updated = existing.copy(
                            name = customName ?: existing.name,
                            email = customEmail?.lowercase() ?: existing.email,
                            institutionName = institution ?: existing.institutionName,
                            dailyProgressEnabled = dailyProgress,
                            linkedStudentEmail = linkedStudent ?: existing.linkedStudentEmail
                        )
                        DemoAcademyStore.profiles.value = DemoAcademyStore.profiles.value + (targetUid to updated)
                        if (role == UserRole.PARENT && !linkedStudent.isNullOrBlank()) {
                            val firstClass = DemoAcademyStore.classrooms.value.first()
                            DemoAcademyStore.parentRequests.value = listOf(
                                com.example.data.model.ParentLinkRequest(
                                    id = "req_custom_${System.currentTimeMillis()}",
                                    parentUid = targetUid,
                                    parentName = updated.name,
                                    parentEmail = updated.email,
                                    studentIdentifier = linkedStudent,
                                    classId = firstClass.id,
                                    classTitle = firstClass.title,
                                    classOwnerId = firstClass.ownerId,
                                    staffUids = firstClass.staffUids,
                                    status = com.example.data.model.LinkRequestStatus.PENDING.name
                                )
                            ) + DemoAcademyStore.parentRequests.value
                        }
                    }
                    demoRole = role
                }
            )
        }

        else -> {
            val uid = signedInUser.uid
            key(uid) {
                val firebaseVm: AcademyViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AcademyViewModel(
                                repository = FirebaseAcademyRepository(db, Firebase.auth),
                                currentUserId = uid,
                                authEmail = signedInUser.email.orEmpty(),
                                authDisplayName = signedInUser.displayName.orEmpty(),
                                isDemoMode = false
                            )
                        }
                    }
                )
                val profileState by firebaseVm.profileState.collectAsStateWithLifecycle()
                val isSaving by firebaseVm.isMutating.collectAsStateWithLifecycle()

                when (val pState = profileState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        RoleOnboardingScreen(
                            defaultName = signedInUser.displayName.orEmpty(),
                            verifiedEmail = signedInUser.email.orEmpty(),
                            isSaving = isSaving,
                            onSubmit = firebaseVm::completeOnboarding,
                            onSignOut = {
                                signOutFromFirebase(credentialManager, scope)
                            }
                        )
                    }
                    is UiState.Success -> {
                        val profile = pState.data
                        if (profile == null) {
                            RoleOnboardingScreen(
                                defaultName = signedInUser.displayName.orEmpty(),
                                verifiedEmail = signedInUser.email.orEmpty(),
                                isSaving = isSaving,
                                onSubmit = firebaseVm::completeOnboarding,
                                onSignOut = {
                                    signOutFromFirebase(credentialManager, scope)
                                }
                            )
                        } else {
                            LaunchedEffect(pendingDeepLink, profile.uid) {
                                val link = pendingDeepLink
                                if (!link.isNullOrBlank()) {
                                    firebaseVm.joinFromBaCodeOrInvite(link)
                                    onClearPendingDeepLink()
                                }
                            }
                            AcademyWorkspaceScreen(
                                viewModel = firebaseVm,
                                profile = profile,
                                onSwitchDemoRole = null,
                                onSignOut = {
                                    signOutFromFirebase(credentialManager, scope)
                                },
                                isAuthenticatedSession = signedInUser != null
                            )
                        }
                    }
                }
            }
        }
    }
}
