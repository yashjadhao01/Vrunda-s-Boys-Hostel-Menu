package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DayMenu
import com.example.model.LiveTimerSnapshot
import com.example.model.MealSlotStatus
import com.example.model.MealType
import com.example.model.MessTimings
import com.example.model.SlotPhase
import com.example.model.formatCountdownCompact
import com.example.model.formatCountdownHms
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MealAccents

fun mealGradientColors(mealType: MealType): Pair<Color, Color> = when (mealType) {
    MealType.BREAKFAST -> MealAccents.BreakfastStart to MealAccents.BreakfastEnd
    MealType.LUNCH -> MealAccents.LunchStart to MealAccents.LunchEnd
    MealType.TEA -> MealAccents.TeaStart to MealAccents.TeaEnd
    MealType.DINNER -> MealAccents.DinnerStart to MealAccents.DinnerEnd
}

fun mealChipColors(mealType: MealType): Pair<Color, Color> = when (mealType) {
    MealType.BREAKFAST -> MealAccents.BreakfastChipBg to MealAccents.BreakfastChipText
    MealType.LUNCH -> MealAccents.LunchChipBg to MealAccents.LunchChipText
    MealType.TEA -> MealAccents.TeaChipBg to MealAccents.TeaChipText
    MealType.DINNER -> MealAccents.DinnerChipBg to MealAccents.DinnerChipText
}

fun mealIcon(mealType: MealType): ImageVector = when (mealType) {
    MealType.BREAKFAST -> Icons.Rounded.WbSunny
    MealType.LUNCH -> Icons.Rounded.Restaurant
    MealType.TEA -> Icons.Rounded.LocalCafe
    MealType.DINNER -> Icons.Rounded.NightsStay
}

@Composable
fun LiveMealTimerHeroCard(
    snapshot: LiveTimerSnapshot,
    modifier: Modifier = Modifier
) {
    val (targetStart, targetEnd) = mealGradientColors(snapshot.primaryMeal)
    val startColor by animateColorAsState(
        targetValue = targetStart,
        animationSpec = tween(600),
        label = "hero_grad_start"
    )
    val endColor by animateColorAsState(
        targetValue = targetEnd,
        animationSpec = tween(600),
        label = "hero_grad_end"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "timer_ring_progress"
    )

    val pulse = rememberInfiniteTransition(label = "live_dot")
    val dotScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_timer_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(startColor, endColor),
                        start = Offset(0f, 0f),
                        end = Offset(1000f, 1000f)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Header row: status pill + live clock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (snapshot.isLiveNow) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .scale(dotScale)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4ADE80))
                                )
                                Text(
                                    text = "${snapshot.primaryMeal.label.uppercase()} LIVE NOW",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                val dayTag = if (snapshot.startsTomorrow) "TOMORROW" else "NEXT UP"
                                Text(
                                    text = "$dayTag • ${snapshot.primaryMeal.label.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${snapshot.todayDayName.take(3)} • ${snapshot.currentTimeLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Ring & Big Countdown Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 9.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = Color.White.copy(alpha = 0.25f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = mealIcon(snapshot.primaryMeal),
                            contentDescription = snapshot.primaryMeal.label,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (snapshot.isLiveNow) {
                                "Time remaining to end"
                            } else {
                                if (snapshot.startsTomorrow) "Starts tomorrow in" else "Starts in"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatCountdownHms(snapshot.remainingSeconds),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum",
                                fontSize = 34.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = "${snapshot.primaryMeal.label} (${snapshot.primaryWindowLabel})",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // Menu preview inside hero
                Surface(
                    color = Color.Black.copy(alpha = 0.18f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (snapshot.isLiveNow) {
                                "Serving right now"
                            } else {
                                if (snapshot.startsTomorrow) "Tomorrow's ${snapshot.primaryMeal.label} menu"
                                else "Upcoming ${snapshot.primaryMeal.label} menu"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = snapshot.primaryMenuText,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }

                // Secondary upcoming countdown pill
                Surface(
                    color = Color.White.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (snapshot.secondaryStartsTomorrow) {
                                "Tomorrow • ${snapshot.secondaryMeal.label}"
                            } else {
                                "Next • ${snapshot.secondaryMeal.label}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Starts in ${formatCountdownCompact(snapshot.secondaryCountdownSeconds)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyTimelineStrip(
    slotStatuses: List<MealSlotStatus>,
    timings: MessTimings,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "All-Day Meal Timers",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slotStatuses.chunked(2).forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowSlots.forEach { slot ->
                        MealTimingTile(
                            slot = slot,
                            rangeLabel = timings.formattedRange(slot.mealType),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealTimingTile(
    slot: MealSlotStatus,
    rangeLabel: String,
    modifier: Modifier = Modifier
) {
    val (accentStart, _) = mealGradientColors(slot.mealType)
    val (chipBg, chipText) = mealChipColors(slot.mealType)
    val isLive = slot.phase == SlotPhase.LIVE
    val borderStroke = if (isLive) BorderStroke(2.dp, accentStart) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

    Card(
        modifier = modifier.testTag("timer_slot_${slot.mealType.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLive) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = mealIcon(slot.mealType),
                        contentDescription = null,
                        tint = chipText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                when (slot.phase) {
                    SlotPhase.LIVE -> {
                        Surface(
                            color = accentStart,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    SlotPhase.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SlotPhase.UPCOMING -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "SOON",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = slot.mealType.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val statusText = when (slot.phase) {
                SlotPhase.LIVE -> "Ends in ${formatCountdownCompact(slot.remainingSeconds)}"
                SlotPhase.UPCOMING -> "Starts in ${formatCountdownCompact(slot.remainingSeconds)}"
                SlotPhase.COMPLETED -> "Done for today"
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = when (slot.phase) {
                    SlotPhase.LIVE -> accentStart
                    SlotPhase.UPCOMING -> MaterialTheme.colorScheme.primary
                    SlotPhase.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.Bold
            )

            if (slot.phase == SlotPhase.LIVE) {
                LinearProgressIndicator(
                    progress = { slot.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentStart,
                    trackColor = chipBg
                )
            }
        }
    }
}

@Composable
fun WeekdaySelectorRow(
    days: List<DayMenu>,
    selectedDayId: String,
    todayDayId: String,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        days.forEach { day ->
            val selected = day.id == selectedDayId
            val isToday = day.id == todayDayId
            val bgColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(220),
                label = "day_pill_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(220),
                label = "day_pill_fg"
            )
            val elevation by animateDpAsState(
                targetValue = if (selected) 5.dp else 1.dp,
                label = "day_pill_elev"
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bgColor,
                shadowElevation = elevation,
                border = if (!selected && isToday) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else if (!selected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                } else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectDay(day.id) }
                    .testTag("day_pill_${day.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = day.dayOfWeek.take(3).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (isToday) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White else MaterialTheme.colorScheme.primary
                                )
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealTemplateCard(
    mealType: MealType,
    timingRange: String,
    dishes: List<String>,
    slotStatus: MealSlotStatus?,
    isOwner: Boolean,
    onEditClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val (gradStart, gradEnd) = mealGradientColors(mealType)
    val (chipBg, chipText) = mealChipColors(mealType)
    val isLive = slotStatus?.phase == SlotPhase.LIVE

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("meal_card_${mealType.name.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isLive) BorderStroke(2.dp, gradStart) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLive) 6.dp else 2.dp)
    ) {
        Column {
            // Vibrant color header bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(gradStart, gradEnd)))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = mealIcon(mealType),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = mealType.label,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = timingRange,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (slotStatus != null) {
                            val badgeLabel = when (slotStatus.phase) {
                                SlotPhase.LIVE -> "Ends ${formatCountdownCompact(slotStatus.remainingSeconds)}"
                                SlotPhase.UPCOMING -> "In ${formatCountdownCompact(slotStatus.remainingSeconds)}"
                                SlotPhase.COMPLETED -> "Served"
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (isOwner && onEditClick != null) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_menu_${mealType.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${mealType.label}",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Dish chips body
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dishes.forEach { dish ->
                    Surface(
                        color = chipBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = dish,
                            style = MaterialTheme.typography.labelLarge,
                            color = chipText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
