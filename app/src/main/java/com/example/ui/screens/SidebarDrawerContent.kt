package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelType
import com.example.data.model.Classroom
import com.example.data.model.CourseDivision
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.DivisionBadgeChip
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SidebarDrawerContent(
    profile: UserProfile,
    classrooms: List<Classroom>,
    selectedClassId: String?,
    selectedDivisionFilter: CourseDivision,
    showAllCoursesView: Boolean,
    showBucksCenter: Boolean,
    bayaanBucksBalance: Long,
    isDemoMode: Boolean,
    onSelectClass: (String) -> Unit,
    onSelectDivisionFilter: (CourseDivision) -> Unit,
    onOpenAllCourses: () -> Unit,
    onOpenBucksCenter: () -> Unit,
    onJoinLiveForClass: (String) -> Unit,
    onCreateMultipleCourses: (courses: List<Triple<String, String, CourseDivision>>, studentEmailsRaw: String) -> Unit,
    onImportStarterPack: (division: CourseDivision, studentEmailsRaw: String) -> Unit,
    onJoinFromBaCode: (String) -> Unit,
    onSwitchDemoRole: ((UserRole) -> Unit)?,
    onSignOut: () -> Unit,
    showAiTutor: Boolean = false,
    showQuestGame: Boolean = false,
    showMapsExplorer: Boolean = false,
    onOpenAiTutor: () -> Unit = {},
    onOpenLiveVoice: () -> Unit = {},
    onOpenQuestGame: () -> Unit = {},
    onOpenMapsExplorer: () -> Unit = {},
    onOpenManageAccount: () -> Unit = {},
    onOpenMeetings: () -> Unit = {},
    showLiveSection: Boolean = false,
    onOpenLiveSection: () -> Unit = {},
    showDevBetaLab: Boolean = false,
    onOpenDevBetaLab: () -> Unit = {},
    onOpenHelpDesk: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinBaDialog by remember { mutableStateOf(false) }

    val allClassItems = classrooms.filter { it.parsedChannelType == ChannelType.CLASS }
    val classItems = if (selectedDivisionFilter == CourseDivision.ALL) {
        allClassItems
    } else {
        allClassItems.filter { it.parsedDivision == selectedDivisionFilter }
    }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bayaan_logo),
                        contentDescription = "Bayaan Academy Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live BA class",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Bayaan Academy",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.brand_credit),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
                    RoleBadgeChip(role = profile.parsedRole, isOwner = profile.isAcademyOwner())
                }
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenManageAccount,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sidebar_manage_account_button")
                ) {
                    Text(
                        text = "Manage Account & Themes",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bayaan Bucks Center Quick Button (Students hold wallets; Staff award & manage)
        if (profile.parsedRole != UserRole.PARENT) {
            Surface(
                onClick = onOpenBucksCenter,
                color = if (showBucksCenter) AmberWarning.copy(alpha = 0.18f) else AmberContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_bucks_center_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberWarning)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (profile.hasStaffControl) "Award Student Bucks" else "Bayaan Bucks Center",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Text(
                            text = if (profile.hasStaffControl) "Award & manage student rewards" else "Balance: $bayaanBucksBalance BB • Donate & Shop",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // + Create Courses & Invite Students for Staff and Academy Owners
        if (profile.hasStaffControl) {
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
            onClick = { showJoinBaDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("join_ba_code_sidebar_button")
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Join via BA Code / Link", maxLines = 1)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenMeetings,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sidebar_meetings_button")
        ) {
            Icon(Icons.Rounded.Videocam, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (profile.hasStaffControl) "Parent & Staff Meetings" else "Live Meetings",
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Interactive Studio: Gemini AI, Live Voice, 2D Arcade Game & Google Maps
        Text(
            text = "BAYAAN AI, GAME & MAPS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate600,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
        NavigationDrawerItem(
            label = { Text("Bayaan AI & Search", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
            selected = showAiTutor,
            onClick = onOpenAiTutor,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier.padding(vertical = 4.dp).testTag("sidebar_ai_tutor_button")
        )
        NavigationDrawerItem(
            label = { Text("Gemini Live Voice", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
            selected = false,
            onClick = onOpenLiveVoice,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier.padding(vertical = 4.dp).testTag("sidebar_live_voice_button")
        )
        NavigationDrawerItem(
            label = { Text("Noor Quest Game", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null) },
            selected = showQuestGame,
            onClick = onOpenQuestGame,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier.padding(vertical = 4.dp).testTag("sidebar_quest_game_button")
        )
        NavigationDrawerItem(
            label = { Text("Campus & World Map", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.Map, contentDescription = null) },
            selected = showMapsExplorer,
            onClick = onOpenMapsExplorer,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier.padding(vertical = 4.dp).testTag("sidebar_maps_button")
        )
        NavigationDrawerItem(
            label = { Text("Dev & Beta Lab", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.Science, contentDescription = null) },
            selected = showDevBetaLab,
            onClick = onOpenDevBetaLab,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier.padding(vertical = 4.dp).testTag("sidebar_dev_beta_button")
        )
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        // ES / MS / HS / Tahfeez Division Filter Chips
        Text(
            text = "DIVISIONS (ES / MS / HS / TAHFEEZ)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate600,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            CourseDivision.entries.forEach { div ->
                FilterChip(
                    selected = selectedDivisionFilter == div,
                    onClick = { onSelectDivisionFilter(div) },
                    label = { Text(div.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("sidebar_division_${div.code}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Classes Section
        Text(
            text = "CLASSES (${classItems.size})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate600,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        val anyStudioOverlay = showBucksCenter || showAiTutor || showQuestGame || showMapsExplorer || showLiveSection || showDevBetaLab
        val liveActiveCount = classrooms.count { it.liveSessionActive }

        NavigationDrawerItem(
            label = {
                Text(
                    text = if (liveActiveCount > 0) "Live Hub ($liveActiveCount Live)" else "Live Hub & Transcripts",
                    fontWeight = FontWeight.SemiBold
                )
            },
            icon = { Icon(Icons.Rounded.Videocam, contentDescription = null, tint = if (liveActiveCount > 0) EmeraldPrimary else Slate600) },
            selected = showLiveSection,
            onClick = onOpenLiveSection,
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = EmeraldContainer.copy(alpha = 0.6f),
                selectedIconColor = EmeraldDeep,
                selectedTextColor = EmeraldDeep
            ),
            modifier = Modifier
                .padding(vertical = 2.dp)
                .testTag("sidebar_live_section_button")
        )

        NavigationDrawerItem(
            label = { Text("All Courses (${allClassItems.size})", fontWeight = FontWeight.SemiBold) },
            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
            selected = showAllCoursesView && !anyStudioOverlay,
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
                } else if (selectedDivisionFilter != CourseDivision.ALL) {
                    "No ${selectedDivisionFilter.shortLabel} courses in this filter."
                } else {
                    "No courses yet."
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
                                DivisionBadgeChip(division = classroom.parsedDivision, modifier = Modifier.padding(start = 4.dp))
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
                        selected = !showAllCoursesView && !anyStudioOverlay && classroom.id == selectedClassId,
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

        if (channelItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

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
                    selected = !showAllCoursesView && !anyStudioOverlay && channel.id == selectedClassId,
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
                    UserRole.primaryRoles.take(2).forEach { r ->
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
                    UserRole.primaryRoles.drop(2).forEach { r ->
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
            onClick = onOpenHelpDesk,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sidebar_help_desk_button")
        ) {
            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = EmeraldPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Help Desk & Contact BA")
        }
        Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.brand_credit),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Slate600,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showCreateDialog) {
        CreateMultipleCoursesDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { courses, studentEmailsRaw ->
                onCreateMultipleCourses(courses, studentEmailsRaw)
                showCreateDialog = false
            },
            onImportStarterPack = { division, studentEmailsRaw ->
                onImportStarterPack(division, studentEmailsRaw)
                showCreateDialog = false
            }
        )
    }

    if (showJoinBaDialog) {
        JoinBaCodeDialog(
            onDismiss = { showJoinBaDialog = false },
            onJoin = { rawInput ->
                onJoinFromBaCode(rawInput)
                showJoinBaDialog = false
            }
        )
    }
}

@Composable
private fun JoinBaCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join via BA CW/HW Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a BA CW/HW Course Code (e.g., BA-MS-101), Class ID, or livebaclass://join invite link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("BA Course Code / Join Link") },
                    placeholder = { Text("BA-MS-101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sidebar_ba_join_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(input) },
                enabled = input.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_ba_join_button")
            ) {
                Text("Join Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateMultipleCoursesDialog(
    onDismiss: () -> Unit,
    onCreate: (courses: List<Triple<String, String, CourseDivision>>, studentEmailsRaw: String) -> Unit,
    onImportStarterPack: (division: CourseDivision, studentEmailsRaw: String) -> Unit
) {
    val courseRows = remember { mutableStateListOf(Triple("", "", CourseDivision.MS)) }
    var studentEmailsRaw by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Bayaan Courses (ES / MS / HS / Tahfeez)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Create Elementary (ES), Middle School (MS), High School (HS), or Tahfeez (Hifz) courses and invite student emails so classes appear automatically on sign-in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )

                // Quick Starter Pack Bar
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "1-Tap Division Starter Courses",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(CourseDivision.ES, CourseDivision.MS, CourseDivision.HS, CourseDivision.TAHFEEZ, CourseDivision.ALL).forEach { div ->
                                OutlinedButton(
                                    onClick = { onImportStarterPack(div, studentEmailsRaw) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("starter_pack_${div.code}")
                                ) {
                                    Text(if (div == CourseDivision.ALL) "All Divisions" else "+ ${div.shortLabel} Pack", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                courseRows.forEachIndexed { idx, row ->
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(CourseDivision.ES, CourseDivision.MS, CourseDivision.HS, CourseDivision.TAHFEEZ).forEach { div ->
                                    FilterChip(
                                        selected = row.third == div,
                                        onClick = { courseRows[idx] = Triple(row.first, row.second, div) },
                                        label = { Text(div.shortLabel) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = row.first,
                                onValueChange = { courseRows[idx] = Triple(it, row.second, row.third) },
                                label = { Text("Course Name") },
                                placeholder = { Text("e.g., Hifz Intensive") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("new_class_title_input_$idx")
                            )
                            OutlinedTextField(
                                value = row.second,
                                onValueChange = { courseRows[idx] = Triple(row.first, it, row.third) },
                                label = { Text("Description (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (courseRows.size < 6) {
                    TextButton(
                        onClick = { courseRows.add(Triple("", "", CourseDivision.MS)) },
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
