package com.mylifeai.app.companion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CompanionMood { IDLE, CURIOUS, HAPPY, TALKING, SLEEPY, SURPRISED }

@Composable
fun CompanionCreature(
    mood: CompanionMood,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp,
    onTap: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "creature_motion")
    val bob by motion.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val sway by motion.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(3100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sway"
    )
    val blink by motion.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3600
                1f at 0
                1f at 1650
                0.12f at 1730
                1f at 1810
                1f at 3600
            }
        ),
        label = "blink"
    )
    val pulse by motion.animateFloat(
        initialValue = 1f,
        targetValue = if (mood == CompanionMood.TALKING) 1.045f else 1.018f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    val gazeX = when (mood) {
        CompanionMood.CURIOUS -> 5f
        CompanionMood.SLEEPY -> 0f
        CompanionMood.SURPRISED -> 0f
        else -> 0f
    }
    val eyeOpen = when (mood) {
        CompanionMood.SLEEPY -> 0.42f
        CompanionMood.SURPRISED -> 1.28f
        else -> blink
    }

    Box(
        modifier = modifier.size(size).scale(pulse).clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f + bob
            val r = this.size.minDimension * 0.39f
            rotate(sway, pivot = Offset(cx, cy)) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFE9FCFF), Color(0xFF9DDFEA), Color(0xFF5A9DB5)),
                        center = Offset(cx - r * 0.22f, cy - r * 0.28f),
                        radius = r * 1.65f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(Color.White.copy(alpha = 0.28f), r * 0.76f, Offset(cx - r * 0.1f, cy - r * 0.14f), style = Stroke(r * 0.035f))
                drawCircle(Color.White.copy(alpha = 0.62f), r * 0.17f, Offset(cx - r * 0.37f, cy - r * 0.43f))
                val eyeY = cy - r * 0.06f
                val eyeW = r * 0.17f
                val eyeH = r * 0.22f * eyeOpen
                drawOval(Color(0xFF214858), Offset(cx - r * 0.31f - eyeW / 2f + gazeX, eyeY - eyeH / 2f), Size(eyeW, eyeH))
                drawOval(Color(0xFF214858), Offset(cx + r * 0.31f - eyeW / 2f + gazeX, eyeY - eyeH / 2f), Size(eyeW, eyeH))
                if (mood == CompanionMood.HAPPY || mood == CompanionMood.TALKING) {
                    drawCircle(Color(0xFFEE9DA4).copy(alpha = 0.55f), r * 0.105f, Offset(cx - r * 0.48f, cy + r * 0.14f))
                    drawCircle(Color(0xFFEE9DA4).copy(alpha = 0.55f), r * 0.105f, Offset(cx + r * 0.48f, cy + r * 0.14f))
                }
                when (mood) {
                    CompanionMood.SURPRISED -> drawCircle(Color(0xFF214858), r * 0.105f, Offset(cx, cy + r * 0.31f))
                    CompanionMood.SLEEPY -> drawArc(Color(0xFF214858), 200f, 140f, false, Offset(cx - r * 0.22f, cy + r * 0.19f), Size(r * 0.44f, r * 0.15f), style = Stroke(r * 0.045f, cap = StrokeCap.Round))
                    else -> drawArc(Color(0xFF214858), 18f, 144f, false, Offset(cx - r * 0.22f, cy + r * 0.09f), Size(r * 0.44f, r * 0.28f), style = Stroke(r * 0.045f, cap = StrokeCap.Round))
                }
            }
        }
    }
}
