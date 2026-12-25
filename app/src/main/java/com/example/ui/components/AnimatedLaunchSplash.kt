package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedLaunchSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frameProgress = remember { Animatable(0f) }
    val monogramProgress = remember { Animatable(0f) }
    val ruleProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(12f) }
    val exitAlpha = remember { Animatable(1f) }

    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outline

    LaunchedEffect(Unit) {
        launch {
            frameProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(120)
            monogramProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(360)
            ruleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(300)
            launch {
                titleAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            launch {
                titleOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }

        delay(1250)
        exitAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onFinished
            )
            .testTag("animated_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Minimal architectural monogram (single crisp stroke, zero neon glow)
            Canvas(modifier = Modifier.size(96.dp)) {
                val w = size.width
                val h = size.height
                val stroke = 2.5.dp.toPx()
                val inset = stroke
                val side = w - inset * 2f

                // Subtle rounded hairline frame drawn clockwise
                val frameArc = 360f * frameProgress.value
                drawArc(
                    color = hairline,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(side, side),
                    style = Stroke(width = 1.dp.toPx())
                )
                if (frameArc > 1f) {
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = frameArc,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(side, side),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Clean geometric "D" stroke
                val dPath = Path().apply {
                    moveTo(w * 0.36f, h * 0.30f)
                    lineTo(w * 0.36f, h * 0.70f)
                    lineTo(w * 0.48f, h * 0.70f)
                    cubicTo(
                        w * 0.66f, h * 0.70f,
                        w * 0.71f, h * 0.60f,
                        w * 0.71f, h * 0.50f
                    )
                    cubicTo(
                        w * 0.71f, h * 0.40f,
                        w * 0.66f, h * 0.30f,
                        w * 0.48f, h * 0.30f
                    )
                    close()
                }
                val pm = PathMeasure()
                pm.setPath(dPath, false)
                val seg = Path()
                val len = pm.length * monogramProgress.value
                if (len > 0f) {
                    pm.getSegment(0f, len, seg, true)
                    drawPath(
                        path = seg,
                        color = onBg,
                        style = Stroke(
                            width = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset(y = titleOffsetY.value.dp)
            ) {
                Text(
                    text = "DayFlow",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = onBg
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tasks · Money · Notes",
                    style = MaterialTheme.typography.bodySmall.copy(
                        letterSpacing = 0.8.sp
                    ),
                    color = secondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(hairline)
                ) {
                    Box(
                        modifier = Modifier
                            .width((44f * ruleProgress.value).dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(primary)
                    )
                }
            }
        }
    }
}
