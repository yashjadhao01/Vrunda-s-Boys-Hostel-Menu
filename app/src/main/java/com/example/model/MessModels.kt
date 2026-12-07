package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Calendar
import java.util.Locale

const val HOSTEL_ID = "vrunda_boys_hostel"
const val OWNER_ADMIN_EMAIL = "yashjadhao8151@gmail.com"
const val MESS_CONFIG_DOC_ID = "timings"

@Keep
@IgnoreExtraProperties
data class DayMenu(
    @DocumentId val id: String = "",
    val hostelId: String = HOSTEL_ID,
    val dayOfWeek: String = "",
    val dayOrder: Long = 1L,
    val breakfast: String = "",
    val lunch: String = "",
    val tea: String = "",
    val dinner: String = "",
    val specialNote: String? = null,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun dishItemsFor(mealType: MealType): List<String> {
        val raw = when (mealType) {
            MealType.BREAKFAST -> breakfast
            MealType.LUNCH -> lunch
            MealType.TEA -> tea.ifBlank { "Hot Masala Chai & Refreshments" }
            MealType.DINNER -> dinner
        }
        return raw.split("+", "/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}

@Keep
@IgnoreExtraProperties
data class MessTimings(
    @DocumentId val id: String = "",
    val hostelName: String = "Vrunda's Boys Hostel",
    val breakfastStartMin: Long = 7 * 60L,
    val breakfastEndMin: Long = 9 * 60L,
    val lunchStartMin: Long = 12 * 60L,
    val lunchEndMin: Long = 14 * 60L + 30L,
    val teaStartMin: Long = 16 * 60L,
    val teaEndMin: Long = 18 * 60L,
    val dinnerStartMin: Long = 19 * 60L,
    val dinnerEndMin: Long = 21 * 60L,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun windowFor(mealType: MealType): Pair<Int, Int> = when (mealType) {
        MealType.BREAKFAST -> breakfastStartMin.toInt() to breakfastEndMin.toInt()
        MealType.LUNCH -> lunchStartMin.toInt() to lunchEndMin.toInt()
        MealType.TEA -> teaStartMin.toInt() to teaEndMin.toInt()
        MealType.DINNER -> dinnerStartMin.toInt() to dinnerEndMin.toInt()
    }

    fun formattedRange(mealType: MealType): String {
        val (start, end) = windowFor(mealType)
        return "${formatMinutesAmPm(start)} – ${formatMinutesAmPm(end)}"
    }
}

enum class MealType(val label: String, val shortLabel: String) {
    BREAKFAST("Breakfast", "Morning"),
    LUNCH("Lunch", "Afternoon"),
    TEA("Tea", "Evening"),
    DINNER("Dinner", "Night")
}

enum class SlotPhase {
    COMPLETED,
    LIVE,
    UPCOMING
}

data class MealSlotStatus(
    val mealType: MealType,
    val startMin: Int,
    val endMin: Int,
    val phase: SlotPhase,
    val remainingSeconds: Long,
    val progressFraction: Float,
    val menuSummary: String
)

data class LiveTimerSnapshot(
    val isLiveNow: Boolean,
    val primaryMeal: MealType,
    val primaryMenuText: String,
    val primaryWindowLabel: String,
    val remainingSeconds: Long,
    val progressFraction: Float,
    val startsTomorrow: Boolean,
    val secondaryMeal: MealType,
    val secondaryCountdownSeconds: Long,
    val secondaryStartsTomorrow: Boolean,
    val slotStatuses: List<MealSlotStatus>,
    val currentTimeLabel: String,
    val todayDayName: String
)

object MessTimerEngine {
    private const val SECONDS_IN_DAY = 24 * 3600L

    fun currentDayIdAndSeconds(): Pair<String, Long> {
        val cal = Calendar.getInstance()
        val dayId = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "monday"
            Calendar.TUESDAY -> "tuesday"
            Calendar.WEDNESDAY -> "wednesday"
            Calendar.THURSDAY -> "thursday"
            Calendar.FRIDAY -> "friday"
            Calendar.SATURDAY -> "saturday"
            else -> "sunday"
        }
        val secondOfDay = (cal.get(Calendar.HOUR_OF_DAY) * 3600L) +
            (cal.get(Calendar.MINUTE) * 60L) +
            cal.get(Calendar.SECOND)
        return dayId to secondOfDay
    }

    fun nextDayId(currentDayId: String): String = when (currentDayId) {
        "monday" -> "tuesday"
        "tuesday" -> "wednesday"
        "wednesday" -> "thursday"
        "thursday" -> "friday"
        "friday" -> "saturday"
        "saturday" -> "sunday"
        else -> "monday"
    }

    fun compute(
        nowSec: Long,
        todayDayId: String,
        timings: MessTimings,
        weeklyMenu: List<DayMenu>
    ): LiveTimerSnapshot {
        val todayMenu = weeklyMenu.firstOrNull { it.id == todayDayId }
            ?: DefaultMessData.menuById(todayDayId)
        val tomorrowId = nextDayId(todayDayId)
        val tomorrowMenu = weeklyMenu.firstOrNull { it.id == tomorrowId }
            ?: DefaultMessData.menuById(tomorrowId)

        val slots = MealType.entries.map { meal ->
            val (startMin, endMin) = timings.windowFor(meal)
            val startSec = startMin * 60L
            val endSec = endMin * 60L
            val menuText = menuSummaryFor(meal, todayMenu)
            when {
                nowSec in startSec until endSec -> {
                    val total = (endSec - startSec).coerceAtLeast(1L)
                    val elapsed = nowSec - startSec
                    MealSlotStatus(
                        mealType = meal,
                        startMin = startMin,
                        endMin = endMin,
                        phase = SlotPhase.LIVE,
                        remainingSeconds = endSec - nowSec,
                        progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                        menuSummary = menuText
                    )
                }
                nowSec < startSec -> {
                    MealSlotStatus(
                        mealType = meal,
                        startMin = startMin,
                        endMin = endMin,
                        phase = SlotPhase.UPCOMING,
                        remainingSeconds = startSec - nowSec,
                        progressFraction = 0f,
                        menuSummary = menuText
                    )
                }
                else -> {
                    MealSlotStatus(
                        mealType = meal,
                        startMin = startMin,
                        endMin = endMin,
                        phase = SlotPhase.COMPLETED,
                        remainingSeconds = 0L,
                        progressFraction = 1f,
                        menuSummary = menuText
                    )
                }
            }
        }

        val liveSlot = slots.firstOrNull { it.phase == SlotPhase.LIVE }
        val nextTodaySlot = slots.firstOrNull { it.phase == SlotPhase.UPCOMING }

        return if (liveSlot != null) {
            val nextMeal: MealType
            val nextCountdown: Long
            val nextTomorrow: Boolean
            if (nextTodaySlot != null) {
                nextMeal = nextTodaySlot.mealType
                nextCountdown = nextTodaySlot.remainingSeconds
                nextTomorrow = false
            } else {
                // Dinner is live; next is tomorrow's breakfast
                val breakfastStartSec = timings.breakfastStartMin * 60L
                nextMeal = MealType.BREAKFAST
                nextCountdown = (SECONDS_IN_DAY - nowSec) + breakfastStartSec
                nextTomorrow = true
            }
            LiveTimerSnapshot(
                isLiveNow = true,
                primaryMeal = liveSlot.mealType,
                primaryMenuText = liveSlot.menuSummary,
                primaryWindowLabel = timings.formattedRange(liveSlot.mealType),
                remainingSeconds = liveSlot.remainingSeconds,
                progressFraction = liveSlot.progressFraction,
                startsTomorrow = false,
                secondaryMeal = nextMeal,
                secondaryCountdownSeconds = nextCountdown,
                secondaryStartsTomorrow = nextTomorrow,
                slotStatuses = slots,
                currentTimeLabel = formatMinutesAmPm((nowSec / 60L).toInt()),
                todayDayName = todayMenu.dayOfWeek
            )
        } else {
            // Between meals or before breakfast / after dinner
            val targetMeal: MealType
            val targetStartSec: Long
            val prevEndSec: Long
            val startsTomorrow: Boolean
            val targetMenuText: String

            if (nextTodaySlot != null) {
                targetMeal = nextTodaySlot.mealType
                targetStartSec = nextTodaySlot.startMin * 60L
                startsTomorrow = false
                targetMenuText = nextTodaySlot.menuSummary
                val idx = MealType.entries.indexOf(targetMeal)
                prevEndSec = if (idx > 0) {
                    timings.windowFor(MealType.entries[idx - 1]).second * 60L
                } else {
                    (timings.dinnerEndMin * 60L) - SECONDS_IN_DAY
                }
            } else {
                targetMeal = MealType.BREAKFAST
                targetStartSec = SECONDS_IN_DAY + (timings.breakfastStartMin * 60L)
                prevEndSec = timings.dinnerEndMin * 60L
                startsTomorrow = true
                targetMenuText = menuSummaryFor(MealType.BREAKFAST, tomorrowMenu)
            }

            val remaining = (targetStartSec - nowSec).coerceAtLeast(0L)
            val waitSpan = (targetStartSec - prevEndSec).coerceAtLeast(1L)
            val waited = (nowSec - prevEndSec).coerceIn(0L, waitSpan)
            val waitProgress = (waited.toFloat() / waitSpan.toFloat()).coerceIn(0f, 1f)

            val afterTargetMeal = MealType.entries[(MealType.entries.indexOf(targetMeal) + 1) % MealType.entries.size]
            val afterTargetTomorrow = startsTomorrow || (targetMeal == MealType.DINNER)
            val afterStartSec = if (afterTargetMeal == MealType.BREAKFAST && targetMeal == MealType.DINNER) {
                SECONDS_IN_DAY + timings.breakfastStartMin * 60L
            } else if (startsTomorrow) {
                SECONDS_IN_DAY + timings.windowFor(afterTargetMeal).first * 60L
            } else {
                timings.windowFor(afterTargetMeal).first * 60L
            }

            LiveTimerSnapshot(
                isLiveNow = false,
                primaryMeal = targetMeal,
                primaryMenuText = targetMenuText,
                primaryWindowLabel = timings.formattedRange(targetMeal),
                remainingSeconds = remaining,
                progressFraction = waitProgress,
                startsTomorrow = startsTomorrow,
                secondaryMeal = afterTargetMeal,
                secondaryCountdownSeconds = (afterStartSec - nowSec).coerceAtLeast(0L),
                secondaryStartsTomorrow = afterTargetTomorrow,
                slotStatuses = slots,
                currentTimeLabel = formatMinutesAmPm((nowSec / 60L).toInt()),
                todayDayName = todayMenu.dayOfWeek
            )
        }
    }

    private fun menuSummaryFor(meal: MealType, menu: DayMenu): String = when (meal) {
        MealType.BREAKFAST -> menu.breakfast
        MealType.LUNCH -> menu.lunch
        MealType.TEA -> menu.tea.ifBlank { "Hot Masala Chai & Evening Refreshments" }
        MealType.DINNER -> menu.dinner
    }
}

fun formatMinutesAmPm(totalMinutes: Int): String {
    val normalized = totalMinutes.coerceIn(0, 1439)
    val hour24 = normalized / 60
    val minute = normalized % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
}

fun formatCountdownHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatCountdownCompact(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}
