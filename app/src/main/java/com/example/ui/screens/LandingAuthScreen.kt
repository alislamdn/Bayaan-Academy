package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.compose.runtime.mutableStateMapOf
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.CourseDivision
import com.example.data.model.UserRole
import com.example.ui.components.BayaanHeroBanner
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandingAuthScreen(
    pendingBaJoinLink: String? = null,
    onJoinBaCodeWithDemoStudent: (String) -> Unit = {},
    onGoogleAuthSuccess: () -> Unit,
    onDemoLogin: (role: UserRole, customName: String?, customEmail: String?, institution: String?, dailyProgress: Boolean, linkedStudent: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoadingGoogle by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showRoleSignupWizard by remember { mutableStateOf(false) }
    var baJoinInput by remember(pendingBaJoinLink) { mutableStateOf(pendingBaJoinLink.orEmpty()) }

    // Interactive Sign-Up Preview Form (supports Admin, Teacher, Student, Parent customization)
    var signupRole by remember { mutableStateOf(UserRole.ADMIN) }
    var signupName by remember { mutableStateOf("") }
    var signupEmail by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var institutionName by remember { mutableStateOf("Bayaan Masjid & Academy") }
    var dailyProgressToggle by remember { mutableStateOf(true) }
    var studentIdentifier by remember { mutableStateOf("amina@bayaan.edu") }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 680.dp)) {
                BayaanHeroBanner(
                    title = "Live BA class",
                    subtitle = "Bayaan Academy's ES / MS / HS / Tahfeez live classrooms, BA CW/HW coursework, Bayaan Bucks, and proctored assessments."
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 1-Click Demo Login Card (for instant testing of all 4 roles)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "1-Click Demo Login",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Test any role instantly with pre-populated ES/MS/HS classrooms, BA CW/HW lessons, and Bayaan Bucks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DemoRoleButton(
                                label = "Demo: Admin",
                                icon = Icons.Rounded.AdminPanelSettings,
                                onClick = { onDemoLogin(UserRole.ADMIN, null, null, null, true, null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_login_admin")
                            )
                            DemoRoleButton(
                                label = "Demo: Teacher",
                                icon = Icons.Rounded.School,
                                onClick = { onDemoLogin(UserRole.TEACHER, null, null, null, true, null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_login_teacher")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DemoRoleButton(
                                label = "Demo: Student",
                                icon = Icons.Rounded.VerifiedUser,
                                onClick = { onDemoLogin(UserRole.STUDENT, null, null, null, true, null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_login_student")
                            )
                            DemoRoleButton(
                                label = "Demo: Parent",
                                icon = Icons.Rounded.FamilyRestroom,
                                onClick = { onDemoLogin(UserRole.PARENT, null, null, null, true, null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_login_parent")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Join with BA CW/HW Code or Invite Link Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (!pendingBaJoinLink.isNullOrBlank()) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Join with BA CW/HW Code",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (!pendingBaJoinLink.isNullOrBlank()) {
                                "Invite link detected! Sign in with Google below to auto-enroll with your real account, or preview in Demo mode."
                            } else {
                                "Enter a BA CW/HW Course Code (e.g., BA-MS-101), Class ID, or livebaclass://join invite link."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!pendingBaJoinLink.isNullOrBlank()) EmeraldDeep else Slate600
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = baJoinInput,
                            onValueChange = { baJoinInput = it },
                            label = { Text("BA CW/HW Course Code / Join Link") },
                            placeholder = { Text("BA-MS-101 or livebaclass://join?...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ba_landing_join_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val target = baJoinInput.ifBlank { "BA-MS-101" }
                                onJoinBaCodeWithDemoStudent(target)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ba_landing_demo_join_button")
                        ) {
                            Text("Preview Course in Demo Mode", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Real Cloud Backend Sign-In via Google + Firebase Firestore
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Sign In — Real Account (No Demo Clutter)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Sign in with Google for your clean Live BA class workspace: only your created or email-enrolled courses appear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                authError = null
                                isLoadingGoogle = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoadingGoogle = false
                                        onGoogleAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoadingGoogle = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoadingGoogle = false }
                                )
                            },
                            enabled = !isLoadingGoogle,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoadingGoogle) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.Login, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in with Google", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))

                        TextButton(
                            onClick = { showRoleSignupWizard = !showRoleSignupWizard },
                            modifier = Modifier.testTag("toggle_signup_wizard_button")
                        ) {
                            Text(
                                if (showRoleSignupWizard) "Hide Custom Sign-Up Form"
                                else "Open Role Sign-Up Form (Admin / Parent / Student / Teacher)"
                            )
                        }

                        if (showRoleSignupWizard) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select Role",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserRole.primaryRoles.forEach { role ->
                                    FilterChip(
                                        selected = signupRole == role,
                                        onClick = { signupRole = role },
                                        label = { Text(role.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldDeep
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = signupName,
                                onValueChange = { signupName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = signupEmail,
                                onValueChange = { signupEmail = it },
                                label = { Text("Email Address") },
                                placeholder = { Text("e.g., amina@bayaan.edu") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (signupRole == UserRole.ADMIN) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = signupPassword,
                                    onValueChange = { signupPassword = it },
                                    label = { Text("Sandbox Passcode (Optional for Demo)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = institutionName,
                                    onValueChange = { institutionName = it },
                                    label = { Text("Institution / Masjid Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Daily Progress Sheet", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Enable daily checklist tracking for teachers",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate600
                                        )
                                    }
                                    Switch(
                                        checked = dailyProgressToggle,
                                        onCheckedChange = { dailyProgressToggle = it }
                                    )
                                }
                            }

                            if (signupRole == UserRole.PARENT) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = studentIdentifier,
                                    onValueChange = { studentIdentifier = it },
                                    label = { Text("Student Email or Username") },
                                    supportingText = { Text("Creates a pending link request for Teacher/Admin approval.") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onDemoLogin(
                                        signupRole,
                                        signupName.ifBlank { null },
                                        signupEmail.ifBlank { null },
                                        if (signupRole == UserRole.ADMIN) institutionName else null,
                                        dailyProgressToggle,
                                        if (signupRole == UserRole.PARENT) studentIdentifier else null
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_custom_signup_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Launch ${signupRole.displayName} Workspace")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.brand_credit),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate600,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DemoRoleButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = EmeraldContainer.copy(alpha = 0.28f),
            contentColor = EmeraldDeep
        ),
        modifier = modifier.height(52.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleOnboardingScreen(
    defaultName: String,
    verifiedEmail: String,
    isSaving: Boolean,
    onSubmit: (
        name: String,
        email: String,
        role: UserRole,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String,
        parentClassCode: String,
        onboardingCoursesByLevel: Map<CourseDivision, String>,
        onboardingInviteEmails: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedRole by remember { mutableStateOf(UserRole.TEACHER) }
    var name by remember { mutableStateOf(defaultName.ifBlank { verifiedEmail.substringBefore("@") }) }
    var institutionName by remember { mutableStateOf("Bayaan Academy") }
    var dailyProgressEnabled by remember { mutableStateOf(true) }
    var studentIdentifier by remember { mutableStateOf("") }
    var parentClassCode by remember { mutableStateOf("") }
    val staffDivisions = remember {
        listOf(CourseDivision.ES, CourseDivision.MS, CourseDivision.HS, CourseDivision.TAHFEEZ)
    }
    var selectedLevels by remember { mutableStateOf(setOf(CourseDivision.MS)) }
    val courseNamesByLevel = remember {
        mutableStateMapOf(
            CourseDivision.ES to "",
            CourseDivision.MS to "",
            CourseDivision.HS to "",
            CourseDivision.TAHFEEZ to ""
        )
    }
    var onboardingInviteEmails by remember { mutableStateOf("") }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 580.dp)) {
                BayaanHeroBanner(
                    title = "Complete Your Bayaan Profile",
                    subtitle = "Signed in as $verifiedEmail. Choose your role to sync classrooms and permissions."
                )
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("I am joining as:", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UserRole.primaryRoles.forEach { role ->
                                FilterChip(
                                    selected = selectedRole == role,
                                    onClick = { selectedRole = role },
                                    label = { Text(role.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldContainer,
                                        selectedLabelColor = EmeraldDeep
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = verifiedEmail,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Verified Google Email") },
                            supportingText = {
                                if (selectedRole == UserRole.STUDENT) {
                                    Text("Classes enrolled with this email appear automatically!")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (selectedRole == UserRole.TEACHER || selectedRole == UserRole.ADMIN) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                color = EmeraldContainer.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "Teacher / Staff Class Setup",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                    Text(
                                        text = "1. Which level(s) do you teach? (Choose one or multiple)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate600
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        staffDivisions.forEach { div ->
                                            val active = div in selectedLevels
                                            FilterChip(
                                                selected = active,
                                                onClick = {
                                                    selectedLevels = if (active && selectedLevels.size > 1) {
                                                        selectedLevels - div
                                                    } else {
                                                        selectedLevels + div
                                                    }
                                                },
                                                label = { Text(div.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = EmeraldContainer,
                                                    selectedLabelColor = EmeraldDeep
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        text = "2. Course Name(s) for each selected level",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate600
                                    )
                                    staffDivisions.filter { it in selectedLevels }.forEach { div ->
                                        OutlinedTextField(
                                            value = courseNamesByLevel[div].orEmpty(),
                                            onValueChange = { courseNamesByLevel[div] = it },
                                            label = { Text("${div.shortLabel} Course Name(s)") },
                                            placeholder = { Text("e.g., ${div.shortLabel} Quran & Tajweed, Islamic Studies") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_courses_${div.code}")
                                        )
                                    }
                                    Text(
                                        text = "3. Student Invitations (Optional)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate600
                                    )
                                    OutlinedTextField(
                                        value = onboardingInviteEmails,
                                        onValueChange = { onboardingInviteEmails = it },
                                        label = { Text("Invite Student Emails") },
                                        placeholder = { Text("student1@bayaanacademy.com, student2@gmail.com") },
                                        supportingText = { Text("Comma or newline separated; courses appear when students sign in.") },
                                        minLines = 2,
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_invite_emails")
                                    )
                                }
                            }
                        }

                        if (selectedRole == UserRole.ADMIN) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = institutionName,
                                onValueChange = { institutionName = it },
                                label = { Text("Institution / Masjid Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Daily Progress Sheet", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Enable daily memorization & Tajweed checklist",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600
                                    )
                                }
                                Switch(
                                    checked = dailyProgressEnabled,
                                    onCheckedChange = { dailyProgressEnabled = it }
                                )
                            }
                        }

                        if (selectedRole == UserRole.PARENT) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = studentIdentifier,
                                onValueChange = { studentIdentifier = it },
                                label = { Text("Student Email or Username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = parentClassCode,
                                onValueChange = { parentClassCode = it },
                                label = { Text("Class Code (from Teacher Roster)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val selectedMap = selectedLevels.associateWith { div ->
                                    courseNamesByLevel[div].orEmpty()
                                }
                                onSubmit(
                                    name,
                                    verifiedEmail,
                                    selectedRole,
                                    institutionName,
                                    dailyProgressEnabled,
                                    studentIdentifier,
                                    parentClassCode,
                                    selectedMap,
                                    onboardingInviteEmails
                                )
                            },
                            enabled = !isSaving && name.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("complete_onboarding_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Enter Live BA class", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Sign out & switch Google account")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.brand_credit),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate600,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
        }
    }
}
