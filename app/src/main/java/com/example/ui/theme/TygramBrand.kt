package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Original Tygram geometric wing / abstract 'T' mark rendered cleanly at any size.
 */
@Composable
fun TygramLogoMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    size: Dp = 32.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Upper sleek horizontal-tilted wing forming the top bar of 'T' and paper-plane lead edge
        val topWing = Path().apply {
            moveTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.90f, h * 0.12f)
            lineTo(w * 0.86f, h * 0.28f)
            lineTo(w * 0.14f, h * 0.44f)
            close()
        }
        drawPath(path = topWing, color = color)

        // Central sweeping stem angling down-left
        val stem = Path().apply {
            moveTo(w * 0.42f, h * 0.44f)
            lineTo(w * 0.90f, h * 0.24f)
            lineTo(w * 0.62f, h * 0.86f)
            lineTo(w * 0.46f, h * 0.66f)
            lineTo(w * 0.30f, h * 0.88f)
            lineTo(w * 0.22f, h * 0.56f)
            close()
        }
        drawPath(path = stem, color = color)
    }
}

/**
 * Subtle geometric communication-path background motif unique to Tygram.
 */
@Composable
fun TygramGeometricPattern(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val paths = listOf(
            Path().apply {
                moveTo(-w * 0.1f, h * 0.22f)
                cubicTo(w * 0.35f, h * 0.08f, w * 0.55f, h * 0.42f, w * 1.1f, h * 0.18f)
            },
            Path().apply {
                moveTo(-w * 0.1f, h * 0.65f)
                cubicTo(w * 0.3f, h * 0.48f, w * 0.65f, h * 0.84f, w * 1.15f, h * 0.52f)
            },
            Path().apply {
                moveTo(w * 0.15f, -h * 0.05f)
                cubicTo(w * 0.42f, h * 0.35f, w * 0.18f, h * 0.72f, w * 0.75f, h * 1.05f)
            },
        )
        paths.forEach {
            drawPath(it, color = lineColor, style = Stroke(width = 1.5f, cap = StrokeCap.Round))
        }
        val nodes = listOf(
            Offset(w * 0.22f, h * 0.18f),
            Offset(w * 0.78f, h * 0.28f),
            Offset(w * 0.34f, h * 0.58f),
            Offset(w * 0.72f, h * 0.68f),
            Offset(w * 0.52f, h * 0.36f),
        )
        nodes.forEach { n ->
            drawCircle(color = lineColor, radius = 4f, center = n)
        }
    }
}

private val AvatarPalette = listOf(
    Color(0xFF2563EB),
    Color(0xFF6C5CE7),
    Color(0xFF0EA5E9),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEC4899),
    Color(0xFF334155),
    Color(0xFF4F46E5),
)

@Composable
fun TygramAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accentHex: Long? = null,
    isOnline: Boolean = false,
    isOfficial: Boolean = false,
) {
    val bgColor = if (isOfficial) {
        TygramBlack
    } else if (accentHex != null) {
        Color(accentHex)
    } else {
        AvatarPalette[abs(name.hashCode()) % AvatarPalette.size]
    }
    val initials = name
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "T" }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bgColor)
                .then(
                    if (isOfficial) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isOfficial) {
                TygramLogoMark(color = TygramWhite, size = size * 0.54f)
            } else {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size.value * 0.36f).sp,
                )
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .size((size.value * 0.28f).coerceAtLeast(10f).dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(TygramTheme.colors.accentGreen)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified",
        tint = TygramTheme.colors.accentBlue,
        modifier = modifier.size(size),
    )
}

@Composable
fun TygramPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TygramTheme.colors.pillPrimaryBg,
            contentColor = TygramTheme.colors.pillPrimaryFg,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
        )
    }
}

@Composable
fun TygramNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Info,
    accentColor: Color = TygramTheme.colors.accentBlue,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.11f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun TygramEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            TygramPrimaryButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.width(200.dp),
            )
        }
    }
}
