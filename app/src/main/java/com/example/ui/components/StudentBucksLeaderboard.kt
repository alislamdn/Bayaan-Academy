package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BayaanBucksTx
import com.example.data.model.BucksTxType
import com.example.data.model.ChannelType
import com.example.data.model.Classroom
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600

data class StudentLeaderboardEntry(
    val key: String,
    val displayName: String,
    val email: String,
    val totalEarned: Long,
    val awardCount: Int,
    val rank: Int,
    val isCurrentUser: Boolean
)

data class StudentLeaderboardSummary(
    val entries: List<StudentLeaderboardEntry>,
    val currentUserEntry: StudentLeaderboardEntry?,
    val leaderEarned: Long,
    val totalCohortEarned: Long
)

fun isAuthenticatedStudentSession(
    profile: UserProfile?,
    isAuthenticatedSession: Boolean,
    isDemoMode: Boolean
): Boolean {
    if (profile == null) return false
    if (!isAuthenticatedSession || isDemoMode) return false
    if (profile.parsedRole != UserRole.STUDENT) return false
    return profile.uid.isNotBlank() && profile.email.isNotBlank()
}

fun computeStudentEarnedLeaderboard(
    transactions: List<BayaanBucksTx>,
    classrooms: List<Classroom>,
    currentProfile: UserProfile,
    maxEntries: Int = 5
): StudentLeaderboardSummary {
    data class MutableEarner(
        val key: String,
        var displayName: String,
        var email: String,
        var totalEarned: Long = 0L,
        var awardCount: Int = 0,
        var isCurrentUser: Boolean = false
    )

    val currentUid = currentProfile.uid.trim()
    val currentEmail = currentProfile.email.trim().lowercase()

    val staffEmails = mutableSetOf<String>()
    val staffUids = mutableSetOf<String>()
    classrooms.forEach { cls ->
        if (cls.ownerId.isNotBlank()) staffUids += cls.ownerId.trim()
        cls.staffUids.forEach { if (it.isNotBlank()) staffUids += it.trim() }
    }
    transactions.forEach { tx ->
        if (tx.parsedType == BucksTxType.AWARD) {
            if (tx.fromEmail.isNotBlank()) staffEmails += tx.fromEmail.trim().lowercase()
            if (tx.fromUid.isNotBlank()) staffUids += tx.fromUid.trim()
        }
    }

    val earners = linkedMapOf<String, MutableEarner>()

    fun ensureEarner(
        rawUid: String,
        rawEmail: String,
        rawName: String
    ): MutableEarner? {
        val cleanEmail = rawEmail.trim().lowercase()
        val cleanUid = rawUid.trim()
        if (cleanEmail.isBlank() && cleanUid.isBlank()) return null
        if (cleanEmail.isNotBlank() && cleanEmail in staffEmails && cleanEmail != currentEmail) return null
        if (cleanUid.isNotBlank() && cleanUid in staffUids && cleanUid != currentUid) return null

        val key = cleanEmail.ifBlank { "uid:$cleanUid" }
        val isSelf = (currentEmail.isNotBlank() && cleanEmail == currentEmail) ||
            (currentUid.isNotBlank() && cleanUid == currentUid)
        val fallbackName = cleanEmail.substringBefore("@").ifBlank { "Student" }
        val preferredName = rawName.trim().ifBlank { fallbackName }

        val existing = earners[key]
        if (existing != null) {
            if (existing.displayName == existing.email.substringBefore("@") && preferredName.isNotBlank()) {
                existing.displayName = preferredName
            }
            if (existing.email.isBlank() && cleanEmail.isNotBlank()) {
                existing.email = cleanEmail
            }
            if (isSelf) existing.isCurrentUser = true
            return existing
        }

        val created = MutableEarner(
            key = key,
            displayName = preferredName,
            email = cleanEmail,
            isCurrentUser = isSelf
        )
        earners[key] = created
        return created
    }

    // Seed enrolled students from active classrooms
    classrooms
        .filter { it.parsedChannelType == ChannelType.CLASS }
        .forEach { cls ->
            cls.enrolledEmails.forEach { enrolled ->
                ensureEarner(rawUid = "", rawEmail = enrolled, rawName = "")
            }
        }

    // Always include the authenticated student viewing the dashboard
    ensureEarner(
        rawUid = currentProfile.uid,
        rawEmail = currentProfile.email,
        rawName = currentProfile.name
    )

    // Sum total Bayaan Bucks EARNED (AWARD + DONATE received). Redemptions/spending never reduce total earned.
    transactions.forEach { tx ->
        val amount = tx.amount
        if (amount <= 0L) return@forEach
        when (tx.parsedType) {
            BucksTxType.AWARD, BucksTxType.DONATE -> {
                val earner = ensureEarner(
                    rawUid = tx.toUid,
                    rawEmail = tx.toEmail,
                    rawName = tx.toName
                )
                if (earner != null) {
                    earner.totalEarned += amount
                    earner.awardCount += 1
                }
            }
            BucksTxType.REDEEM -> Unit
        }
    }

    val sorted = earners.values
        .sortedWith(
            compareByDescending<MutableEarner> { it.totalEarned }
                .thenByDescending { it.awardCount }
                .thenBy { it.displayName.lowercase() }
        )
        .mapIndexed { idx, row ->
            StudentLeaderboardEntry(
                key = row.key,
                displayName = row.displayName,
                email = row.email,
                totalEarned = row.totalEarned,
                awardCount = row.awardCount,
                rank = idx + 1,
                isCurrentUser = row.isCurrentUser
            )
        }

    val leaderEarned = sorted.firstOrNull()?.totalEarned ?: 0L
    val totalCohortEarned = sorted.sumOf { it.totalEarned }
    val currentUserEntry = sorted.firstOrNull { it.isCurrentUser }

    return StudentLeaderboardSummary(
        entries = sorted.take(maxEntries.coerceAtLeast(1)),
        currentUserEntry = currentUserEntry,
        leaderEarned = leaderEarned,
        totalCohortEarned = totalCohortEarned
    )
}

@Composable
fun StudentBucksLeaderboardCard(
    profile: UserProfile?,
    isAuthenticatedSession: Boolean,
    isDemoMode: Boolean,
    transactions: List<BayaanBucksTx>,
    classrooms: List<Classroom>,
    onOpenBucksCenter: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Hard visibility gate: ONLY authenticated students may see this component.
    if (!isAuthenticatedStudentSession(profile, isAuthenticatedSession, isDemoMode) || profile == null) {
        return
    }

    val summary = remember(transactions, classrooms, profile.uid, profile.email, profile.name) {
        computeStudentEarnedLeaderboard(
            transactions = transactions,
            classrooms = classrooms,
            currentProfile = profile,
            maxEntries = 5
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_dashboard_leaderboard")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Warm gold-emerald gradient header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                AmberContainer.copy(alpha = 0.72f),
                                EmeraldContainer.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = AmberWarning.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Bayaan Bucks Leaderboard",
                                tint = AmberWarning,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Top Students Leaderboard",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Authenticated Students Only",
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Verified",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Ranked by total Bayaan Bucks earned",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onOpenBucksCenter != null) {
                        TextButton(
                            onClick = onOpenBucksCenter,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("leaderboard_open_bucks_button")
                        ) {
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                // Current student rank & cohort metrics strip
                summary.currentUserEntry?.let { me ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Your Rank: #${me.rank}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    text = "${me.totalEarned} BB earned",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AmberWarning
                                )
                            }
                        }
                    }
                }

                if (summary.totalCohortEarned <= 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leaderboard_empty_state")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "No Bayaan Bucks earned yet",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Complete BA CW/HW, recite with Tajweed, and earn awards from your teachers to climb the leaderboard.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                        }
                    }
                } else {
                    summary.entries.forEach { entry ->
                        LeaderboardRankRow(
                            entry = entry,
                            leaderEarned = summary.leaderEarned
                        )
                    }

                    val me = summary.currentUserEntry
                    if (me != null && summary.entries.none { it.key == me.key }) {
                        Text(
                            text = "Your Position",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate600,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        LeaderboardRankRow(
                            entry = me,
                            leaderEarned = summary.leaderEarned
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRankRow(
    entry: StudentLeaderboardEntry,
    leaderEarned: Long
) {
    val (badgeBg, badgeFg) = when (entry.rank) {
        1 -> AmberContainer to AmberWarning
        2 -> EmeraldContainer to EmeraldDeep
        3 -> SkyContainer to SkyInfo
        else -> MaterialTheme.colorScheme.surfaceVariant to Slate600
    }
    val rowBg = if (entry.isCurrentUser) {
        EmeraldContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    }
    val rowBorder = if (entry.isCurrentUser) {
        BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
    } else if (entry.rank == 1) {
        BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
    val progress = if (leaderEarned > 0L) {
        (entry.totalEarned.toFloat() / leaderEarned.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        border = rowBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_rank_row_${entry.rank}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Surface(
                color = badgeBg,
                shape = CircleShape,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${entry.rank}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (entry.isCurrentUser) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.isCurrentUser) {
                        Surface(
                            color = EmeraldPrimary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "You",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (entry.awardCount > 0) {
                        Text(
                            text = "${entry.awardCount} ${if (entry.awardCount == 1) "award" else "awards"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (entry.rank == 1) AmberWarning else EmeraldPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                color = if (entry.rank == 1) AmberContainer else EmeraldContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "${entry.totalEarned} BB",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (entry.rank == 1) AmberWarning else EmeraldDeep,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}
