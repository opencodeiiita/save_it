package com.phi.nance.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.AchievementCategory
import com.phi.nance.domain.model.CheckInBonus
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.StreakStatus
import com.phi.nance.domain.model.UserProfile
import com.phi.nance.ui.theme.Motion
import com.phi.nance.ui.theme.SemanticColors
import com.phi.nance.ui.theme.Spacing

// ════════════════════════════════════════════════════════════════════════════
//  STREAK WIDGET — Animated fire streak counter with milestone badges
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun StreakWidget(
    streakData: StreakData,
    modifier: Modifier = Modifier
) {
    val status = streakData.streakStatus

    val animatedStreak by animateFloatAsState(
        targetValue = streakData.current.toFloat(),
        animationSpec = Motion.springBouncy
    )

    val streakColor = when (status) {
        StreakStatus.START -> SemanticColors.warning
        StreakStatus.BUILDING -> MaterialTheme.colorScheme.tertiary
        StreakStatus.CONSISTENT -> MaterialTheme.colorScheme.primary
        StreakStatus.STRONG -> SemanticColors.info
        StreakStatus.LEGENDARY -> SemanticColors.success
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.md),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = streakColor
            )

            Spacer(Modifier.height(Spacing.sm))

            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val strokeWidth = 12.dp.toPx()
                    val progressSweep = 360f * ((animatedStreak / 100f).coerceIn(0f, 1f))
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = streakColor,
                        startAngle = -90f,
                        sweepAngle = progressSweep,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${animatedStreak.toInt()}",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = streakColor
                    )
                    Text(
                        text = status.icon,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            Text(
                text = if (streakData.current == 1) "1 day streak" else "${streakData.current} day streak",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(Spacing.md))

            MilestoneBadgesRow(streakData = streakData)

            if (streakData.freezeAvailable > streakData.freezeUsed) {
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("❄️", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        "${streakData.freezeAvailable - streakData.freezeUsed} freeze${if (streakData.freezeAvailable - streakData.freezeUsed > 1) "s" else ""} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneBadgesRow(streakData: StreakData) {
    val milestones = listOf(7, 30, 100, 365)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        milestones.forEach { milestone ->
            val achieved = streakData.longest >= milestone
            Box(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (achieved) SemanticColors.success.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        when (milestone) {
                            7 -> "🔥"
                            30 -> "⚡"
                            100 -> "💎"
                            365 -> "👑"
                            else -> "🏆"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "$milestone",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (achieved) SemanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  LEVEL PROGRESS BAR — Circular/linear XP progress with level icon
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun LevelProgressBar(
    userProfile: UserProfile,
    modifier: Modifier = Modifier,
    circular: Boolean = false
) {
    val progress = userProfile.progressToNextLevel
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = Motion.springBouncy
    )

    val levelColor = Color(userProfile.levelColor)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    if (circular) {
        Box(
            modifier = modifier.size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(80.dp)) {
                val strokeWidth = 8.dp.toPx()
                val progressSweep = 360f * animatedProgress
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = levelColor,
                    startAngle = -90f,
                    sweepAngle = progressSweep,
                    useCenter = false,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "LVL ${userProfile.level}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = levelColor
                )
                Text(
                    text = userProfile.levelTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Level ${userProfile.level}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = levelColor
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        userProfile.levelTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${(animatedProgress * 100).toInt()}% to next level",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = levelColor
                )
            }

            Spacer(Modifier.height(Spacing.xs))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(RoundedCornerShape(4.dp))
                        .background(levelColor)
                )
            }

            Spacer(Modifier.height(Spacing.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${userProfile.xp} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${userProfile.xpToNextLevel - userProfile.xp} XP to level ${userProfile.level + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  ACHIEVEMENT CARD — Unlock animation, locked/grayed states
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun AchievementCard(
    achievement: Achievement,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isUnlocked = achievement.isUnlocked
    val scale by animateFloatAsState(
        targetValue = if (isUnlocked) 1f else 0.95f,
        animationSpec = Motion.springBouncy
    )

    val bgColor = if (isUnlocked) {
        when (achievement.category) {
            AchievementCategory.STREAK -> SemanticColors.warning.copy(alpha = 0.15f)
            AchievementCategory.SAVINGS -> SemanticColors.success.copy(alpha = 0.15f)
            AchievementCategory.BUDGETING -> MaterialTheme.colorScheme.primaryContainer
            AchievementCategory.TRACKING -> MaterialTheme.colorScheme.secondaryContainer
            AchievementCategory.SOCIAL -> SemanticColors.info.copy(alpha = 0.15f)
            AchievementCategory.SPECIAL -> MaterialTheme.colorScheme.tertiaryContainer
        }
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }

    val textColor = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale },
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isUnlocked) achievement.icon else "🔒",
                style = MaterialTheme.typography.displaySmall
            )

            Spacer(Modifier.height(Spacing.xs))

            Text(
                text = achievement.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(Spacing.xs))

            Text(
                text = achievement.description,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            if (isUnlocked) {
                Spacer(Modifier.height(Spacing.sm))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+${achievement.xpReward} XP", style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.success
                    ))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        "Unlocked ${formatDate(achievement.unlockedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "Locked",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onClick != null) {
                Spacer(Modifier.height(Spacing.sm))
                TextButton(onClick = onClick) {
                    Text("View Details")
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = timestamp
    return java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(cal.time)
}

// ════════════════════════════════════════════════════════════════════════════
//  DAILY CHECK-IN DIALOG — Bottom sheet with streak preview, XP preview
// ════════════════════════════════════════════════════════════════════════════

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DailyCheckInDialog(
    streakData: StreakData,
    userProfile: UserProfile,
    onCheckIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val baseXp = 10
    val streakBonus = when {
        streakData.current + 1 >= 100 -> 50
        streakData.current + 1 >= 30 -> 25
        streakData.current + 1 >= 7 -> 15
        streakData.current + 1 >= 3 -> 10
        else -> 5
    }

    val bonus = when {
        (streakData.current + 1) % 365 == 0 && streakData.current > 0 -> CheckInBonus.PERFECT_MONTH
        (streakData.current + 1) % 30 == 0 && streakData.current > 0 -> CheckInBonus.PERFECT_MONTH
        (streakData.current + 1) % 7 == 0 && streakData.current > 0 -> CheckInBonus.PERFECT_WEEK
        (streakData.current + 1) % 10 == 0 && streakData.current > 0 -> CheckInBonus.STREAK_MILESTONE
        streakData.current == 0 -> CheckInBonus.COMEBACK
        else -> null
    }

    val totalXp = baseXp + streakBonus + (bonus?.xp ?: 0)
    val newStreak = streakData.current + 1

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.lg)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                "Daily Check-In",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Log your financial activity today to maintain your streak!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(Spacing.md))

            StreakPreviewCard(
                currentStreak = streakData.current,
                newStreak = newStreak,
                status = streakData.streakStatus
            )

            XpPreviewCard(
                baseXp = baseXp,
                streakBonus = streakBonus,
                bonus = bonus,
                totalXp = totalXp,
                newLevel = com.phi.nance.domain.model.LevelSystem.levelFromXp(userProfile.xp + totalXp),
                currentLevel = userProfile.level
            )

            Spacer(Modifier.height(Spacing.md))

            Button(
                onClick = {
                    onCheckIn()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔥", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        "Check In & Earn $totalXp XP",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Skip for now", style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ))
            }
        }
    }
}

@Composable
private fun StreakPreviewCard(
    currentStreak: Int,
    newStreak: Int,
    status: StreakStatus
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Current Streak", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$currentStreak days", style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ), color = MaterialTheme.colorScheme.primary)
                }

                Text("→", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("After Check-In", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$newStreak days", style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ), color = MaterialTheme.colorScheme.tertiary)
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            MilestoneProgressBar(currentStreak = currentStreak, newStreak = newStreak)
        }
    }
}

@Composable
private fun MilestoneProgressBar(currentStreak: Int, newStreak: Int) {
    val milestones = listOf(7, 30, 100, 365)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        milestones.forEach { milestone ->
            val achievedBefore = currentStreak >= milestone
            val achievedAfter = newStreak >= milestone
            val isNext = !achievedBefore && achievedAfter

            Box(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (achievedBefore) SemanticColors.success.copy(alpha = 0.2f)
                        else if (isNext) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        when (milestone) {
                            7 -> "🔥"
                            30 -> "⚡"
                            100 -> "💎"
                            365 -> "👑"
                            else -> "🏆"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "$milestone",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (achievedBefore) SemanticColors.success
                            else if (isNext) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    if (isNext) {
                        Text("NEW!", style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        ))
                    }
                }
            }
        }
    }
}

@Composable
private fun XpPreviewCard(
    baseXp: Int,
    streakBonus: Int,
    bonus: CheckInBonus?,
    totalXp: Int,
    newLevel: Int,
    currentLevel: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("XP Breakdown", style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold
            ), color = MaterialTheme.colorScheme.onPrimaryContainer)

            Spacer(Modifier.height(Spacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                XpBreakdownItem("Base", baseXp, "📝")
                XpBreakdownItem("Streak", streakBonus, "🔥")
                if (bonus != null) {
                    XpBreakdownItem("Bonus", bonus.xp, "✨")
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Spacer(Modifier.height(Spacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("+$totalXp XP", style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ), color = MaterialTheme.colorScheme.tertiary)
            }

            if (newLevel > currentLevel) {
                Spacer(Modifier.height(Spacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("🎉 Level Up to $newLevel!", style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ), color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun XpBreakdownItem(label: String, xp: Int, icon: String) {
    Column(
        modifier = Modifier.width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(Spacing.xs))
        Text("+$xp", style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold
        ), color = MaterialTheme.colorScheme.tertiary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  LEVEL UP CELEBRATION — Full-screen overlay + badge reveal + unlocks list
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun LevelUpCelebration(
    reward: LevelUpReward,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = remember { mutableStateOf(true) }

    if (!visible.value) return

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .clickable { onDismiss() }
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    reward.badgeIcon,
                    style = MaterialTheme.typography.displayLarge
                )

                Spacer(Modifier.height(Spacing.md))

                Text(
                    "LEVEL UP!",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    "Level ${reward.newLevel} — ${reward.title}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Spacing.lg))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+${reward.xpReward} XP", style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ), color = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(Spacing.sm))
                    Text("🎁", style = MaterialTheme.typography.headlineMedium)
                }

                Spacer(Modifier.height(Spacing.lg))

                if (reward.unlocks.isNotEmpty()) {
                    Text("New Unlocks:", style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ), color = MaterialTheme.colorScheme.onSurface)

                    Spacer(Modifier.height(Spacing.sm))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        reward.unlocks.forEach { unlock ->
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✨", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.width(Spacing.xs))
                                Text(unlock, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(Spacing.xl))

                Button(
                    onClick = {
                        visible.value = false
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Continue", style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    ))
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  ACHIEVEMENT GALLERY SCREEN — Grid with categories, filters, progress rings
// ════════════════════════════════════════════════════════════════════════════

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AchievementGalleryScreen(
    achievements: List<Achievement>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCategory = remember { mutableStateOf<AchievementCategory?>(null) }

    val filteredAchievements = achievements.filter { achievement ->
        selectedCategory.value == null || achievement.category == selectedCategory.value
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        TopAppBar(
            title = { Text("Achievements", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            contentPadding = PaddingValues(horizontal = Spacing.md)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory.value == null,
                    onClick = { selectedCategory.value = null },
                    label = { Text("All") }
                )
            }
            AchievementCategory.entries.forEach { category ->
                item {
                    FilterChip(
                        selected = selectedCategory.value == category,
                        onClick = { selectedCategory.value = category },
                        label = { Text("${category.icon} ${category.label}") }
                    )
                }
            }
        }

        val unlockedCount = achievements.count { it.isUnlocked }
        val totalCount = achievements.size
        val progress = if (totalCount > 0) unlockedCount.toFloat() / totalCount else 0f

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("$unlockedCount / $totalCount Achievements", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.xs))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Text("${(progress * 100).toInt()}% Complete", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            contentPadding = PaddingValues(vertical = Spacing.md)
        ) {
            items(filteredAchievements.size) { idx ->
                val achievement = filteredAchievements[idx]
                AchievementCard(achievement = achievement)
            }
        }
    }
}
