package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseDivision
import com.example.data.model.ProctorStatus
import com.example.data.model.UserRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate700

@Composable
fun BayaanHeroBanner(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldDeep, EmeraldDark, EmeraldPrimary)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Subtle architectural Islamic pointed arch & geometric lattice lines
            val archColor = Color.White.copy(alpha = 0.08f)
            val goldGlow = Color(0xFFFBBF24).copy(alpha = 0.16f)

            drawCircle(
                color = goldGlow,
                radius = h * 0.65f,
                center = Offset(w * 0.88f, h * 0.25f)
            )
            drawCircle(
                color = archColor,
                radius = h * 0.55f,
                center = Offset(w * 0.15f, h * 1.05f),
                style = Stroke(width = 2.5f)
            )
            val archPath = Path().apply {
                moveTo(w * 0.68f, h)
                lineTo(w * 0.68f, h * 0.45f)
                quadraticTo(w * 0.78f, h * 0.08f, w * 0.88f, h * 0.45f)
                lineTo(w * 0.88f, h)
            }
            drawPath(archPath, color = Color.White.copy(alpha = 0.12f), style = Stroke(width = 2f))

            val innerArch = Path().apply {
                moveTo(w * 0.72f, h)
                lineTo(w * 0.72f, h * 0.52f)
                quadraticTo(w * 0.78f, h * 0.22f, w * 0.84f, h * 0.52f)
                lineTo(w * 0.84f, h)
            }
            drawPath(innerArch, color = Color.White.copy(alpha = 0.09f), style = Stroke(width = 1.5f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = PureWhite.copy(alpha = 0.18f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = "Live BA class emblem",
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFBBF24).copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "LIVE BA CLASS • BAYAAN ACADEMY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.88f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = PureWhite.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "Made By Al-Islam MD",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun RoleBadgeChip(role: UserRole, isOwner: Boolean = false, modifier: Modifier = Modifier) {
    if (isOwner) {
        OwnerBadgeChip(modifier = modifier)
        return
    }
    val (bg, fg) = when (role) {
        UserRole.ADMIN -> IndigoContainer to IndigoAccent
        UserRole.TEACHER -> EmeraldContainer to EmeraldDeep
        UserRole.CLASS_ASSISTANT -> AmberContainer to Color(0xFF92400E)
        UserRole.STUDENT -> Slate200 to Slate700
        UserRole.PARENT -> SkyContainer to SkyInfo
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = if (role == UserRole.CLASS_ASSISTANT) "CLASS ASSISTANT" else role.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OwnerBadgeChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFFFEF3C7),
        modifier = modifier
    ) {
        Text(
            text = "👑 OWNER",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF92400E),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DivisionBadgeChip(division: CourseDivision, modifier: Modifier = Modifier) {
    if (division == CourseDivision.ALL) return
    val (bg, fg) = when (division) {
        CourseDivision.ES -> AmberContainer to AmberWarning
        CourseDivision.MS -> EmeraldContainer to EmeraldDeep
        CourseDivision.HS -> IndigoContainer to IndigoAccent
        CourseDivision.TAHFEEZ -> SkyContainer to SkyInfo
        CourseDivision.ALL -> Slate200 to Slate700
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = division.code,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ProctorStatusChip(status: ProctorStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ProctorStatus.ACTIVE -> EmeraldContainer to EmeraldDeep
        ProctorStatus.TAB_SWITCHED -> AmberContainer to AmberWarning
        ProctorStatus.FLAGGED -> RoseContainer to RoseDanger
        ProctorStatus.LOCKED -> RoseDanger to PureWhite
        ProctorStatus.SUBMITTED -> SkyContainer to SkyInfo
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}
