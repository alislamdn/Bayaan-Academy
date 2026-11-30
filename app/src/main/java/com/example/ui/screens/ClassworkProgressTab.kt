package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.bacwhw.BaCwHwClient
import com.example.data.model.AssessmentQuiz
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.CourseDivision
import com.example.data.model.DailyProgressEntry
import com.example.data.model.ProctorSession
import com.example.data.model.SubmissionStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.CourseGradebookColumn
import com.example.ui.components.CourseGradebookData
import com.example.ui.components.CourseGradebookStudentRow
import com.example.ui.components.DivisionBadgeChip
import com.example.ui.components.buildCourseGradebook
import com.example.ui.components.formatGradebookCsv
import com.example.ui.components.formatGradebookSummary
import com.example.ui.components.formatStudentGradeReport
import com.example.ui.components.inferCwHwKind
import com.example.ui.components.isClassLogEntry
import com.example.ui.components.matchesStudentIdentity
import com.example.ui.components.openSafeExternalUri
import com.example.ui.components.parseSubmissionGradeTag
import com.example.ui.components.stripGradeTagPrefix
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClassworkProgressTab(
    classroom: Classroom,
    profile: UserProfile,
    classworkState: UiState<List<ClassworkItem>>,
    submissionsState: UiState<List<ClassworkSubmission>>,
    progressState: UiState<List<DailyProgressEntry>>,
    onAddClasswork: (title: String, desc: String, type: ClassworkType, url: String, due: String, lessonContent: String, maxPoints: Long, resourceCategory: String) -> Unit,
    onSubmitClasswork: (item: ClassworkItem, responseText: String, attachmentUrl: String) -> Unit,
    onCompleteLesson: (item: ClassworkItem) -> Unit,
    onGradeSubmission: (submissionId: String, score: Long, feedback: String) -> Unit,
    onUpdateBaCourseLink: (baCourseCode: String, division: CourseDivision) -> Unit,
    onImportBaCwHwPack: (division: CourseDivision, baCourseCode: String) -> Unit,
    onSaveDailyProgress: (DailyProgressEntry) -> Unit,
    onFeedback: (String) -> Unit,
    selectedSubTab: Int? = null,
    onSelectSubTab: ((Int) -> Unit)? = null,
    onAwardBucks: (toUid: String, toName: String, toEmail: String, amount: Long, reason: String) -> Unit = { _, _, _, _, _ -> },
    assessmentsState: UiState<List<AssessmentQuiz>> = UiState.Success(emptyList()),
    proctorSessionsState: UiState<List<ProctorSession>> = UiState.Success(emptyList()),
    onUpsertStudentGrade: (
        item: ClassworkItem,
        studentUid: String,
        studentName: String,
        studentEmail: String,
        score: Long?,
        gradeTag: String,
        feedback: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onBulkMarkMissing: (
        item: ClassworkItem,
        enrolledRoster: List<Triple<String, String, String>>,
        existingSubmissions: List<ClassworkSubmission>
    ) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val isStaff = profile.hasStaffControl
    val isParent = profile.parsedRole == UserRole.PARENT
    val identityUid = if (isParent) "" else profile.uid
    val identityEmail = if (isParent) profile.linkedStudentEmail else profile.email
    var internalSubTab by remember { mutableIntStateOf(0) }
    val subTab = selectedSubTab ?: internalSubTab
    fun updateSubTab(nextTab: Int) {
        internalSubTab = nextTab
        onSelectSubTab?.invoke(nextTab)
    }

    var filterType by remember { mutableStateOf<ClassworkType?>(null) }
    var cwHwFilter by remember { mutableStateOf("ALL") }
    var resourceCategoryFilter by remember { mutableStateOf("All") }
    var resourceSearch by remember { mutableStateOf("") }
    var classLogSearch by remember { mutableStateOf("") }
    var bookmarkedIds by remember(profile.uid) { mutableStateOf(setOf<String>()) }
    var showAddClassworkDialog by remember { mutableStateOf(false) }
    var showAddClassLogDialog by remember { mutableStateOf(false) }
    var defaultAddType by remember { mutableStateOf(ClassworkType.ASSIGNMENT) }
    var showBaCwHwDialog by remember { mutableStateOf(false) }
    var readingLessonItem by remember { mutableStateOf<ClassworkItem?>(null) }
    var submittingAssignmentItem by remember { mutableStateOf<ClassworkItem?>(null) }
    var gradingClassworkItem by remember { mutableStateOf<ClassworkItem?>(null) }
    var gradingFocusStudentUid by remember { mutableStateOf<String?>(null) }
    var gradingFocusStudentEmail by remember { mutableStateOf<String?>(null) }
    var showHowToGradeTutorial by remember { mutableStateOf(false) }
    var showStudyFlashcards by remember { mutableStateOf(false) }
    var whatIfTargetRow by remember { mutableStateOf<CourseGradebookStudentRow?>(null) }
    var selectedGradebookStudentRow by remember { mutableStateOf<CourseGradebookStudentRow?>(null) }
    var editingProgressTarget by remember { mutableStateOf<DailyProgressEntry?>(null) }
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current

    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-navigation Pills: BA CW/HW | Resource Library | Daily Progress Sheet | Class Log
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { updateSubTab(0) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("BA CW/HW") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("subtab_classwork")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 1,
                    onClick = { updateSubTab(1) },
                    leadingIcon = { Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Resource Library") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("subtab_resources")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 2,
                    onClick = { updateSubTab(2) },
                    leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Daily Progress Sheet") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("subtab_daily_progress")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 3,
                    onClick = { updateSubTab(3) },
                    leadingIcon = { Icon(Icons.Rounded.HistoryEdu, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Class Log") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("subtab_class_log")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 4,
                    onClick = { updateSubTab(4) },
                    leadingIcon = { Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Gradebook") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("subtab_gradebook")
                )
            }
        }

        if (subTab == 0) {
            if (isStaff) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Button(
                        onClick = {
                            defaultAddType = ClassworkType.ASSIGNMENT
                            showAddClassworkDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("post_classwork_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Post Work", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showBaCwHwDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sync_ba_cwhw_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("BA CW/HW", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showHowToGradeTutorial = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("classwork_how_to_grade_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "How to grade tutorial",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guide", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            OutlinedButton(
                onClick = { showStudyFlashcards = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
                    .testTag("open_study_flashcards_button")
            ) {
                Icon(Icons.Rounded.Style, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Self-Study Flashcard Deck (Course • Tajweed • Python)", maxLines = 1)
            }
            Spacer(modifier = Modifier.height(6.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (classworkState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is UiState.Error -> Text(classworkState.message, color = RoseDanger, modifier = Modifier.align(Alignment.Center).padding(16.dp))
                    is UiState.Success -> {
                        val items = classworkState.data.filter { !isClassLogEntry(it) }
                        val myDoneIds = submissions.filter {
                            matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)
                        }.map { it.classworkId }.toSet()
                        val completedCount = items.count { it.id in myDoneIds }
                        val pendingToGradeCount = submissions.count { it.parsedStatus == SubmissionStatus.SUBMITTED }
                        val myGradedSubs = submissions.filter {
                            matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail) &&
                                it.parsedStatus == SubmissionStatus.GRADED &&
                                it.gradeScore != null
                        }
                        val earnedPts = myGradedSubs.sumOf { it.gradeScore ?: 0L }
                        val possiblePts = myGradedSubs.sumOf { sub ->
                            items.firstOrNull { it.id == sub.classworkId }?.maxPoints ?: 100L
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (items.isNotEmpty() || classroom.baCourseCode.isNotBlank()) {
                                item {
                                    LearningOverviewBanner(
                                        classroom = classroom,
                                        isStaff = isStaff,
                                        totalItems = items.size,
                                        completedItems = completedCount,
                                        pendingToGrade = pendingToGradeCount,
                                        earnedPoints = earnedPts,
                                        possiblePoints = possiblePts
                                    )
                                }
                            }

                            if (items.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val cwCount = items.count { inferCwHwKind(it) == "CW" }
                                            val hwCount = items.count { inferCwHwKind(it) == "HW" }
                                            val pendingCount = items.count { item ->
                                                if (isStaff) {
                                                    submissions.any { it.classworkId == item.id && it.parsedStatus == SubmissionStatus.SUBMITTED }
                                                } else {
                                                    item.id !in myDoneIds && item.parsedType != ClassworkType.RESOURCE
                                                }
                                            }
                                            val gradedCount = items.count { item ->
                                                submissions.any {
                                                    it.classworkId == item.id &&
                                                        (isStaff || matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)) &&
                                                        it.parsedStatus == SubmissionStatus.GRADED
                                                }
                                            }
                                            val chips = listOf(
                                                "ALL" to "All (${items.size})",
                                                "CW" to "CW ($cwCount)",
                                                "HW" to "HW ($hwCount)",
                                                "PENDING" to "Pending ($pendingCount)",
                                                "GRADED" to "Graded ($gradedCount)"
                                            )
                                            items(chips) { (key, label) ->
                                                FilterChip(
                                                    selected = cwHwFilter == key,
                                                    onClick = { cwHwFilter = key },
                                                    label = { Text(label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = EmeraldContainer,
                                                        selectedLabelColor = EmeraldDeep
                                                    ),
                                                    modifier = Modifier.testTag("cwhw_filter_${key.lowercase()}")
                                                )
                                            }
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                FilterChip(
                                                    selected = filterType == null,
                                                    onClick = { filterType = null },
                                                    label = { Text("All Types") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = SkyContainer,
                                                        selectedLabelColor = SkyInfo
                                                    )
                                                )
                                            }
                                            items(ClassworkType.entries) { cType ->
                                                val count = items.count { it.parsedType == cType }
                                                FilterChip(
                                                    selected = filterType == cType,
                                                    onClick = { filterType = if (filterType == cType) null else cType },
                                                    label = { Text("${cType.label} ($count)") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = SkyContainer,
                                                        selectedLabelColor = SkyInfo
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val visibleItems = items.filter { item ->
                                val matchesType = filterType == null || item.parsedType == filterType
                                val matchesMode = when (cwHwFilter) {
                                    "CW" -> inferCwHwKind(item) == "CW"
                                    "HW" -> inferCwHwKind(item) == "HW"
                                    "PENDING" -> if (isStaff) {
                                        submissions.any { it.classworkId == item.id && it.parsedStatus == SubmissionStatus.SUBMITTED }
                                    } else {
                                        item.id !in myDoneIds && item.parsedType != ClassworkType.RESOURCE
                                    }
                                    "GRADED" -> submissions.any {
                                        it.classworkId == item.id &&
                                            (isStaff || matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)) &&
                                            it.parsedStatus == SubmissionStatus.GRADED
                                    }
                                    else -> true
                                }
                                matchesType && matchesMode
                            }

                            if (visibleItems.isEmpty()) {
                                item {
                                    Text(
                                        text = if (items.isEmpty()) "No BA CW/HW items posted yet." else "No matching BA CW/HW items for this filter.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Slate600,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                items(visibleItems, key = { it.id }) { item ->
                                    val itemSubmissions = submissions.filter { it.classworkId == item.id }
                                    val mySubmission = itemSubmissions.firstOrNull {
                                        matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)
                                    }
                                    ClassworkCard(
                                        item = item,
                                        isStaff = isStaff,
                                        mySubmission = mySubmission,
                                        totalSubmissions = itemSubmissions.size,
                                        gradedSubmissions = itemSubmissions.count { it.parsedStatus == SubmissionStatus.GRADED },
                                        onOpenLesson = { readingLessonItem = item },
                                        onOpenSubmit = { submittingAssignmentItem = item },
                                        onOpenGradebook = { gradingClassworkItem = item },
                                        onOpenLink = { url ->
                                            openSafeExternalUri(uriHandler, url, onFeedback)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (subTab == 1) {
            // Resource Library Sub-Tab
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isStaff) {
                    Button(
                        onClick = {
                            defaultAddType = ClassworkType.RESOURCE
                            showAddClassworkDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .testTag("add_resource_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Resource Library", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = resourceSearch,
                    onValueChange = { resourceSearch = it },
                    placeholder = { Text("Search resources, guides, audio...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("resource_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                val categories = listOf("All", "Bookmarked", "PDF Guide", "Audio", "Worksheet", "Slides", "Video")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = resourceCategoryFilter == cat,
                            onClick = { resourceCategoryFilter = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldDeep
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (classworkState) {
                        is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        is UiState.Error -> Text(classworkState.message, color = RoseDanger, modifier = Modifier.align(Alignment.Center).padding(16.dp))
                        is UiState.Success -> {
                            val libraryItems = classworkState.data.filter { item ->
                                !isClassLogEntry(item) && (
                                    item.parsedType == ClassworkType.RESOURCE ||
                                        item.parsedType == ClassworkType.STUDY_MATERIAL ||
                                        item.parsedType == ClassworkType.LESSON_LINK
                                    )
                            }
                            val q = resourceSearch.trim()
                            val filtered = libraryItems.filter { item ->
                                val matchesCat = when (resourceCategoryFilter) {
                                    "All" -> true
                                    "Bookmarked" -> item.id in bookmarkedIds
                                    else -> item.resourceCategory.equals(resourceCategoryFilter, ignoreCase = true) ||
                                        (resourceCategoryFilter == "PDF Guide" && item.parsedType == ClassworkType.STUDY_MATERIAL && item.resourceCategory.isBlank())
                                }
                                val matchesQuery = q.isEmpty() ||
                                    item.title.contains(q, ignoreCase = true) ||
                                    item.description.contains(q, ignoreCase = true) ||
                                    item.resourceCategory.contains(q, ignoreCase = true)
                                matchesCat && matchesQuery
                            }

                            if (filtered.isEmpty()) {
                                Text(
                                    text = "No matching resources in this library yet.",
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
                                    items(filtered, key = { "res_${it.id}" }) { item ->
                                        val isBookmarked = item.id in bookmarkedIds
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                                        Text(
                                                            text = item.resourceCategory.ifBlank { item.parsedType.label },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = EmeraldDeep,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    androidx.compose.material3.IconButton(
                                                        onClick = {
                                                            bookmarkedIds = if (isBookmarked) {
                                                                bookmarkedIds - item.id
                                                            } else {
                                                                bookmarkedIds + item.id
                                                            }
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark resource",
                                                            tint = if (isBookmarked) EmeraldPrimary else Slate600
                                                        )
                                                    }
                                                }
                                                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                if (item.description.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { readingLessonItem = item },
                                                        shape = RoundedCornerShape(10.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                                        modifier = Modifier.weight(1f).height(48.dp)
                                                    ) {
                                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Open Resource")
                                                    }
                                                    if (item.resourceUrl.isNotBlank()) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                openSafeExternalUri(uriHandler, item.resourceUrl, onFeedback)
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.height(48.dp)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open link")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (subTab == 2) {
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
        } else if (subTab == 3) {
            // Class Log Sub-Tab (subTab == 3)
            val allClasswork = (classworkState as? UiState.Success)?.data.orEmpty()
            val classLogs = allClasswork.filter { isClassLogEntry(it) }
            val progressCount = (progressState as? UiState.Success)?.data?.size ?: 0
            val todayLabel = remember {
                SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
            }

            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isStaff) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Button(
                            onClick = { showAddClassLogDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_class_log_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Class Log", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val nonLog = allClasswork.filter { !isClassLogEntry(it) }
                                val latestTopic = nonLog.firstOrNull()?.title ?: "${classroom.title} Session"
                                val latestCwHw = nonLog.firstOrNull { it.parsedType == ClassworkType.ASSIGNMENT }?.title
                                    ?: "Review class notes & practice exercises"
                                val notes = buildString {
                                    append("Auto-logged session for ${classroom.title}. ")
                                    append("Enrolled: ${classroom.enrolledEmails.size} students. ")
                                    append("Daily Progress entries recorded: $progressCount. ")
                                    if (classroom.liveSessionActive) append("Live session active.")
                                }
                                onAddClasswork(
                                    latestTopic,
                                    latestCwHw,
                                    ClassworkType.RESOURCE,
                                    "",
                                    todayLabel,
                                    notes,
                                    10L,
                                    "Class Log"
                                )
                                onFeedback("Auto-logged session for $todayLabel")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auto_log_session_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Log", maxLines = 1)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = classLogSearch,
                        onValueChange = { classLogSearch = it },
                        placeholder = { Text("Search topics, dates, CW/HW...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("class_log_search_input")
                    )
                    if (classLogs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val summary = classLogs.joinToString("\n\n") { log ->
                                    "[${log.dueDateLabel.ifBlank { "Session" }}] ${log.title}\n" +
                                        "CW/HW: ${log.description.ifBlank { "None" }}\n" +
                                        "Notes: ${log.lessonContent.ifBlank { "—" }}"
                                }
                                clipboardManager.setText(AnnotatedString(summary))
                                onFeedback("Copied ${classLogs.size} Class Log entries!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("copy_class_log_summary_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Class Log Summary", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (classworkState) {
                        is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        is UiState.Error -> Text(classworkState.message, color = RoseDanger, modifier = Modifier.align(Alignment.Center).padding(16.dp))
                        is UiState.Success -> {
                            val q = classLogSearch.trim()
                            val filteredLogs = if (q.isEmpty()) classLogs else {
                                classLogs.filter {
                                    it.title.contains(q, ignoreCase = true) ||
                                        it.description.contains(q, ignoreCase = true) ||
                                        it.lessonContent.contains(q, ignoreCase = true) ||
                                        it.dueDateLabel.contains(q, ignoreCase = true)
                                }
                            }
                            if (filteredLogs.isEmpty()) {
                                Text(
                                    text = if (isStaff) {
                                        "No Class Log entries yet. Tap Add Class Log or Auto-Log to record today's session."
                                    } else {
                                        "No Class Log entries recorded yet for this class."
                                    },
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
                                    items(filteredLogs, key = { "log_${it.id}" }) { log ->
                                        ClassLogCard(
                                            item = log,
                                            onCopy = {
                                                val txt = "[${log.dueDateLabel.ifBlank { "Session" }}] ${log.title}\nCW/HW: ${log.description}\nNotes: ${log.lessonContent}"
                                                clipboardManager.setText(AnnotatedString(txt))
                                                onFeedback("Copied log entry!")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Course Gradebook Sub-Tab (subTab == 4)
            val cwItems = (classworkState as? UiState.Success)?.data.orEmpty()
            val assessmentsList = (assessmentsState as? UiState.Success)?.data.orEmpty()
            val proctorList = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
            val gradebook = remember(classroom, cwItems, submissions, assessmentsList, proctorList) {
                buildCourseGradebook(
                    classroom = classroom,
                    classworkItems = cwItems,
                    submissions = submissions,
                    assessments = assessmentsList,
                    proctorSessions = proctorList
                )
            }
            CourseGradebookSection(
                classroom = classroom,
                gradebook = gradebook,
                isStaff = isStaff,
                identityUid = identityUid,
                identityEmail = identityEmail,
                onOpenGradeColumn = { col, stUid, stEmail ->
                    col.rawClasswork?.let { cw ->
                        gradingFocusStudentUid = stUid
                        gradingFocusStudentEmail = stEmail
                        gradingClassworkItem = cw
                    }
                },
                onOpenStudentReport = { row ->
                    selectedGradebookStudentRow = row
                },
                onOpenHowToGrade = {
                    showHowToGradeTutorial = true
                },
                onOpenWhatIfSimulator = { targetRow ->
                    whatIfTargetRow = targetRow
                },
                onCopySummary = {
                    val summary = formatGradebookSummary(classroom.title, gradebook)
                    clipboardManager.setText(AnnotatedString(summary))
                    onFeedback("Copied ${classroom.title} Gradebook summary!")
                },
                onCopyCsv = {
                    val csv = formatGradebookCsv(classroom.title, gradebook)
                    clipboardManager.setText(AnnotatedString(csv))
                    onFeedback("Copied ${classroom.title} Gradebook CSV spreadsheet!")
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }

    if (showAddClassLogDialog) {
        AddClassLogDialog(
            onDismiss = { showAddClassLogDialog = false },
            onConfirm = { dateLabel, topic, cwHwAssigned, notes ->
                onAddClasswork(
                    topic,
                    cwHwAssigned,
                    ClassworkType.RESOURCE,
                    "",
                    dateLabel,
                    notes,
                    10L,
                    "Class Log"
                )
                showAddClassLogDialog = false
            }
        )
    }

    if (showAddClassworkDialog) {
        AddClassworkDialog(
            initialType = defaultAddType,
            onDismiss = { showAddClassworkDialog = false },
            onConfirm = { title, desc, type, url, due, content, maxPts, category ->
                onAddClasswork(title, desc, type, url, due, content, maxPts, category)
                showAddClassworkDialog = false
            }
        )
    }

    if (showBaCwHwDialog) {
        BaCwHwSyncDialog(
            classroom = classroom,
            onDismiss = { showBaCwHwDialog = false },
            onSaveLink = { code, div ->
                onUpdateBaCourseLink(code, div)
            },
            onImportPack = { div, code ->
                onImportBaCwHwPack(div, code)
                showBaCwHwDialog = false
            },
            onFeedback = onFeedback
        )
    }

    readingLessonItem?.let { item ->
        val mySub = submissions.firstOrNull {
            it.classworkId == item.id &&
                matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)
        }
        LessonReaderDialog(
            item = item,
            alreadyCompleted = mySub != null,
            canComplete = !isStaff && !isParent,
            onDismiss = { readingLessonItem = null },
            onMarkCompleted = {
                onCompleteLesson(item)
                readingLessonItem = null
            },
            onOpenExternalUrl = { url ->
                openSafeExternalUri(uriHandler, url, onFeedback)
            }
        )
    }

    submittingAssignmentItem?.let { item ->
        val existing = submissions.firstOrNull {
            it.classworkId == item.id &&
                matchesStudentIdentity(it.studentUid, it.studentEmail, identityUid, identityEmail)
        }
        SubmitAssignmentDialog(
            item = item,
            existingSubmission = existing,
            onDismiss = { submittingAssignmentItem = null },
            onSubmit = { responseText, attachmentUrl ->
                onSubmitClasswork(item, responseText, attachmentUrl)
                submittingAssignmentItem = null
            }
        )
    }

    gradingClassworkItem?.let { item ->
        StudentSpeedGraderDialog(
            classroom = classroom,
            item = item,
            submissions = submissions,
            initialStudentUid = gradingFocusStudentUid,
            initialStudentEmail = gradingFocusStudentEmail,
            onDismiss = {
                gradingClassworkItem = null
                gradingFocusStudentUid = null
                gradingFocusStudentEmail = null
            },
            onSaveStudentGrade = { stUid, stName, stEmail, score, gradeTag, feedback ->
                onUpsertStudentGrade(item, stUid, stName, stEmail, score, gradeTag, feedback)
            },
            onBulkMarkMissing = { enrolledRoster ->
                onBulkMarkMissing(item, enrolledRoster, submissions)
            },
            onAwardBonusBucks = { stUid, stName, stEmail ->
                onAwardBucks(
                    stUid,
                    stName,
                    stEmail,
                    5L,
                    "BA CW/HW Bonus: ${item.title}"
                )
            },
            onOpenAttachmentUrl = { url ->
                openSafeExternalUri(uriHandler, url, onFeedback)
            },
            onOpenHowToGrade = { showHowToGradeTutorial = true }
        )
    }

    if (showHowToGradeTutorial) {
        HowToGradeTutorialDialog(
            onDismiss = { showHowToGradeTutorial = false },
            onOpenGradebook = { updateSubTab(4) }
        )
    }

    selectedGradebookStudentRow?.let { studentRow ->
        val cwItems = (classworkState as? UiState.Success)?.data.orEmpty()
        val assessmentsList = (assessmentsState as? UiState.Success)?.data.orEmpty()
        val proctorList = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
        val liveGradebook = remember(classroom, cwItems, submissions, assessmentsList, proctorList) {
            buildCourseGradebook(classroom, cwItems, submissions, assessmentsList, proctorList)
        }
        val freshRow = liveGradebook.rows.firstOrNull {
            matchesStudentIdentity(it.uid, it.email, studentRow.uid, studentRow.email)
        } ?: studentRow

        StudentGradeDetailReportDialog(
            classroomTitle = classroom.title,
            row = freshRow,
            columns = liveGradebook.columns,
            isStaff = isStaff,
            onDismiss = { selectedGradebookStudentRow = null },
            onCopyParentReport = {
                val report = formatStudentGradeReport(classroom.title, freshRow, liveGradebook.columns)
                clipboardManager.setText(AnnotatedString(report))
                onFeedback("Copied ${freshRow.name}'s Parent Grade Report!")
            },
            onGradeColumnForStudent = { col ->
                col.rawClasswork?.let { cw ->
                    selectedGradebookStudentRow = null
                    gradingFocusStudentUid = freshRow.uid
                    gradingFocusStudentEmail = freshRow.email
                    gradingClassworkItem = cw
                }
            },
            onOpenWhatIfCalculator = {
                selectedGradebookStudentRow = null
                whatIfTargetRow = freshRow
            }
        )
    }

    if (showStudyFlashcards) {
        val cwItems = (classworkState as? UiState.Success)?.data.orEmpty().filter { !isClassLogEntry(it) }
        StudyFlashcardsDialog(
            classroomTitle = classroom.title,
            classworkItems = cwItems,
            onDismiss = { showStudyFlashcards = false }
        )
    }

    whatIfTargetRow?.let { rowTarget ->
        val cwItems = (classworkState as? UiState.Success)?.data.orEmpty()
        val assessmentsList = (assessmentsState as? UiState.Success)?.data.orEmpty()
        val proctorList = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
        val liveGradebook = remember(classroom, cwItems, submissions, assessmentsList, proctorList) {
            buildCourseGradebook(classroom, cwItems, submissions, assessmentsList, proctorList)
        }
        val freshRow = liveGradebook.rows.firstOrNull {
            matchesStudentIdentity(it.uid, it.email, rowTarget.uid, rowTarget.email)
        } ?: rowTarget
        WhatIfGradeCalculatorDialog(
            classroomTitle = classroom.title,
            row = freshRow,
            columns = liveGradebook.columns,
            onDismiss = { whatIfTargetRow = null }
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
private fun LearningOverviewBanner(
    classroom: Classroom,
    isStaff: Boolean,
    totalItems: Int,
    completedItems: Int,
    pendingToGrade: Int,
    earnedPoints: Long,
    possiblePoints: Long
) {
    Surface(
        color = EmeraldContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isStaff) "Assignments & Curriculum" else "Your Learning & Grades",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                    Text(
                        text = if (isStaff) {
                            "$totalItems posted • $pendingToGrade awaiting grade"
                        } else if (possiblePoints > 0L) {
                            val pct = ((earnedPoints * 100L) / possiblePoints).toInt()
                            "$completedItems of $totalItems completed • Grade: $earnedPoints/$possiblePoints ($pct%)"
                        } else {
                            "$completedItems of $totalItems lessons & assignments completed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DivisionBadgeChip(division = classroom.parsedDivision)
                    if (classroom.baCourseCode.isNotBlank()) {
                        Surface(color = PureWhite, shape = RoundedCornerShape(50), border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))) {
                            Text(
                                text = "BA CW/HW ${classroom.baCourseCode}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            if (!isStaff && totalItems > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (completedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f) },
                    color = EmeraldPrimary,
                    trackColor = PureWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassworkCard(
    item: ClassworkItem,
    isStaff: Boolean,
    mySubmission: ClassworkSubmission?,
    totalSubmissions: Int,
    gradedSubmissions: Int,
    onOpenLesson: () -> Unit,
    onOpenSubmit: () -> Unit,
    onOpenGradebook: () -> Unit,
    onOpenLink: (String) -> Unit
) {
    val (icon, badgeColor, badgeText) = when (item.parsedType) {
        ClassworkType.LESSON_LINK -> Triple(Icons.Rounded.Link, SkyContainer, SkyInfo)
        ClassworkType.ASSIGNMENT -> Triple(Icons.AutoMirrored.Rounded.Assignment, EmeraldContainer, EmeraldDeep)
        ClassworkType.STUDY_MATERIAL -> Triple(Icons.AutoMirrored.Rounded.MenuBook, EmeraldContainer, EmeraldDeep)
        ClassworkType.RESOURCE -> Triple(Icons.Rounded.FolderCopy, EmeraldContainer, EmeraldDeep)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                val cwHwKind = inferCwHwKind(item)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (cwHwKind == "HW") IndigoContainer else SkyContainer
                ) {
                    Text(
                        text = cwHwKind,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (cwHwKind == "HW") IndigoAccent else SkyInfo,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (item.externalSource == "BA_CW_HW") {
                    Surface(shape = RoundedCornerShape(8.dp), color = SkyContainer) {
                        Text(
                            text = "BA CW/HW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SkyInfo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (item.parsedType == ClassworkType.ASSIGNMENT) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AmberContainer) {
                        Text(
                            text = "${item.maxPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (item.resourceCategory.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldContainer.copy(alpha = 0.6f)) {
                        Text(
                            text = item.resourceCategory,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (mySubmission != null && !isStaff) {
                    val statusLabel = when (mySubmission.parsedStatus) {
                        SubmissionStatus.GRADED -> "Graded: ${mySubmission.gradeScore ?: 0}/${item.maxPoints}"
                        SubmissionStatus.SUBMITTED -> "Submitted"
                        SubmissionStatus.COMPLETED -> "Completed"
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldContainer) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                    }
                } else if (!isStaff && item.parsedType == ClassworkType.ASSIGNMENT) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AmberContainer) {
                        Text(
                            text = "Missing",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (item.dueDateLabel.isNotBlank()) {
                Text(text = item.dueDateLabel, style = MaterialTheme.typography.labelSmall, color = Slate600)
            }
            if (item.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = item.description, style = MaterialTheme.typography.bodyMedium, color = Slate600)
            }
            if (item.lessonContent.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.lessonContent,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isStaff && mySubmission?.teacherFeedback?.isNotBlank() == true) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Teacher Feedback: ${mySubmission.teacherFeedback}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.parsedType == ClassworkType.ASSIGNMENT) {
                    if (isStaff) {
                        Button(
                            onClick = onOpenGradebook,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.height(48.dp).testTag("grade_submissions_button_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Grade, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SpeedGrader ($totalSubmissions • $gradedSubmissions Graded)")
                        }
                    } else {
                        Button(
                            onClick = onOpenSubmit,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.height(48.dp).testTag("assignment_submit_button_${item.id}")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (mySubmission == null) "Submit Assignment" else "View / Update Submission")
                        }
                    }
                } else {
                    Button(
                        onClick = onOpenLesson,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier.height(48.dp).testTag("open_lesson_button_${item.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (mySubmission != null && !isStaff) "Review Lesson" else "Open & Study Lesson")
                    }
                }

                if (item.resourceUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenLink(item.resourceUrl) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("External Link")
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonReaderDialog(
    item: ClassworkItem,
    alreadyCompleted: Boolean,
    canComplete: Boolean,
    onDismiss: () -> Unit,
    onMarkCompleted: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (item.description.isNotBlank()) {
                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = Slate600)
                }
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.lessonContent.ifBlank {
                            "Study this ${item.parsedType.label.lowercase()} carefully and apply the key principles before the next live session."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (item.resourceUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenExternalUrl(item.resourceUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Attached Resource")
                    }
                }
            }
        },
        confirmButton = {
            if (canComplete && !alreadyCompleted) {
                Button(
                    onClick = onMarkCompleted,
                    modifier = Modifier.testTag("complete_lesson_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Completed")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(if (alreadyCompleted) "Completed" else "Close")
                }
            }
        },
        dismissButton = {
            if (canComplete && !alreadyCompleted) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun SubmitAssignmentDialog(
    item: ClassworkItem,
    existingSubmission: ClassworkSubmission?,
    onDismiss: () -> Unit,
    onSubmit: (responseText: String, attachmentUrl: String) -> Unit
) {
    var responseText by remember { mutableStateOf(existingSubmission?.responseText.orEmpty()) }
    var attachmentUrl by remember { mutableStateOf(existingSubmission?.attachmentUrl.orEmpty()) }
    val alreadyGraded = existingSubmission?.parsedStatus == SubmissionStatus.GRADED

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit: ${item.title}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (item.lessonContent.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.lessonContent,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (alreadyGraded) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Graded: ${existingSubmission?.gradeScore ?: 0}/${item.maxPoints}\n${existingSubmission?.teacherFeedback.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = responseText,
                    onValueChange = { responseText = it },
                    label = { Text("Your Answer / Recitation Notes") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("assignment_response_input")
                )
                OutlinedTextField(
                    value = attachmentUrl,
                    onValueChange = { attachmentUrl = it },
                    label = { Text("Resource / Attachment Link (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(responseText, attachmentUrl) },
                enabled = responseText.trim().isNotEmpty() || attachmentUrl.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_submit_assignment_button")
            ) {
                Text(if (existingSubmission == null) "Submit" else "Resubmit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaCwHwSyncDialog(
    classroom: Classroom,
    onDismiss: () -> Unit,
    onSaveLink: (baCourseCode: String, division: CourseDivision) -> Unit,
    onImportPack: (division: CourseDivision, baCourseCode: String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var selectedDivision by remember {
        mutableStateOf(
            if (classroom.parsedDivision == CourseDivision.ALL) CourseDivision.MS else classroom.parsedDivision
        )
    }
    var baCourseCode by remember {
        mutableStateOf(
            classroom.baCourseCode.ifBlank {
                BaCwHwClient.generateCourseCode(selectedDivision, classroom.title)
            }
        )
    }

    val deepLink = BaCwHwClient.buildBaJoinDeepLink(
        classId = classroom.id,
        baCourseCode = baCourseCode
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("BA CW/HW Integration") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Bayaan Academy's built-in Classwork & Homework (BA CW/HW) hub. Assign an ES/MS/HS division, share the join link, or deploy ready-to-teach CW/HW packets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                Text("School Division", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CourseDivision.ES, CourseDivision.MS, CourseDivision.HS, CourseDivision.TAHFEEZ).forEach { div ->
                        FilterChip(
                            selected = selectedDivision == div,
                            onClick = { selectedDivision = div },
                            label = { Text(div.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = baCourseCode,
                    onValueChange = { baCourseCode = it.uppercase() },
                    label = { Text("BA CW/HW Course Code") },
                    placeholder = { Text("e.g., BA-MS-101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ba_course_code_input")
                )
                Button(
                    onClick = { onSaveLink(baCourseCode, selectedDivision) },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_ba_course_link_button")
                ) {
                    Text("Save Division & BA Code")
                }

                HorizontalDivider()

                Text(
                    text = "Live BA class Student Invite Link:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = deepLink,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(deepLink))
                        onFeedback("Copied Live BA class invite link!")
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy BA CW/HW Invite Link")
                }

                HorizontalDivider()

                Text(
                    text = "Deploy Ready-to-Teach BA CW/HW Pack:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { onImportPack(selectedDivision, baCourseCode) },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("import_ba_cwhw_pack_button")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add ${selectedDivision.shortLabel} Classwork & Homework Pack")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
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
    initialType: ClassworkType = ClassworkType.ASSIGNMENT,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, type: ClassworkType, url: String, due: String, lessonContent: String, maxPoints: Long, resourceCategory: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var lessonContent by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("Today") }
    var pointsText by remember { mutableStateOf("100") }
    var selectedType by remember { mutableStateOf(initialType) }
    var cwHwTag by remember { mutableStateOf("Auto") }
    var resourceCategory by remember { mutableStateOf("PDF Guide") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (selectedType == ClassworkType.RESOURCE) "Add to Resource Library" else "Post Classwork & Lesson") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassworkType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                if (selectedType != ClassworkType.RESOURCE) {
                    Text("CW / HW Tag", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Slate600)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Auto", "CW", "HW").forEach { tag ->
                            FilterChip(
                                selected = cwHwTag == tag,
                                onClick = { cwHwTag = tag },
                                label = {
                                    Text(
                                        when (tag) {
                                            "CW" -> "CW (Classwork)"
                                            "HW" -> "HW (Homework)"
                                            else -> "Auto"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
                if (selectedType == ClassworkType.RESOURCE) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PDF Guide", "Audio", "Worksheet", "Slides", "Video").forEach { cat ->
                            FilterChip(
                                selected = resourceCategory == cat,
                                onClick = { resourceCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_classwork_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Summary / Overview") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lessonContent,
                    onValueChange = { lessonContent = it },
                    label = { Text("Full Lesson Text / Notes") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("new_classwork_content_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Resource / Video URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Today", "Tomorrow", "Due Friday", "Next Monday").forEach { preset ->
                        FilterChip(
                            selected = due.equals(preset, ignoreCase = true),
                            onClick = { due = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Text(
                    text = "Live classes run Mon–Thu. Friday is kept available for optional async homework due dates.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = due,
                        onValueChange = { due = it },
                        label = { Text("Due / Schedule") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedType == ClassworkType.ASSIGNMENT) {
                        OutlinedTextField(
                            value = pointsText,
                            onValueChange = { pointsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Points") },
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = (pointsText.toLongOrNull() ?: 100L).coerceIn(1L, 1000L)
                    val finalDue = when {
                        selectedType == ClassworkType.RESOURCE || cwHwTag == "Auto" -> due.trim()
                        due.trim().startsWith(cwHwTag, ignoreCase = true) -> due.trim()
                        due.isBlank() -> cwHwTag
                        else -> "$cwHwTag • ${due.trim()}"
                    }
                    onConfirm(
                        title,
                        desc,
                        selectedType,
                        url,
                        finalDue,
                        lessonContent,
                        pts,
                        if (selectedType == ClassworkType.RESOURCE) resourceCategory else ""
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_post_classwork_button")
            ) { Text("Post") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ClassLogCard(
    item: ClassworkItem,
    onCopy: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = SkyContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = item.dueDateLabel.ifBlank { "Session Log" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SkyInfo,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.authorName.ifBlank { "Instructor" },
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Class Log", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (item.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AmberContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "CW/HW Assigned: ${item.description}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberWarning,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            if (item.lessonContent.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.lessonContent,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddClassLogDialog(
    onDismiss: () -> Unit,
    onConfirm: (dateLabel: String, topic: String, cwHwAssigned: String, notes: String) -> Unit
) {
    val defaultDate = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()) }
    var dateLabel by remember { mutableStateOf(defaultDate) }
    var topic by remember { mutableStateOf("") }
    var cwHwAssigned by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Class Log Entry") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(defaultDate, "Yesterday", "Monday Session", "Thursday Session").forEach { preset ->
                        FilterChip(
                            selected = dateLabel == preset,
                            onClick = { dateLabel = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Session Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic / Surah / Pages Covered") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("class_log_topic_input")
                )
                OutlinedTextField(
                    value = cwHwAssigned,
                    onValueChange = { cwHwAssigned = it },
                    label = { Text("CW / HW Assigned") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("class_log_cwhw_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Attendance & Teacher Notes") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("class_log_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        dateLabel.ifBlank { defaultDate },
                        topic.trim(),
                        cwHwAssigned.trim(),
                        notes.trim()
                    )
                },
                enabled = topic.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_class_log_button")
            ) { Text("Save Log") }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseGradebookSection(
    classroom: Classroom,
    gradebook: CourseGradebookData,
    isStaff: Boolean,
    identityUid: String,
    identityEmail: String,
    onOpenGradeColumn: (col: CourseGradebookColumn, studentUid: String?, studentEmail: String?) -> Unit,
    onOpenStudentReport: (CourseGradebookStudentRow) -> Unit,
    onOpenHowToGrade: () -> Unit,
    onOpenWhatIfSimulator: (CourseGradebookStudentRow) -> Unit,
    onCopySummary: () -> Unit,
    onCopyCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var rowFilter by remember { mutableStateOf("ALL") } // ALL, PENDING, MISSING, HONOR, SUPPORT

    val baseRows = remember(gradebook.rows, isStaff, identityUid, identityEmail) {
        if (isStaff) {
            gradebook.rows
        } else {
            gradebook.rows.filter { row ->
                matchesStudentIdentity(row.uid, row.email, identityUid, identityEmail)
            }
        }
    }

    val visibleRows = remember(baseRows, isStaff, searchQuery, rowFilter) {
        baseRows.filter { row ->
            if (!isStaff) return@filter true
            val matchesQuery = searchQuery.isBlank() ||
                row.name.contains(searchQuery, ignoreCase = true) ||
                row.email.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (rowFilter) {
                "PENDING" -> row.pendingReviewCount > 0
                "MISSING" -> row.missingCount > 0
                "HONOR" -> (row.overallPct ?: -1) >= 90
                "SUPPORT" -> (row.overallPct != null && row.overallPct < 70) || row.missingCount >= 2
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }
    val totalMissing = baseRows.sumOf { it.missingCount }
    val pendingColAndStudent = remember(gradebook) {
        for (col in gradebook.columns) {
            if (col.rawClasswork == null) continue
            for (row in gradebook.rows) {
                val cell = row.cells[col.id]
                if (cell?.status == "SUBMITTED") {
                    return@remember Triple(col, row.uid, row.email)
                }
            }
        }
        null
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.testTag("course_gradebook_list")
    ) {
        item {
            Surface(
                color = EmeraldContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = EmeraldDeep)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${classroom.title} Gradebook",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Unified BA CW/HW & Proctored Quizzes • ${gradebook.columns.size} graded item(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onOpenHowToGrade,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(40.dp).testTag("gradebook_how_to_grade_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "How to Grade Tutorial", tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("How to Grade", style = MaterialTheme.typography.labelMedium)
                        }
                        if (isStaff) {
                            OutlinedButton(
                                onClick = onCopySummary,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(40.dp).testTag("copy_gradebook_summary_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Gradebook Summary", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Summary", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onCopyCsv,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(40.dp).testTag("copy_gradebook_csv_button")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = "Copy Gradebook CSV", tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy CSV", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        val whatIfSeedRow = baseRows.firstOrNull()
                        if (whatIfSeedRow != null && gradebook.columns.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onOpenWhatIfSimulator(whatIfSeedRow) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(40.dp).testTag("gradebook_what_if_button")
                            ) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = "Open What-If Grade Simulator", tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("What-If", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(color = PureWhite, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(if (isStaff) "Class Avg" else "Overall", style = MaterialTheme.typography.labelSmall, color = Slate600)
                                val displayPct = if (isStaff) gradebook.classAveragePct else baseRows.firstOrNull()?.overallPct
                                Text(
                                    text = displayPct?.let { "$it%" } ?: "Pending",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                            }
                        }
                        Surface(color = PureWhite, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(if (isStaff) "Pending" else "Done", style = MaterialTheme.typography.labelSmall, color = Slate600)
                                val statVal = if (isStaff) gradebook.pendingReviewCount else (baseRows.firstOrNull()?.completedCount ?: 0)
                                Text(
                                    text = "$statVal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isStaff && statVal > 0) AmberWarning else EmeraldDeep
                                )
                            }
                        }
                        Surface(color = PureWhite, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Missing", style = MaterialTheme.typography.labelSmall, color = Slate600)
                                Text(
                                    text = "$totalMissing",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalMissing > 0) RoseDanger else EmeraldPrimary
                                )
                            }
                        }
                    }

                    if (isStaff && gradebook.gradeDistribution.values.any { it > 0 }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("A", "B", "C", "D", "F").forEach { ltr ->
                                val count = gradebook.gradeDistribution[ltr] ?: 0
                                Surface(
                                    color = PureWhite,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    ) {
                                        Text(ltr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                                        Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isStaff && pendingColAndStudent != null) {
            item {
                val (pendingCol, pendingUid, pendingEmail) = pendingColAndStudent
                Surface(
                    color = AmberContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gradebook.pendingReviewCount} submission(s) awaiting grading",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                            Text(
                                text = "Next up: ${pendingCol.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onOpenGradeColumn(pendingCol, pendingUid, pendingEmail) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.height(42.dp).testTag("gradebook_grade_next_button")
                        ) {
                            Text("Grade Next →", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (isStaff && gradebook.columns.any { it.rawClasswork?.parsedType == ClassworkType.ASSIGNMENT }) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Open SpeedGrader by Assignment",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate600
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            gradebook.columns.filter { it.rawClasswork?.parsedType == ClassworkType.ASSIGNMENT },
                            key = { "qcol_${it.id}" }
                        ) { col ->
                            val avg = gradebook.columnAverages[col.id]
                            OutlinedButton(
                                onClick = { onOpenGradeColumn(col, null, null) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(44.dp).testTag("gradebook_grade_col_${col.id}")
                            ) {
                                Icon(Icons.Rounded.Grade, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${col.title.take(22)}${avg?.let { " ($it%)" } ?: ""}",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isStaff && baseRows.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text("Search students by name or email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("gradebook_student_search")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filters = listOf(
                            "ALL" to "All (${baseRows.size})",
                            "PENDING" to "Needs Grading (${baseRows.count { it.pendingReviewCount > 0 }})",
                            "MISSING" to "Has Missing (${baseRows.count { it.missingCount > 0 }})",
                            "HONOR" to "Honor Roll 90%+ (${gradebook.honorRollCount})",
                            "SUPPORT" to "Needs Support (${gradebook.needsSupportCount})"
                        )
                        items(filters, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = rowFilter == key,
                                onClick = { rowFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("gradebook_filter_$key")
                            )
                        }
                    }
                }
            }
        }

        if (visibleRows.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isStaff && baseRows.isNotEmpty()) {
                            "No students match the current filter or search."
                        } else if (isStaff) {
                            "Enroll students in Roster or post assignments to populate this course gradebook."
                        } else {
                            "No graded assignments or quizzes recorded yet for this account."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate600,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(visibleRows, key = { "gb_row_${it.uid}_${it.email}" }) { row ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("gradebook_student_card_${row.uid}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenStudentReport(row) }
                                .testTag("gradebook_student_header_${row.uid}")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (row.email.isNotBlank()) {
                                    Text("${row.email} • Tap for full report", style = MaterialTheme.typography.bodySmall, color = Slate600)
                                }
                            }
                            Surface(
                                color = if ((row.overallPct ?: 100) >= 75) EmeraldContainer else AmberContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = row.overallPct?.let { "$it% (${row.letterGrade})" } ?: "Pending",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if ((row.overallPct ?: 100) >= 75) EmeraldDeep else AmberWarning,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(color = SkyContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Done: ${row.completedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkyInfo,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                color = if (row.missingCount > 0) RoseContainer else EmeraldContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Missing: ${row.missingCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (row.missingCount > 0) RoseDanger else EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (row.pendingReviewCount > 0) {
                                Surface(color = AmberContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "Pending: ${row.pendingReviewCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberWarning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (row.possiblePoints > 0L) {
                                Surface(color = EmeraldContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "${row.earnedPoints}/${row.possiblePoints} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (gradebook.columns.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            gradebook.columns.forEach { col ->
                                val cell = row.cells[col.id]
                                if (cell != null) {
                                    val canTapToGrade = isStaff && col.rawClasswork != null
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (canTapToGrade) 0.28f else 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (canTapToGrade) {
                                                    Modifier.clickable { onOpenGradeColumn(col, row.uid, row.email) }
                                                } else Modifier
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        ) {
                                            Surface(
                                                color = if (col.kind == "QUIZ") IndigoContainer else SkyContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = col.cwHwKind,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (col.kind == "QUIZ") IndigoAccent else SkyInfo,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = col.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (cell.cleanFeedback.isNotBlank() && col.kind == "CW") {
                                                    Text(
                                                        text = cell.cleanFeedback,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Slate600,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            val statusLabel = when {
                                                cell.status == "EXCUSED" -> "Excused"
                                                cell.score != null -> "${cell.score}/${cell.maxPoints} (${cell.pct ?: 0}%)${if (cell.status == "LATE") " • Late" else ""}"
                                                cell.status == "SUBMITTED" -> "Turned In"
                                                cell.status == "COMPLETED" -> "Done"
                                                cell.status == "MISSING" -> "Missing"
                                                else -> "—"
                                            }
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    cell.status == "EXCUSED" -> IndigoAccent
                                                    cell.status == "LATE" -> AmberWarning
                                                    cell.score != null -> EmeraldDeep
                                                    cell.status == "MISSING" -> RoseDanger
                                                    cell.status == "SUBMITTED" -> SkyInfo
                                                    else -> Slate600
                                                }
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
    }
}

