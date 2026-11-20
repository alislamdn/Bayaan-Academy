package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BayaanBucksTx
import com.example.data.model.BucksRewardItem
import com.example.data.model.BucksTxType
import com.example.data.model.ChannelType
import com.example.data.model.Classroom
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BayaanBucksCenterScreen(
    profile: UserProfile,
    classrooms: List<Classroom>,
    selectedClassroom: Classroom?,
    transactions: List<BayaanBucksTx>,
    currentBalance: Long,
    isMutating: Boolean,
    onAwardBucks: (classroom: Classroom, toUid: String, toName: String, toEmail: String, amount: Long, reason: String) -> Unit,
    onAwardWholeClass: (classroom: Classroom, amount: Long, reason: String) -> Unit,
    onDonateBucks: (classroom: Classroom, toUid: String, toName: String, toEmail: String, amount: Long, reason: String) -> Unit,
    onRedeemReward: (classroom: Classroom, rewardTitle: String, cost: Long) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val isStaff = profile.parsedRole.isStaff
    val classList = remember(classrooms) { classrooms.filter { it.parsedChannelType == ChannelType.CLASS } }
    var targetClassId by remember(selectedClassroom?.id, classList) {
        mutableStateOf(
            selectedClassroom?.id?.takeIf { id -> classList.any { it.id == id } }
                ?: classList.firstOrNull()?.id
                ?: classrooms.firstOrNull()?.id
                ?: ""
        )
    }
    val targetClass = classrooms.firstOrNull { it.id == targetClassId } ?: selectedClassroom ?: classrooms.firstOrNull()

    // Award / Donate form states
    var selectedRecipientEmail by remember(targetClass?.id) {
        mutableStateOf(
            targetClass?.enrolledEmails?.firstOrNull { !it.equals(profile.email, ignoreCase = true) }
                ?: targetClass?.enrolledEmails?.firstOrNull().orEmpty()
        )
    }
    var awardWholeClass by remember { mutableStateOf(false) }
    var customPeerEmail by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("10") }
    var reasonText by remember { mutableStateOf("") }
    var activeSection by remember { mutableIntStateOf(0) } // 0=Actions & Shop, 1=Leaderboard, 2=History

    // Build leaderboard from transactions
    val leaderboard = remember(transactions) {
        val scores = linkedMapOf<String, Pair<String, Long>>()
        transactions.forEach { tx ->
            if (tx.parsedType == BucksTxType.AWARD && tx.toEmail.isNotBlank()) {
                val key = tx.toEmail.lowercase()
                val label = tx.toName.ifBlank { key.substringBefore("@") }
                val prev = scores[key]?.second ?: 0L
                scores[key] = label to (prev + tx.amount)
            } else if (tx.parsedType == BucksTxType.DONATE && tx.toEmail.isNotBlank()) {
                val key = tx.toEmail.lowercase()
                val label = tx.toName.ifBlank { key.substringBefore("@") }
                val prev = scores[key]?.second ?: 0L
                scores[key] = label to (prev + tx.amount)
            }
        }
        scores.entries.map { Triple(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.third }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("bucks_close_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to classroom")
                    }
                },
                title = {
                    Column {
                        Text("Bayaan Bucks Center", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("Earn, donate to classmates & redeem rewards", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Balance Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(EmeraldDeep, EmeraldDark, EmeraldPrimary))
                        )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberContainer, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isStaff) "STAFF REWARDS TREASURY" else "YOUR BAYAAN BUCKS WALLET",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isStaff) "Award & Inspire Excellence" else "$currentBalance Bayaan Bucks",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isStaff) {
                                "Reward students for memorization, Tajweed, Adab & BA CW/HW effort."
                            } else {
                                "Earn Bucks from teachers, donate to classmates, or redeem BA CW/HW perks."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Section Selector Chips
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        leadingIcon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isStaff) "Award & Shop" else "Donate & Shop") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                    FilterChip(
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Leaderboard") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                    FilterChip(
                        selected = activeSection == 2,
                        onClick = { activeSection = 2 },
                        label = { Text("Ledger (${transactions.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                }
            }

            if (activeSection == 0) {
                // Class selector if user has classes
                if (classList.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Select Course Context", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    classList.forEach { cls ->
                                        FilterChip(
                                            selected = targetClass?.id == cls.id,
                                            onClick = { targetClassId = cls.id },
                                            label = { Text(cls.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Staff Award Card OR Student Donate Card
                if (targetClass != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isStaff) Icons.Rounded.MonetizationOn else Icons.Rounded.VolunteerActivism,
                                        contentDescription = null,
                                        tint = EmeraldPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isStaff) "Award Bayaan Bucks" else "Donate Bayaan Bucks to a Classmate",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isStaff) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = !awardWholeClass,
                                            onClick = { awardWholeClass = false },
                                            label = { Text("Single Student") }
                                        )
                                        FilterChip(
                                            selected = awardWholeClass,
                                            onClick = { awardWholeClass = true },
                                            label = { Text("Whole Class (${targetClass.enrolledEmails.size})") }
                                        )
                                    }
                                }

                                if (!isStaff || !awardWholeClass) {
                                    val candidateEmails = targetClass.enrolledEmails.filter { email ->
                                        isStaff || !email.equals(profile.email, ignoreCase = true)
                                    }
                                    if (candidateEmails.isNotEmpty()) {
                                        Text("Select Recipient", style = MaterialTheme.typography.labelMedium, color = Slate600)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            candidateEmails.forEach { email ->
                                                FilterChip(
                                                    selected = selectedRecipientEmail == email && customPeerEmail.isBlank(),
                                                    onClick = {
                                                        selectedRecipientEmail = email
                                                        customPeerEmail = ""
                                                    },
                                                    label = { Text(email.substringBefore("@")) }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customPeerEmail,
                                        onValueChange = { customPeerEmail = it },
                                        label = { Text("Or enter student email directly") },
                                        placeholder = { Text("classmate@school.edu") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("bucks_recipient_email_input")
                                    )
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(5L, 10L, 25L, 50L).forEach { preset ->
                                        FilterChip(
                                            selected = amountText == preset.toString(),
                                            onClick = { amountText = preset.toString() },
                                            label = { Text("+$preset BB") }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Amount (Bayaan Bucks)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bucks_amount_input")
                                )
                                OutlinedTextField(
                                    value = reasonText,
                                    onValueChange = { reasonText = it },
                                    label = { Text(if (isStaff) "Reason (e.g., Great Tajweed recitation)" else "Kind note to classmate") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bucks_reason_input")
                                )

                                val parsedAmt = amountText.toLongOrNull() ?: 0L
                                val resolvedEmail = customPeerEmail.trim().ifBlank { selectedRecipientEmail }.lowercase()
                                val canSubmit = !isMutating && parsedAmt > 0L && (
                                    (isStaff && awardWholeClass && targetClass.enrolledEmails.isNotEmpty()) ||
                                        (resolvedEmail.contains("@") && (isStaff || parsedAmt <= currentBalance))
                                    )

                                Button(
                                    onClick = {
                                        if (isStaff && awardWholeClass) {
                                            onAwardWholeClass(targetClass, parsedAmt, reasonText)
                                        } else {
                                            val idx = targetClass.enrolledEmails.indexOfFirst { it.equals(resolvedEmail, ignoreCase = true) }
                                            val uid = targetClass.studentUids.getOrNull(idx).orEmpty()
                                            val name = resolvedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                                            if (isStaff) {
                                                onAwardBucks(targetClass, uid, name, resolvedEmail, parsedAmt, reasonText.ifBlank { "Class achievement" })
                                            } else {
                                                onDonateBucks(targetClass, uid, name, resolvedEmail, parsedAmt, reasonText.ifBlank { "Gift from ${profile.name}" })
                                            }
                                        }
                                        reasonText = ""
                                    },
                                    enabled = canSubmit,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bucks_submit_action_button")
                                ) {
                                    Text(
                                        text = when {
                                            isStaff && awardWholeClass -> "Award +$parsedAmt BB to Whole Class"
                                            isStaff -> "Award +$parsedAmt Bayaan Bucks"
                                            else -> "Donate $parsedAmt Bayaan Bucks"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Rewards Shop
                item {
                    Text(
                        text = "Bayaan Rewards Shop",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(BucksRewardItem.defaultCatalog, key = { it.id }) { reward ->
                    val canAfford = !isStaff && currentBalance >= reward.cost && targetClass != null && !isMutating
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
                            Surface(color = AmberContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Redeem, contentDescription = null, tint = AmberWarning)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reward.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(reward.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                Text("${reward.cost} Bayaan Bucks", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                            }
                            if (!isStaff && profile.parsedRole == UserRole.STUDENT) {
                                OutlinedButton(
                                    onClick = {
                                        if (targetClass != null) {
                                            onRedeemReward(targetClass, reward.title, reward.cost)
                                        }
                                    },
                                    enabled = canAfford,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(44.dp).testTag("redeem_${reward.id}")
                                ) {
                                    Text("Redeem")
                                }
                            }
                        }
                    }
                }
            } else if (activeSection == 1) {
                item {
                    Text("Top Bayaan Bucks Earners", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (leaderboard.isEmpty()) {
                    item {
                        Text("No Bayaan Bucks awarded yet. Earn Bucks in class to appear here!", style = MaterialTheme.typography.bodyMedium, color = Slate600)
                    }
                } else {
                    items(leaderboard.mapIndexed { idx, row -> idx to row }, key = { it.second.first }) { (rank, row) ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (rank == 0) AmberWarning else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Surface(
                                    color = if (rank == 0) AmberContainer else EmeraldContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${rank + 1}",
                                            fontWeight = FontWeight.Bold,
                                            color = if (rank == 0) AmberWarning else EmeraldDeep
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.second, fontWeight = FontWeight.Bold)
                                    Text(row.first, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                }
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "${row.third} BB",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Text("Transaction Ledger", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (transactions.isEmpty()) {
                    item {
                        Text("No Bayaan Bucks transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = Slate600)
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        val (bg, fg, sign) = when (tx.parsedType) {
                            BucksTxType.AWARD -> Triple(EmeraldContainer, EmeraldDeep, "+")
                            BucksTxType.DONATE -> Triple(SkyContainer, SkyInfo, if (tx.fromUid == profile.uid) "-" else "+")
                            BucksTxType.REDEEM -> Triple(RoseContainer, RoseDanger, "-")
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (tx.parsedType) {
                                            BucksTxType.AWARD -> "${tx.fromName} awarded ${tx.toName}"
                                            BucksTxType.DONATE -> "${tx.fromName} donated to ${tx.toName}"
                                            BucksTxType.REDEEM -> "${tx.fromName} redeemed ${tx.reason}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (tx.reason.isNotBlank()) {
                                        Text(tx.reason, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                    }
                                }
                                Surface(color = bg, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "$sign${tx.amount} BB",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
