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
import com.example.data.model.Classroom
import com.example.data.model.LinkRequestStatus
import com.example.data.model.ParentLinkRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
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

@Composable
fun RosterEnrollmentTab(
    classroom: Classroom,
    profile: UserProfile,
    parentRequestsState: UiState<List<ParentLinkRequest>>,
    onEnrollStudentEmail: (String) -> Unit,
    onSubmitParentLinkRequest: (studentIdentifier: String, classCode: String) -> Unit,
    onResolveParentLink: (ParentLinkRequest, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isStaff = profile.parsedRole.isStaff
    val clipboard = LocalClipboardManager.current
    var emailInput by remember(classroom.id) { mutableStateOf("") }
    var parentStudentInput by remember { mutableStateOf(profile.linkedStudentEmail) }
    var parentClassCodeInput by remember(classroom.id) { mutableStateOf(classroom.id) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Class Join Code Card (helpful for Parent link requests)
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
                        Text("Class Join Code", style = MaterialTheme.typography.labelSmall, color = EmeraldDeep)
                        Text(
                            text = classroom.id,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(classroom.id)) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Class Code", tint = EmeraldDeep)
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
                            Text("Enroll Student by Email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add a student's email before or after they create an account. Enrolled classes appear automatically when they sign in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Student Email Address") },
                            placeholder = { Text("e.g., student@gmail.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("enroll_student_email_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (emailInput.isNotBlank()) {
                                    onEnrollStudentEmail(emailInput)
                                    emailInput = ""
                                }
                            },
                            enabled = emailInput.contains("@"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enroll_student_button")
                        ) {
                            Text("Enroll Student", fontWeight = FontWeight.Bold)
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
            items(classroom.enrolledEmails) { enrolledEmail ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(enrolledEmail, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Email synced for instant classroom access",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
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
