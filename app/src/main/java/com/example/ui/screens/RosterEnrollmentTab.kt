package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.FilterChip
import com.example.data.bacwhw.BaCwHwClient
import com.example.data.model.AttendanceRecord
import com.example.ui.components.AttendanceTrendsCard
import com.example.data.model.AttendanceStatus
import com.example.data.model.Classroom
import com.example.data.model.LinkRequestStatus
import com.example.data.model.ParentLinkRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.schedule.AcademyScheduleHelper
import com.example.data.schedule.AcademyScheduleStatus
import com.example.ui.components.AcademySchedulePill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate600
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RosterEnrollmentTab(
    classroom: Classroom,
    profile: UserProfile,
    parentRequestsState: UiState<List<ParentLinkRequest>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    onEnrollStudentEmails: (String) -> Unit,
    onSubmitParentLinkRequest: (studentIdentifier: String, classCode: String) -> Unit,
    onResolveParentLink: (ParentLinkRequest, Boolean) -> Unit,
    onSelfCheckInPresent: () -> Unit,
    onMarkAttendance: (studentEmail: String, studentName: String, studentUid: String, status: AttendanceStatus) -> Unit,
    onMarkAllPresent: () -> Unit,
    onSetStudentCameraForced: (studentUid: String, forced: Boolean) -> Unit = { _, _ -> },
    onAwardStudentBucks: (toUid: String, toName: String, toEmail: String, amount: Long, reason: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateStudentRole: (studentEmail: String, newRole: UserRole, studentUid: String) -> Unit = { _, _, _ -> },
    scheduleStatus: AcademyScheduleStatus = remember { AcademyScheduleHelper.evaluate() },
    modifier: Modifier = Modifier
) {
    val isStaff = profile.hasStaffControl
    val isApprovedParent = profile.parsedRole == UserRole.PARENT && profile.uid in classroom.approvedParentUids
    val clipboard = LocalClipboardManager.current
    var emailInput by remember(classroom.id) { mutableStateOf("") }
    var parentStudentInput by remember { mutableStateOf(profile.linkedStudentEmail) }
    var parentClassCodeInput by remember(classroom.id) { mutableStateOf(classroom.id) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Class Join Code & BA CW/HW Invite Link Card
        item {
            Surface(
                color = EmeraldContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (classroom.baCourseCode.isNotBlank()) {
                                "BA CW/HW Code: ${classroom.baCourseCode}"
                            } else {
                                "Class Join Code"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDeep
                        )
                        Text(
                            text = classroom.id,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                    IconButton(
                        onClick = {
                            val link = BaCwHwClient.buildBaJoinDeepLink(classroom.id, classroom.baCourseCode)
                            clipboard.setText(AnnotatedString(link))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Live BA class invite link", tint = EmeraldDeep)
                    }
                }
            }
        }

        // Weekly Attendance Trends Dashboard (Teachers & Admins)
        if (isStaff) {
            item {
                val allRecords = (attendanceState as? UiState.Success)?.data.orEmpty()
                AttendanceTrendsCard(
                    classTitle = classroom.title,
                    records = allRecords,
                    enrolledEmails = classroom.enrolledEmails
                )
            }
        }

        // Today's Attendance Check-In & Roll
        item {
            val todayLabel = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()) }
            val records = (attendanceState as? UiState.Success)?.data.orEmpty()
            val todayRecords = records.filter {
                it.dateLabel == todayLabel || it.dateLabel.equals("Today", ignoreCase = true)
            }
            val presentCount = todayRecords.count { it.parsedStatus == AttendanceStatus.PRESENT }
            val lateCount = todayRecords.count { it.parsedStatus == AttendanceStatus.LATE }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (scheduleStatus.isFridayNoClass) "Friday (Jumu'ah — No Class)" else "Today's Attendance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AcademySchedulePill(scheduleStatus = scheduleStatus)
                            }
                            Text(
                                text = if (scheduleStatus.isFridayNoClass) {
                                    "$todayLabel • Regular live classes run Mon–Thu (optional roll for extra sessions)"
                                } else {
                                    "$todayLabel • $presentCount Present, $lateCount Late of ${classroom.enrolledEmails.size} enrolled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        if (isStaff && classroom.enrolledEmails.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("Live BA class — Bayaan Academy: ${classroom.title} ($todayLabel)")
                                        if (classroom.baCourseCode.isNotBlank()) {
                                            appendLine("BA CW/HW Course Code: ${classroom.baCourseCode}")
                                        }
                                        appendLine("Enrolled Students: ${classroom.enrolledEmails.size}")
                                        appendLine("Present: $presentCount | Late: $lateCount")
                                        classroom.enrolledEmails.forEach { email ->
                                            val st = todayRecords.firstOrNull {
                                                it.studentEmail.equals(email, ignoreCase = true)
                                            }?.parsedStatus?.label ?: "Unmarked"
                                            appendLine(" - $email: $st")
                                        }
                                    }
                                    clipboard.setText(AnnotatedString(summary))
                                },
                                modifier = Modifier.size(48.dp).testTag("copy_attendance_report_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Attendance Report", tint = EmeraldPrimary)
                            }
                            OutlinedButton(
                                onClick = onMarkAllPresent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("mark_all_present_button")
                            ) {
                                Text("All Present", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (profile.parsedRole.isStudentOrAssistant) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val myRecord = todayRecords.firstOrNull {
                            it.studentUid == profile.uid || it.studentEmail.equals(profile.email, ignoreCase = true)
                        }
                        if (myRecord != null) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldDeep)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Checked In Today: ${myRecord.parsedStatus.label}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onSelfCheckInPresent,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("student_checkin_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Check In Present", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (isStaff && classroom.enrolledEmails.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        classroom.enrolledEmails.forEach { email ->
                            val existing = todayRecords.firstOrNull {
                                it.studentEmail.equals(email, ignoreCase = true)
                            }
                            val displayName = existing?.studentName?.ifBlank { null }
                                ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = existing?.parsedStatus?.label ?: "Unmarked",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (existing?.parsedStatus) {
                                                AttendanceStatus.PRESENT -> EmeraldDeep
                                                AttendanceStatus.LATE -> AmberWarning
                                                AttendanceStatus.ABSENT -> RoseDanger
                                                else -> Slate600
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AttendanceStatus.entries.forEach { status ->
                                            FilterChip(
                                                selected = existing?.parsedStatus == status,
                                                onClick = {
                                                    onMarkAttendance(
                                                        email,
                                                        displayName,
                                                        existing?.studentUid.orEmpty(),
                                                        status
                                                    )
                                                },
                                                label = { Text(status.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Staff: Instant Student Email Enrollment Form
        if (isStaff) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Invite Students by Email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add one or more student emails (comma or newline separated) before or after they create an account. Courses appear automatically when they sign in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Student Email(s)") },
                            placeholder = { Text("e.g., student1@gmail.com, student2@gmail.com") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("enroll_student_email_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (emailInput.isNotBlank()) {
                                    onEnrollStudentEmails(emailInput)
                                    emailInput = ""
                                }
                            },
                            enabled = emailInput.contains("@"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enroll_student_button")
                        ) {
                            Text("Invite & Sync Student(s)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Enrolled Class Roster
        item {
            Text(
                text = "Enrolled Class Roster (${classroom.enrolledEmails.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (classroom.enrolledEmails.isEmpty()) {
            item {
                Text(
                    text = "No students enrolled in this class yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600
                )
            }
        } else {
            val attendanceRecords = (attendanceState as? UiState.Success)?.data.orEmpty()
            items(classroom.enrolledEmails.mapIndexed { idx, e -> idx to e }, key = { it.second }) { (idx, enrolledEmail) ->
                val matchedRecord = attendanceRecords.firstOrNull {
                    it.studentEmail.equals(enrolledEmail, ignoreCase = true) && it.studentUid.isNotBlank()
                }
                val resolvedUid = matchedRecord?.studentUid?.ifBlank { null }
                    ?: classroom.studentUids.getOrNull(idx).orEmpty()
                val targetKey = resolvedUid.ifBlank { enrolledEmail.lowercase() }
                val studentName = matchedRecord?.studentName?.ifBlank { null }
                    ?: enrolledEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                val isCamForced = classroom.forceStudentCamerasOn ||
                    targetKey in classroom.forceCameraStudentUids ||
                    enrolledEmail.lowercase() in classroom.forceCameraStudentUids
                val canManageStudentCamera = isStaff ||
                    (isApprovedParent && (profile.linkedStudentEmail.isBlank() || profile.linkedStudentEmail.equals(enrolledEmail, ignoreCase = true)))

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(enrolledEmail, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (isCamForced) "Camera Required ON in Live Class" else "Email synced for instant classroom access",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCamForced) AmberWarning else Slate600
                                )
                            }
                            Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "ENROLLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val isClassAssistant = classroom.isClassAssistantEmail(enrolledEmail)
                        val isCoTeacher = resolvedUid.isNotBlank() && resolvedUid in classroom.staffUids
                        val currentRosterRole = when {
                            isCoTeacher -> UserRole.TEACHER
                            isClassAssistant -> UserRole.CLASS_ASSISTANT
                            else -> UserRole.STUDENT
                        }
                        if (isClassAssistant || isCoTeacher) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = if (isCoTeacher) EmeraldContainer else AmberContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("roster_role_badge_${enrolledEmail.lowercase()}")
                            ) {
                                Text(
                                    text = if (isCoTeacher) "CO-TEACHER (Staff)" else "★ CLASS ASSISTANT (Perk)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCoTeacher) EmeraldDeep else AmberWarning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (canManageStudentCamera || isStaff) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canManageStudentCamera) {
                                    OutlinedButton(
                                        onClick = { onSetStudentCameraForced(targetKey, !isCamForced) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isCamForced) AmberContainer else PureWhite,
                                            contentColor = if (isCamForced) AmberWarning else EmeraldDeep
                                        ),
                                        modifier = Modifier.height(42.dp).testTag("roster_force_cam_${enrolledEmail.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = if (isCamForced) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (isCamForced) "Camera Forced ON" else "Force Camera ON",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (isStaff) {
                                    OutlinedButton(
                                        onClick = {
                                            onAwardStudentBucks(
                                                resolvedUid,
                                                studentName,
                                                enrolledEmail,
                                                10L,
                                                "Participation & Adab in ${classroom.title}"
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(42.dp).testTag("roster_award_bucks_${enrolledEmail.lowercase()}")
                                    ) {
                                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("+10 Bucks", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        if (isStaff) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Class Role (BA Bucks Perk / Assistant)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    UserRole.STUDENT to "Student",
                                    UserRole.CLASS_ASSISTANT to "Class Assistant",
                                    UserRole.TEACHER to "Co-Teacher"
                                ).forEach { (targetRole, roleLabel) ->
                                    val roleKey = when (targetRole) {
                                        UserRole.CLASS_ASSISTANT -> "assistant"
                                        UserRole.TEACHER -> "coteacher"
                                        else -> "student"
                                    }
                                    FilterChip(
                                        selected = currentRosterRole == targetRole,
                                        onClick = { onUpdateStudentRole(enrolledEmail, targetRole, resolvedUid) },
                                        label = { Text(roleLabel, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("roster_role_${enrolledEmail.lowercase()}_$roleKey")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Parent Link Request Form (for Parents)
        if (profile.parsedRole == UserRole.PARENT) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Link Another Student / Class", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = parentStudentInput,
                            onValueChange = { parentStudentInput = it },
                            label = { Text("Student Email or Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = parentClassCodeInput,
                            onValueChange = { parentClassCodeInput = it },
                            label = { Text("Class Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onSubmitParentLinkRequest(parentStudentInput, parentClassCodeInput) },
                            enabled = parentStudentInput.isNotBlank() && parentClassCodeInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Submit Link Request")
                        }
                    }
                }
            }
        }

        // Parent-to-Student Link Approval Queue (visible to Staff & Parents)
        if (isStaff || profile.parsedRole == UserRole.PARENT) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isStaff) "Parent-to-Student Link Requests" else "My Link Requests",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (parentRequestsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(parentRequestsState.message, color = RoseDanger) }
                is UiState.Success -> {
                    val requests = parentRequestsState.data
                    if (requests.isEmpty()) {
                        item {
                            Text(
                                text = "No parent link requests at this time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Slate600
                            )
                        }
                    } else {
                        items(requests, key = { it.id }) { req ->
                            ParentLinkRequestCard(
                                request = req,
                                canApprove = isStaff && req.parsedStatus == LinkRequestStatus.PENDING,
                                onApprove = { onResolveParentLink(req, true) },
                                onReject = { onResolveParentLink(req, false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentLinkRequestCard(
    request: ParentLinkRequest,
    canApprove: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val (bg, fg) = when (request.parsedStatus) {
        LinkRequestStatus.PENDING -> AmberContainer to AmberWarning
        LinkRequestStatus.APPROVED -> EmeraldContainer to EmeraldDeep
        LinkRequestStatus.REJECTED -> RoseContainer to RoseDanger
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(request.parentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(request.parentEmail, style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                Surface(color = bg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = request.parsedStatus.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Student: ${request.studentIdentifier} • Class: ${request.classTitle}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (canApprove) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = RoseDanger)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reject")
                    }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("approve_parent_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve")
                    }
                }
            }
        }
    }
}
