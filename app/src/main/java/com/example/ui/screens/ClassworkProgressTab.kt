package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkType
import com.example.data.model.DailyProgressEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600

@Composable
fun ClassworkProgressTab(
    classroom: Classroom,
    profile: UserProfile,
    classworkState: UiState<List<ClassworkItem>>,
    progressState: UiState<List<DailyProgressEntry>>,
    onAddClasswork: (title: String, desc: String, type: ClassworkType, url: String, due: String) -> Unit,
    onSaveDailyProgress: (DailyProgressEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val isStaff = profile.parsedRole.isStaff
    var subTab by remember { mutableIntStateOf(0) }
    var showAddClassworkDialog by remember { mutableStateOf(false) }
    var editingProgressTarget by remember { mutableStateOf<DailyProgressEntry?>(null) }
    val uriHandler = LocalUriHandler.current

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-navigation Pills: Classwork & Materials vs Daily Progress Sheet
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text("Classwork & Links") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldDeep
                ),
                modifier = Modifier.testTag("subtab_classwork")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text("Daily Progress Sheet") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldDeep
                ),
                modifier = Modifier.testTag("subtab_daily_progress")
            )
        }

        if (subTab == 0) {
            if (isStaff) {
                Button(
                    onClick = { showAddClassworkDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .testTag("post_classwork_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post Lesson Link / Assignment / Material", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (classworkState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is UiState.Error -> Text(classworkState.message, color = RoseDanger, modifier = Modifier.align(Alignment.Center).padding(16.dp))
                    is UiState.Success -> {
                        val items = classworkState.data
                        if (items.isEmpty()) {
                            Text(
                                text = "No classwork posted yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Slate600,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.id }) { item ->
                                    ClassworkCard(
                                        item = item,
                                        onOpenLink = { url ->
                                            try {
                                                uriHandler.openUri(url)
                                            } catch (_: Exception) {
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Daily Progress Sheet
            if (!classroom.dailyProgressEnabled) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Daily Progress Sheet is disabled for this classroom in Admin settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate600
                    )
                }
            } else {
                if (isStaff) {
                    Button(
                        onClick = {
                            val firstEmail = classroom.enrolledEmails.firstOrNull() ?: "student@bayaan.edu"
                            editingProgressTarget = DailyProgressEntry(
                                studentEmail = firstEmail,
                                studentName = firstEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                                dateLabel = "Today"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .testTag("add_daily_progress_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record Student Daily Progress", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (progressState) {
                        is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        is UiState.Error -> Text(progressState.message, color = RoseDanger, modifier = Modifier.align(Alignment.Center).padding(16.dp))
                        is UiState.Success -> {
                            val entries = progressState.data
                            if (entries.isEmpty()) {
                                Text(
                                    text = "No Daily Progress Sheet entries recorded yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate600,
                                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(entries, key = { it.id }) { entry ->
                                        DailyProgressCard(
                                            entry = entry,
                                            canEdit = isStaff,
                                            onEdit = { editingProgressTarget = entry },
                                            onQuickToggle = { updated -> onSaveDailyProgress(updated) }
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

    if (showAddClassworkDialog) {
        AddClassworkDialog(
            onDismiss = { showAddClassworkDialog = false },
            onConfirm = { title, desc, type, url, due ->
                onAddClasswork(title, desc, type, url, due)
                showAddClassworkDialog = false
            }
        )
    }

    editingProgressTarget?.let { target ->
        EditDailyProgressDialog(
            initial = target,
            enrolledEmails = classroom.enrolledEmails,
            onDismiss = { editingProgressTarget = null },
            onSave = { updated ->
                onSaveDailyProgress(updated)
                editingProgressTarget = null
            }
        )
    }
}

@Composable
private fun ClassworkCard(
    item: ClassworkItem,
    onOpenLink: (String) -> Unit
) {
    val (icon, badgeColor, badgeText) = when (item.parsedType) {
        ClassworkType.LESSON_LINK -> Triple(Icons.Rounded.Link, SkyContainer, SkyInfo)
        ClassworkType.ASSIGNMENT -> Triple(Icons.AutoMirrored.Rounded.Assignment, EmeraldContainer, EmeraldDeep)
        ClassworkType.STUDY_MATERIAL -> Triple(Icons.AutoMirrored.Rounded.MenuBook, EmeraldContainer, EmeraldDeep)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeColor) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = badgeText, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.parsedType.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeText
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (item.dueDateLabel.isNotBlank()) {
                    Text(
                        text = item.dueDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (item.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = item.description, style = MaterialTheme.typography.bodyMedium, color = Slate600)
            }
            if (item.resourceUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onOpenLink(item.resourceUrl) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Resource Link")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyProgressCard(
    entry: DailyProgressEntry,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onQuickToggle: (DailyProgressEntry) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${entry.studentEmail} • ${entry.dateLabel}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                if (canEdit) {
                    TextButton(onClick = onEdit, modifier = Modifier.height(48.dp)) {
                        Text("Edit Notes")
                    }
                }
            }
            val completedCount = listOf(
                entry.memorizationCompleted,
                entry.tajweedPracticed,
                entry.homeworkSubmitted,
                entry.adabParticipation
            ).count { it }
            val progressPct = completedCount / 4f
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { progressPct },
                    color = EmeraldPrimary,
                    trackColor = EmeraldContainer,
                    modifier = Modifier.weight(1f).height(6.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$completedCount/4 • ${(progressPct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            ChecklistRow("Quran Memorization", entry.memorizationCompleted, canEdit) {
                onQuickToggle(entry.copy(memorizationCompleted = it))
            }
            ChecklistRow("Tajweed Practiced", entry.tajweedPracticed, canEdit) {
                onQuickToggle(entry.copy(tajweedPracticed = it))
            }
            ChecklistRow("Homework Submitted", entry.homeworkSubmitted, canEdit) {
                onQuickToggle(entry.copy(homeworkSubmitted = it))
            }
            ChecklistRow("Adab & Participation", entry.adabParticipation, canEdit) {
                onQuickToggle(entry.copy(adabParticipation = it))
            }

            if (entry.teacherNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Teacher Notes: ${entry.teacherNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (enabled) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        } else {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (checked) EmeraldPrimary else Slate600.copy(alpha = 0.35f),
                modifier = Modifier.padding(10.dp).size(20.dp)
            )
        }
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddClassworkDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, type: ClassworkType, url: String, due: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("This Week") }
    var selectedType by remember { mutableStateOf(ClassworkType.LESSON_LINK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Classwork") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassworkType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Instructions / Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Lesson / Resource URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Due / Schedule Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, desc, selectedType, url, due) },
                enabled = title.isNotBlank()
            ) { Text("Post") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditDailyProgressDialog(
    initial: DailyProgressEntry,
    enrolledEmails: List<String>,
    onDismiss: () -> Unit,
    onSave: (DailyProgressEntry) -> Unit
) {
    var studentEmail by remember { mutableStateOf(initial.studentEmail) }
    var studentName by remember { mutableStateOf(initial.studentName) }
    var dateLabel by remember { mutableStateOf(initial.dateLabel.ifBlank { "Today" }) }
    var mem by remember { mutableStateOf(initial.memorizationCompleted) }
    var tajweed by remember { mutableStateOf(initial.tajweedPracticed) }
    var hw by remember { mutableStateOf(initial.homeworkSubmitted) }
    var adab by remember { mutableStateOf(initial.adabParticipation) }
    var notes by remember { mutableStateOf(initial.teacherNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Progress Sheet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (enrolledEmails.isNotEmpty() && initial.id.isBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        enrolledEmails.take(4).forEach { email ->
                            FilterChip(
                                selected = studentEmail == email,
                                onClick = {
                                    studentEmail = email
                                    studentName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                                },
                                label = { Text(email.substringBefore("@")) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentEmail,
                    onValueChange = { studentEmail = it },
                    label = { Text("Student Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChecklistRow("Memorization Completed", mem, true) { mem = it }
                ChecklistRow("Tajweed Practiced", tajweed, true) { tajweed = it }
                ChecklistRow("Homework Submitted", hw, true) { hw = it }
                ChecklistRow("Adab & Participation", adab, true) { adab = it }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Teacher Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            studentEmail = studentEmail.trim().lowercase(),
                            studentName = studentName.trim(),
                            dateLabel = dateLabel,
                            memorizationCompleted = mem,
                            tajweedPracticed = tajweed,
                            homeworkSubmitted = hw,
                            adabParticipation = adab,
                            teacherNotes = notes.trim()
                        )
                    )
                },
                enabled = studentEmail.contains("@") && studentName.isNotBlank()
            ) { Text("Save Sheet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
