package com.ziptoapk.build.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full warrior theme background for EVERY screen.
 * Lion silhouette + crown + open jaw energy + particles + rotating rings.
 */
@Composable
fun WarriorBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    showLion: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "warrior_bg")

    val pulse by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            tween(3000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(32000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "rot"
    )

    val jawOpen by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "jaw"
    )

    val floatY by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            tween(5000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "float"
    )

    val particlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(18000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "particles"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF03050A),
                        Color(0xFF070B14),
                        Color(0xFF0B0F19),
                        Color(0xFF0A1020),
                        Color(0xFF05070E)
                    )
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.36f

            // === Main radial aura ===
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Primary.copy(0.14f * intensity * pulse),
                        Secondary.copy(0.07f * intensity),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(cx, cy)
            )

            // === Rotating energy rings ===
            rotate(rotation, Offset(cx, cy)) {
                drawCircle(
                    color = Primary.copy(0.1f * intensity),
                    radius = w * 0.28f,
                    center = Offset(cx, cy),
                    style = Stroke(2.dp.toPx())
                )
                drawCircle(
                    color = Secondary.copy(0.08f * intensity),
                    radius = w * 0.34f,
                    center = Offset(cx, cy),
                    style = Stroke(1.5.dp.toPx())
                )
                drawCircle(
                    color = Accent.copy(0.05f * intensity),
                    radius = w * 0.40f,
                    center = Offset(cx, cy),
                    style = Stroke(1.dp.toPx())
                )
            }
            rotate(-rotation * 0.6f, Offset(cx, cy)) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 18f))
                drawCircle(
                    color = Color(0xFFE8C547).copy(0.12f * intensity * pulse),
                    radius = w * 0.31f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                )
            }

            // === GOLDEN CROWN ===
            val crownY = cy - h * 0.13f + floatY * 0.4f
            val gold = Color(0xFFE8C547)
            val goldGlow = gold.copy(alpha = 0.22f * intensity * pulse)
            val crownW = w * 0.22f

            // Crown glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(gold.copy(0.2f * pulse * intensity), Color.Transparent),
                    center = Offset(cx, crownY),
                    radius = crownW * 1.2f
                ),
                radius = crownW * 1.2f,
                center = Offset(cx, crownY)
            )

            // Crown base band
            drawRoundRect(
                color = goldGlow,
                topLeft = Offset(cx - crownW, crownY + 18.dp.toPx()),
                size = Size(crownW * 2, 7.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            )
            // Crown spikes
            val spikes = listOf(-1f, -0.5f, 0f, 0.5f, 1f)
            spikes.forEachIndexed { i, t ->
                val sx = cx + t * crownW * 0.85f
                val peakH = if (i == 2) 34.dp.toPx() else if (i == 1 || i == 3) 24.dp.toPx() else 16.dp.toPx()
                val path = Path().apply {
                    moveTo(sx - 8.dp.toPx(), crownY + 18.dp.toPx())
                    lineTo(sx, crownY + 18.dp.toPx() - peakH)
                    lineTo(sx + 8.dp.toPx(), crownY + 18.dp.toPx())
                    close()
                }
                drawPath(path, color = goldGlow)
                // Jewel on center spike
                if (i == 2) {
                    drawCircle(
                        color = Primary.copy(0.5f * pulse),
                        radius = 4.dp.toPx(),
                        center = Offset(sx, crownY + 18.dp.toPx() - peakH + 10.dp.toPx())
                    )
                }
            }

            // === LION SILHOUETTE (stylized) ===
            if (showLion) {
                val lionCy = cy + 28.dp.toPx() + floatY * 0.3f
                val lionScale = w * 0.00115f
                val lionColor = Color.White.copy(alpha = 0.06f * intensity * pulse)
                val maneColor = Secondary.copy(alpha = 0.08f * intensity * pulse)
                val eyeColor = Accent.copy(alpha = 0.35f * intensity * pulse)

                // Mane (circle halo)
                drawCircle(
                    color = maneColor,
                    radius = 72.dp.toPx() * (w / 400f),
                    center = Offset(cx, lionCy - 8.dp.toPx())
                )

                // Head
                val headR = 42.dp.toPx() * (w / 400f)
                drawCircle(
                    color = lionColor,
                    radius = headR,
                    center = Offset(cx, lionCy)
                )

                // Ears
                drawCircle(lionColor, 12.dp.toPx() * (w / 400f), Offset(cx - headR * 0.75f, lionCy - headR * 0.7f))
                drawCircle(lionColor, 12.dp.toPx() * (w / 400f), Offset(cx + headR * 0.75f, lionCy - headR * 0.7f))

                // Eyes (glowing)
                drawCircle(eyeColor, 5.dp.toPx(), Offset(cx - headR * 0.35f, lionCy - 4.dp.toPx()))
                drawCircle(eyeColor, 5.dp.toPx(), Offset(cx + headR * 0.35f, lionCy - 4.dp.toPx()))

                // Open jaw animation
                val jawGap = 6.dp.toPx() + jawOpen * 10.dp.toPx()
                // Upper muzzle
                drawRoundRect(
                    color = lionColor,
                    topLeft = Offset(cx - 18.dp.toPx(), lionCy + 10.dp.toPx()),
                    size = Size(36.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
                // Lower jaw
                drawRoundRect(
                    color = lionColor.copy(alpha = lionColor.alpha * 0.9f),
                    topLeft = Offset(cx - 16.dp.toPx(), lionCy + 12.dp.toPx() + jawGap),
                    size = Size(32.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                )
                // Fangs
                val fangColor = Color.White.copy(alpha = 0.15f * intensity)
                drawLine(
                    fangColor,
                    Offset(cx - 8.dp.toPx(), lionCy + 20.dp.toPx()),
                    Offset(cx - 8.dp.toPx(), lionCy + 20.dp.toPx() + jawGap * 0.7f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    fangColor,
                    Offset(cx + 8.dp.toPx(), lionCy + 20.dp.toPx()),
                    Offset(cx + 8.dp.toPx(), lionCy + 20.dp.toPx() + jawGap * 0.7f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // === Floating particles ===
            for (i in 0 until 24) {
                val angle = (i * 15f + particlePhase) * (Math.PI / 180.0)
                val r = w * (0.12f + (i % 6) * 0.07f)
                val px = cx + cos(angle).toFloat() * r
                val py = cy + sin(angle).toFloat() * r * 0.75f + floatY * 0.4f
                val a = 0.2f * intensity * (0.5f + 0.5f * sin((particlePhase + i * 20) * 0.02).toFloat())
                val c = when (i % 4) {
                    0 -> Primary.copy(a)
                    1 -> Secondary.copy(a)
                    2 -> Accent.copy(a)
                    else -> gold.copy(a * 0.8f)
                }
                drawCircle(c, if (i % 5 == 0) 2.8.dp.toPx() else 1.6.dp.toPx(), Offset(px, py))
            }

            // === Side snake-like energy curves (subtle) ===
            val snakeAlpha = 0.07f * intensity * pulse
            val snakePath = Path().apply {
                moveTo(0f, h * 0.2f)
                cubicTo(w * 0.15f, h * 0.35f, w * 0.1f, h * 0.55f, w * 0.05f, h * 0.75f)
            }
            drawPath(
                snakePath,
                color = Secondary.copy(snakeAlpha),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            val snakePath2 = Path().apply {
                moveTo(w, h * 0.25f)
                cubicTo(w * 0.85f, h * 0.4f, w * 0.9f, h * 0.6f, w * 0.95f, h * 0.8f)
            }
            drawPath(
                snakePath2,
                color = Primary.copy(snakeAlpha),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // === Bottom vignette ===
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFF03050A).copy(0.9f)),
                    startY = h * 0.6f,
                    endY = h
                )
            )
        }

        content()
    }
}

@Composable
fun StatusOrb(
    status: String?,
    conclusion: String?,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val color = when {
        status == "queued" -> Info
        status == "in_progress" || status == "waiting" -> Primary
        status == "completed" && conclusion == "success" -> Success
        status == "completed" && (conclusion == "failure" || conclusion == "timed_out") -> Error
        status == "completed" && conclusion == "cancelled" -> Warning
        else -> TextMuted
    }
    val isLive = status == "in_progress" || status == "queued" || status == "waiting"

    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        if (isLive) {
            drawCircle(color.copy(0.28f), r * pulse, size.center)
            drawCircle(color.copy(0.12f), r * pulse * 1.25f, size.center)
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(color, color.copy(0.55f)), size.center, r),
            radius = r * 0.52f,
            center = size.center
        )
    }
}
