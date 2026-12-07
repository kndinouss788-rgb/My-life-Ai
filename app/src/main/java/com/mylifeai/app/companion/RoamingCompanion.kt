package com.mylifeai.app.companion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A bounded roaming stage for the companion.
 *
 * The character travels across its own stage instead of remaining fixed in the
 * centre of the home screen. The creature's own limb cycle supplies the walk.
 */
@Composable
fun RoamingCompanion(
    mood: CompanionMood,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val movement = rememberInfiniteTransition(label = "companion_roaming")
    val travel by movement.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7200
                0f at 0
                0f at 500
                1f at 3300 using FastOutSlowInEasing
                1f at 4100
                0f at 6700 using FastOutSlowInEasing
                0f at 7200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "companion_travel"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().height(190.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val characterSize = 154.dp
        val travelDistance = (maxWidth - characterSize).coerceAtLeast(0.dp)
        CompanionCreature(
            mood = mood,
            modifier = Modifier.offset(x = travelDistance * travel),
            size = characterSize,
            onTap = onTap
        )
    }
}
