package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelType
import com.example.data.model.Classroom
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate600

@Composable
fun SidebarDrawerContent(
    profile: UserProfile,
    classrooms: List<Classroom>,
    selectedClassId: String?,
    showAllCoursesView: Boolean,
    isDemoMode: Boolean,
    onSelectClass: (String) -> Unit,
    onOpenAllCourses: () -> Unit,
    onJoinLiveForClass: (String) -> Unit,
    onCreateMultipleCourses: (courses: List<Pair<String, String>>, studentEmailsRaw: String) -> Unit,
    onJoinFromCanvasOrCode: (String) -> Unit,
    onSwitchDemoRole: ((UserRole) -> Unit)?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinCanvasDialog by remember { mutableStateOf(false) }

    val classItems = classrooms.filter { it.parsedChannelType == ChannelType.CLASS }
    val channelItems = classrooms.filter { it.parsedChannelType != ChannelType.CLASS }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Brand & User Header
        Surface(
            color = EmeraldContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = profile.institutionName.ifBlank { "Bayaan Academy" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RoleBadgeChip(role = profile.parsedRole)
                }
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // + Create Courses & Invite Students ONLY for Admins and Teachers
        if (profile.parsedRole.isStaff) {
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_class_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Courses & Invite", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = { showJoinCanvasDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("join_canvas_sidebar_button")
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Join via Canvas / Code", maxLines = 1)
        }
        Spacer(modifier = Modifier.height(14.dp))

        // Classes Section
        Text(
            text = "CLASSES",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate600,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        NavigationDrawerItem(
            label = { Text("All Courses (${classItems.size})", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
            selected = showAllCoursesView,
            onClick = onOpenAllCourses,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier
                .padding(vertical = 2.dp)
                .testTag("sidebar_all_courses_button")
        )

        if (classItems.isEmpty()) {
            Text(
                text = if (profile.parsedRole == UserRole.PARENT) {
                    "Pending teacher approval for student classes."
                } else {
                    "No classes enrolled yet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Slate600,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        } else {
            classItems.forEach { classroom ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NavigationDrawerItem(
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = classroom.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (classroom.canvasCourseId.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = "Canvas Instructure Linked",
                                        tint = EmeraldDeep,
                                        modifier = Modifier.padding(start = 4.dp).size(15.dp)
                                    )
                                }
                                if (classroom.classLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Class Locked",
                                        tint = AmberWarning,
                                        modifier = Modifier.padding(start = 4.dp).size(15.dp)
                                    )
                                }
                                if (classroom.proctorModeActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "Proctor Mode Active",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.padding(start = 4.dp).size(15.dp)
                                    )
                                }
                            }
                        },
                        icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                        selected = !showAllCoursesView && classroom.id == selectedClassId,
                        onClick = { onSelectClass(classroom.id) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                            selectedIconColor = EmeraldDeep,
                            selectedTextColor = EmeraldDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp)
                            .testTag("sidebar_class_${classroom.id}")
                    )
                    IconButton(
                        onClick = { onJoinLiveForClass(classroom.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sidebar_live_${classroom.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Join live session for ${classroom.title}",
                            tint = if (classroom.liveSessionActive) EmeraldPrimary else Slate600
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Channels Section
        Text(
            text = "SCHOOL CHANNELS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate600,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        channelItems.forEach { channel ->
            val icon = if (channel.parsedChannelType == ChannelType.ANNOUNCEMENTS) {
                Icons.Rounded.Campaign
            } else {
                Icons.AutoMirrored.Rounded.Chat
            }
            NavigationDrawerItem(
                label = {
                    Text(
                        text = channel.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = { Icon(icon, contentDescription = null) },
                selected = channel.id == selectedClassId,
                onClick = { onSelectClass(channel.id) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                    selectedIconColor = EmeraldDeep,
                    selectedTextColor = EmeraldDeep
                ),
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .testTag("sidebar_channel_${channel.id}")
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(16.dp))

        // Quick Demo Role Switcher if in 1-Click Demo Mode
        if (isDemoMode && onSwitchDemoRole != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Switch Demo Role", style = MaterialTheme.typography.labelSmall, color = Slate600)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    UserRole.entries.take(2).forEach { r ->
                        OutlinedButton(
                            onClick = { onSwitchDemoRole(r) },
                            enabled = profile.parsedRole != r,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text(r.displayName, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    UserRole.entries.drop(2).forEach { r ->
                        OutlinedButton(
                            onClick = { onSwitchDemoRole(r) },
                            enabled = profile.parsedRole != r,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text(r.displayName, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isDemoMode) "Exit Demo" else "Sign Out")
        }
    }

    if (showCreateDialog) {
        CreateMultipleCoursesDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { courses, studentEmailsRaw ->
                onCreateMultipleCourses(courses, studentEmailsRaw)
                showCreateDialog = false
            }
        )
    }

    if (showJoinCanvasDialog) {
        JoinCanvasOrCodeDialog(
            onDismiss = { showJoinCanvasDialog = false },
            onJoin = { rawInput ->
                onJoinFromCanvasOrCode(rawInput)
                showJoinCanvasDialog = false
            }
        )
    }
}

@Composable
private fun JoinCanvasOrCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join from Canvas Instructure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste a Canvas Course URL, numeric Course ID (e.g., 10425), bayaanacademy://join link, or Class Code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Canvas URL / Course ID / Code") },
                    placeholder = { Text("https://school.instructure.com/courses/10425") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sidebar_canvas_join_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(input) },
                enabled = input.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_canvas_join_button")
            ) {
                Text("Join Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateMultipleCoursesDialog(
    onDismiss: () -> Unit,
    onCreate: (courses: List<Pair<String, String>>, studentEmailsRaw: String) -> Unit
) {
    val courseRows = remember { mutableStateListOf("" to "") }
    var studentEmailsRaw by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Courses & Invite Students") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Create one or multiple Bayaan courses and invite students by email so courses sync automatically when they sign in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                courseRows.forEachIndexed { idx, pair ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Course ${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    modifier = Modifier.weight(1f)
                                )
                                if (courseRows.size > 1) {
                                    IconButton(
                                        onClick = { courseRows.removeAt(idx) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove course row", tint = RoseDanger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = pair.first,
                                onValueChange = { courseRows[idx] = it to pair.second },
                                label = { Text("Course Name") },
                                placeholder = { Text("e.g., Hifz Intensive") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("new_class_title_input_$idx")
                            )
                            OutlinedTextField(
                                value = pair.second,
                                onValueChange = { courseRows[idx] = pair.first to it },
                                label = { Text("Description (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (courseRows.size < 6) {
                    TextButton(
                        onClick = { courseRows.add("" to "") },
                        modifier = Modifier.testTag("add_another_course_row_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Another Course")
                    }
                }

                OutlinedTextField(
                    value = studentEmailsRaw,
                    onValueChange = { studentEmailsRaw = it },
                    label = { Text("Invite Student Emails (Optional)") },
                    placeholder = { Text("student1@school.edu, student2@school.edu") },
                    supportingText = { Text("Separate multiple emails with commas or new lines.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("create_courses_emails_input")
                )
            }
        },
        confirmButton = {
            val validCount = courseRows.count { it.first.trim().length >= 2 }
            Button(
                onClick = { onCreate(courseRows.toList(), studentEmailsRaw) },
                enabled = validCount > 0,
                modifier = Modifier.testTag("confirm_create_class_button")
            ) {
                Text(if (validCount <= 1) "Create Course" else "Create $validCount Courses")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
