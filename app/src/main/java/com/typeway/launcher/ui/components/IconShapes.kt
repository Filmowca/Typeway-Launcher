package com.typeway.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.data.IconShapeOption
import com.typeway.launcher.data.NotificationBadgeStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Provided at root; mirrors the user's selected icon shape mask. */
val LocalIconShapeOption = compositionLocalOf { IconShapeOption.SQUIRCLE }

/** Provided at root; mirrors Text-Only Minimalist Mode (hides icons on Home/Search/A–Z). */
val LocalTextOnlyMode = compositionLocalOf { false }

/** Provided at root; mirrors Frosted Glass / native blur surface styling. */
val LocalFrostedGlassEnabled = compositionLocalOf { false }

/** Provided at root; mirrors Android 15+ Archived & Digital Wellbeing Suspended badges. */
val LocalShowAppStatusBadges = compositionLocalOf { true }

/** Provided at root; mirrors opt-in notification badge style (dot vs count). */
val LocalNotificationBadgeStyle = compositionLocalOf { NotificationBadgeStyle.DOT }

private val HexagonShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - (PI / 2.0)
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun IconShapeOption.toComposeShape(): Shape = when (this) {
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(percent = 28)
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(percent = 18)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 14,
    )
    IconShapeOption.HEXAGON -> HexagonShape
}

/** Subtle Material 3 notification dot or numeric count pill anchored at the top-end of an icon. */
@Composable
fun NotificationBadge(
    count: Int,
    style: NotificationBadgeStyle = LocalNotificationBadgeStyle.current,
    modifier: Modifier = Modifier,
) {
    if (count <= 0) return
    val bg = MaterialTheme.colorScheme.primary
    val fg = MaterialTheme.colorScheme.onPrimary
    val borderColor = MaterialTheme.colorScheme.surface
    if (style == NotificationBadgeStyle.DOT) {
        Box(
            modifier = modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.5.dp, borderColor, CircleShape),
        )
    } else {
        val text = if (count > 9) "9+" else count.toString()
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.5.dp, borderColor, CircleShape)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = fg,
                maxLines = 1,
            )
        }
    }
}
