package com.ziptoapk.build.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.ui.theme.*

enum class StepState { PENDING, ACTIVE, SUCCESS, FAILED, SKIPPED }

data class WorkflowStep(
    val title: String,
    val subtitle: String = "",
    val state: StepState
)

@Composable
fun WorkflowStepsView(
    status: String?,
    conclusion: String?,
    modifier: Modifier = Modifier
) {
    val steps = buildSteps(status, conclusion)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        steps.forEachIndexed { index, step ->
            WorkflowStepRow(
                step = step,
                isLast = index == steps.lastIndex
            )
        }
    }
}

@Composable
private fun WorkflowStepRow(
    step: WorkflowStep,
    isLast: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "step")
    val scale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (step.state == StepState.ACTIVE) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            tween(800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "scale"
    )

    val (iconColor, bgColor, icon) = when (step.state) {
        StepState.PENDING -> Triple(TextMuted, SurfaceElevated, Icons.Default.HourglassEmpty)
        StepState.ACTIVE -> Triple(Primary, Primary.copy(0.2f), Icons.Default.PlayArrow)
        StepState.SUCCESS -> Triple(Success, Success.copy(0.2f), Icons.Default.Check)
        StepState.FAILED -> Triple(Error, Error.copy(0.2f), Icons.Default.Close)
        StepState.SKIPPED -> Triple(TextMuted, SurfaceElevated, Icons.Default.HourglassEmpty)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(
                            when (step.state) {
                                StepState.SUCCESS -> Success.copy(0.5f)
                                StepState.ACTIVE -> Primary.copy(0.4f)
                                StepState.FAILED -> Error.copy(0.4f)
                                else -> BorderSubtle
                            }
                        )
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.padding(top = 6.dp, bottom = if (isLast) 0.dp else 8.dp)) {
            Text(
                text = step.title,
                color = when (step.state) {
                    StepState.ACTIVE -> Primary
                    StepState.SUCCESS -> Success
                    StepState.FAILED -> Error
                    else -> TextSecondary
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (step.state == StepState.ACTIVE) FontWeight.Bold else FontWeight.Medium
            )
            if (step.subtitle.isNotBlank()) {
                Text(
                    text = step.subtitle,
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun buildSteps(status: String?, conclusion: String?): List<WorkflowStep> {
    return when {
        status == null -> listOf(
            WorkflowStep("Waiting", "No run started", StepState.PENDING),
            WorkflowStep("Queued", state = StepState.PENDING),
            WorkflowStep("Building", state = StepState.PENDING),
            WorkflowStep("Artifacts", state = StepState.PENDING)
        )
        status == "queued" -> listOf(
            WorkflowStep("Triggered", "Workflow dispatch sent", StepState.SUCCESS),
            WorkflowStep("Queued", "Waiting for runner…", StepState.ACTIVE),
            WorkflowStep("Building", state = StepState.PENDING),
            WorkflowStep("Artifacts", state = StepState.PENDING)
        )
        status == "in_progress" || status == "waiting" -> listOf(
            WorkflowStep("Triggered", state = StepState.SUCCESS),
            WorkflowStep("Queued", state = StepState.SUCCESS),
            WorkflowStep("Building", "Gradle / CI running…", StepState.ACTIVE),
            WorkflowStep("Artifacts", state = StepState.PENDING)
        )
        status == "completed" && conclusion == "success" -> listOf(
            WorkflowStep("Triggered", state = StepState.SUCCESS),
            WorkflowStep("Queued", state = StepState.SUCCESS),
            WorkflowStep("Building", "Completed successfully", StepState.SUCCESS),
            WorkflowStep("Artifacts", "APK ready to download", StepState.SUCCESS)
        )
        status == "completed" && conclusion == "failure" -> listOf(
            WorkflowStep("Triggered", state = StepState.SUCCESS),
            WorkflowStep("Queued", state = StepState.SUCCESS),
            WorkflowStep("Building", "Build failed – check logs", StepState.FAILED),
            WorkflowStep("Artifacts", "No artifacts", StepState.SKIPPED)
        )
        status == "completed" && conclusion == "cancelled" -> listOf(
            WorkflowStep("Triggered", state = StepState.SUCCESS),
            WorkflowStep("Queued", state = StepState.SUCCESS),
            WorkflowStep("Building", "Cancelled by user", StepState.FAILED),
            WorkflowStep("Artifacts", state = StepState.SKIPPED)
        )
        else -> listOf(
            WorkflowStep("Status: $status", conclusion ?: "", StepState.ACTIVE)
        )
    }
}
