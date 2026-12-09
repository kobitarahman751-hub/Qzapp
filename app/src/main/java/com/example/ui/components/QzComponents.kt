package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyCoinLimit
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzPeachGradient
import com.example.ui.theme.QzPeachOrange
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Circular "Qz" logo in a Peach Pink (#FF9A8B) to Soft Orange (#FFB26B) gradient circle
 * accented with a delicate 5-petal blossom.
 */
@Composable
fun QzPeachLogo(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val fontSizeSp = (size.value * 0.42f).sp
    Surface(
        shape = CircleShape,
        shadowElevation = 4.dp,
        border = BorderStroke(1.5.dp, QzWhite.copy(alpha = 0.7f)),
        modifier = modifier
            .size(size)
            .testTag("qz_peach_logo")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(QzOrange, QzPeachOrange)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val flowerCenter = Offset(this.size.width * 0.77f, this.size.height * 0.25f)
                val petalDist = this.size.minDimension * 0.085f
                val petalRadius = this.size.minDimension * 0.068f
                for (i in 0 until 5) {
                    val angle = (i * 72.0 - 90.0) * (PI / 180.0)
                    val px = flowerCenter.x + (cos(angle) * petalDist).toFloat()
                    val py = flowerCenter.y + (sin(angle) * petalDist).toFloat()
                    drawCircle(
                        color = QzWhite.copy(alpha = 0.94f),
                        radius = petalRadius,
                        center = Offset(px, py)
                    )
                }
                drawCircle(
                    color = QzPeachOrange,
                    radius = petalRadius * 0.75f,
                    center = flowerCenter
                )
            }

            Text(
                text = "Qz",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp,
                color = QzWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
fun QzGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    shapeRadius: Dp = 18.dp,
    height: Dp = 52.dp
) {
    val shape = RoundedCornerShape(shapeRadius)
    val gradientBrush = if (enabled) {
        QzPeachGradient
    } else {
        Brush.horizontalGradient(
            colors = listOf(QzWarmTint, QzWarmTint)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height)
            .clip(shape)
            .background(gradientBrush)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .alpha(if (enabled) 1f else 0.72f)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = QzWhite,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = QzWhite,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = QzWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!isLoading && trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = QzWhite,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun rememberTodayDateKey(): String {
    var todayKey by remember { mutableStateOf(DailyCoinLimit.todayDateKey()) }

    LaunchedEffect(todayKey) {
        val now = Calendar.getInstance()
        val nextMidnight = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 1)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val waitMillis = (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1000L)
        delay(waitMillis)
        todayKey = DailyCoinLimit.todayDateKey()
    }

    return todayKey
}
