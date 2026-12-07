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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CompanionMood { IDLE, WALKING, CURIOUS, HAPPY, TALKING, SLEEPY, SURPRISED }

/**
 * A full-body mascot rather than a floating ball: head, torso, arms, hands,
 * legs and feet are animated independently to give it a readable silhouette.
 */
@Composable
fun CompanionCreature(
    mood: CompanionMood,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    onTap: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "companion_motion")
    val bob by motion.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "body_bob"
    )
    val sway by motion.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(tween(2700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "body_sway"
    )
    val step by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (mood == CompanionMood.HAPPY) 260 else 760), RepeatMode.Reverse),
        label = "foot_step"
    )
    val blink by motion.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(keyframes {
            durationMillis = 3900
            1f at 0
            1f at 1850
            0.08f at 1920
            1f at 2000
            1f at 3900
        }),
        label = "eye_blink"
    )
    val talkingPulse by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(180, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "talking"
    )

    Box(
        modifier = modifier.size(size).clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = this.size.minDimension / 220f
            fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
            val centerX = this.size.width / 2f
            val groundY = 198f * unit
            val bodyY = (105f + bob) * unit
            val headY = (51f + bob) * unit
            val bodyColor = Color(0xFFB9E8E8)
            val deep = Color(0xFF315968)
            val limbWidth = 8.5f * unit

            // Soft floor shadow keeps the feet visually grounded.
            drawOval(Color(0x183C7180), Offset(centerX - 42f * unit, groundY - 2f * unit), Size(84f * unit, 10f * unit))

            // Legs and shoes move out of phase, like a tiny walking creature.
            val leftLegAngle = when (mood) {\n                CompanionMood.WALKING -> step * 23f\n                CompanionMood.HAPPY, CompanionMood.TALKING -> step * 19f\n                else -> step * 5f\n            }
            val rightLegAngle = -leftLegAngle
            rotate(leftLegAngle, pivot = p(96f, 145f + bob)) {
                drawLine(deep, p(96f, 145f + bob), p(91f, 174f + bob), limbWidth, cap = StrokeCap.Round)
                drawLine(deep, p(91f, 174f + bob), p(83f, 184f + bob), limbWidth, cap = StrokeCap.Round)
                drawOval(Color(0xFF477C8C), Offset(70f * unit, (179f + bob) * unit), Size(25f * unit, 12f * unit))
            }
            rotate(rightLegAngle, pivot = p(124f, 145f + bob)) {
                drawLine(deep, p(124f, 145f + bob), p(129f, 174f + bob), limbWidth, cap = StrokeCap.Round)
                drawLine(deep, p(129f, 174f + bob), p(137f, 184f + bob), limbWidth, cap = StrokeCap.Round)
                drawOval(Color(0xFF477C8C), Offset(125f * unit, (179f + bob) * unit), Size(25f * unit, 12f * unit))
            }

            // Arms gesture while speaking; curious mood raises one hand.
            val armSwing = if (mood == CompanionMood.TALKING) (talkingPulse * 20f - 10f) else step * 7f
            val leftArm = when (mood) {
                CompanionMood.HAPPY -> -48f
                CompanionMood.SURPRISED -> -68f
                CompanionMood.CURIOUS -> -25f
                CompanionMood.WALKING -> -18f + step * 14f\n                else -> -18f + armSwing
            }
            val rightArm = when (mood) {
                CompanionMood.HAPPY -> 48f
                CompanionMood.SURPRISED -> 68f
                CompanionMood.CURIOUS -> 35f
                CompanionMood.WALKING -> 18f - step * 14f\n                else -> 18f - armSwing
            }
            rotate(leftArm, pivot = p(83f, 101f + bob)) {
                drawLine(bodyColor, p(83f, 101f + bob), p(65f, 126f + bob), limbWidth, cap = StrokeCap.Round)
                drawCircle(Color(0xFF83C9D0), 7f * unit, p(62f, 130f + bob))
            }
            rotate(rightArm, pivot = p(137f, 101f + bob)) {
                drawLine(bodyColor, p(137f, 101f + bob), p(155f, 126f + bob), limbWidth, cap = StrokeCap.Round)
                drawCircle(Color(0xFF83C9D0), 7f * unit, p(158f, 130f + bob))
            }

            // Small torso, softly shaded; a simple collar gives the character a designed identity.
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFE5FAF7), bodyColor, Color(0xFF82C8D0))),
                Offset(82f * unit, (91f + bob) * unit),
                Size(56f * unit, 66f * unit),
                CornerRadius(24f * unit, 24f * unit)
            )
            drawRoundRect(Color(0xFF6EAEBB), Offset(101f * unit, (96f + bob) * unit), Size(18f * unit, 7f * unit), CornerRadius(4f * unit))
            drawCircle(Color(0xFFF4FFFF), 3.2f * unit, p(110f, 124f + bob))

            // Head with two soft side fins: unmistakably a character, not a sphere.
            drawOval(
                Brush.radialGradient(
                    listOf(Color(0xFFF5FFFF), Color(0xFFC9F0ED), Color(0xFF83C7D0)),
                    center = p(98f, 37f + bob),
                    radius = 66f * unit
                ),
                Offset(66f * unit, (10f + bob) * unit),
                Size(88f * unit, 77f * unit)
            )
            drawOval(Color(0xFF9BD8DB), Offset(57f * unit, (35f + bob) * unit), Size(18f * unit, 29f * unit))
            drawOval(Color(0xFF9BD8DB), Offset(145f * unit, (35f + bob) * unit), Size(18f * unit, 29f * unit))
            drawOval(Color.White.copy(alpha = 0.55f), Offset(82f * unit, (17f + bob) * unit), Size(25f * unit, 10f * unit))

            val eyeScale = when (mood) {
                CompanionMood.SLEEPY -> 0.35f
                CompanionMood.SURPRISED -> 1.3f
                else -> blink
            }
            val eyeOffset = if (mood == CompanionMood.CURIOUS) 3f * unit else 0f
            val eyeY = (49f + bob) * unit
            drawOval(deep, Offset((91f * unit) - 4f * unit + eyeOffset, eyeY - 7f * unit * eyeScale), Size(8f * unit, 14f * unit * eyeScale))
            drawOval(deep, Offset(121f * unit - 4f * unit + eyeOffset, eyeY - 7f * unit * eyeScale), Size(8f * unit, 14f * unit * eyeScale))
            drawCircle(Color.White, 2f * unit, p(94f + eyeOffset / unit, 46f + bob))
            drawCircle(Color.White, 2f * unit, p(124f + eyeOffset / unit, 46f + bob))

            if (mood == CompanionMood.HAPPY || mood == CompanionMood.TALKING) {
                drawCircle(Color(0xFFEF9EA6).copy(alpha = 0.65f), 6f * unit, p(82f, 62f + bob))
                drawCircle(Color(0xFFEF9EA6).copy(alpha = 0.65f), 6f * unit, p(138f, 62f + bob))
            }
            when (mood) {
                CompanionMood.SURPRISED -> drawCircle(deep, 4.5f * unit, p(110f, 69f + bob))
                CompanionMood.SLEEPY -> drawLine(deep, p(101f, 67f + bob), p(119f, 67f + bob), 2.4f * unit, cap = StrokeCap.Round)
                CompanionMood.TALKING -> drawOval(deep, Offset(104f * unit, (63f + bob + talkingPulse * 3f) * unit), Size(13f * unit, (7f + talkingPulse * 4f) * unit))
                else -> drawArc(deep, 18f, 144f, false, Offset(101f * unit, (59f + bob) * unit), Size(19f * unit, 15f * unit), style = Stroke(2.4f * unit, cap = StrokeCap.Round))
            }

            // Tiny antenna tuft makes the silhouette recognizable at small sizes.
            drawLine(Color(0xFF6EAEBB), p(110f, 12f + bob), p(113f, 3f + bob), 3f * unit, cap = StrokeCap.Round)
            drawCircle(Color(0xFF80C8D0), 4f * unit, p(114f, 3f + bob))
        }
    }
}
