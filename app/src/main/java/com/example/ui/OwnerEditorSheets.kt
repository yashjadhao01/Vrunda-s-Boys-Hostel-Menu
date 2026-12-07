package com.example.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DayMenu
import com.example.model.MessTimings
import com.example.model.formatMinutesAmPm

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDayMenuSheet(
    dayMenu: DayMenu,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (breakfast: String, lunch: String, tea: String, dinner: String, specialNote: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var breakfast by remember(dayMenu.id) { mutableStateOf(dayMenu.breakfast) }
    var lunch by remember(dayMenu.id) { mutableStateOf(dayMenu.lunch) }
    var tea by remember(dayMenu.id) { mutableStateOf(dayMenu.tea) }
    var dinner by remember(dayMenu.id) { mutableStateOf(dayMenu.dinner) }
    var specialNote by remember(dayMenu.id) { mutableStateOf(dayMenu.specialNote.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit ${dayMenu.dayOfWeek} Menu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Owner-only update • Separate multiple dishes with '+' to show colorful dish chips.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = breakfast,
                onValueChange = { if (it.length <= 400) breakfast = it },
                label = { Text("Breakfast") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_breakfast_input"),
                minLines = 2,
                maxLines = 3
            )

            OutlinedTextField(
                value = lunch,
                onValueChange = { if (it.length <= 400) lunch = it },
                label = { Text("Lunch") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_lunch_input"),
                minLines = 2,
                maxLines = 4
            )

            OutlinedTextField(
                value = tea,
                onValueChange = { if (it.length <= 300) tea = it },
                label = { Text("Evening Tea / Snacks (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_tea_input"),
                maxLines = 2
            )

            OutlinedTextField(
                value = dinner,
                onValueChange = { if (it.length <= 400) dinner = it },
                label = { Text("Dinner") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_dinner_input"),
                minLines = 2,
                maxLines = 4
            )

            OutlinedTextField(
                value = specialNote,
                onValueChange = { if (it.length <= 200) specialNote = it },
                label = { Text("Special Notice (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_note_input"),
                maxLines = 2
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val b = breakfast.trim()
                    val l = lunch.trim()
                    val d = dinner.trim()
                    when {
                        b.isEmpty() -> validationError = "Breakfast cannot be empty."
                        l.isEmpty() -> validationError = "Lunch cannot be empty."
                        d.isEmpty() -> validationError = "Dinner cannot be empty."
                        else -> {
                            validationError = null
                            onSave(b, l, tea.trim(), d, specialNote.trim().ifEmpty { null })
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_day_menu_button")
            ) {
                Icon(imageVector = Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text(if (isSaving) "Publishing..." else "Publish ${dayMenu.dayOfWeek} Menu")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTimingsSheet(
    currentTimings: MessTimings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (MessTimings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bStart by remember(currentTimings) { mutableIntStateOf(currentTimings.breakfastStartMin.toInt()) }
    var bEnd by remember(currentTimings) { mutableIntStateOf(currentTimings.breakfastEndMin.toInt()) }
    var lStart by remember(currentTimings) { mutableIntStateOf(currentTimings.lunchStartMin.toInt()) }
    var lEnd by remember(currentTimings) { mutableIntStateOf(currentTimings.lunchEndMin.toInt()) }
    var tStart by remember(currentTimings) { mutableIntStateOf(currentTimings.teaStartMin.toInt()) }
    var tEnd by remember(currentTimings) { mutableIntStateOf(currentTimings.teaEndMin.toInt()) }
    var dStart by remember(currentTimings) { mutableIntStateOf(currentTimings.dinnerStartMin.toInt()) }
    var dEnd by remember(currentTimings) { mutableIntStateOf(currentTimings.dinnerEndMin.toInt()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Update Mess Timings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tap any time button to adjust the live countdown windows for Breakfast, Lunch, Tea & Dinner.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TimingSlotEditorRow(
                label = "Breakfast",
                startMin = bStart,
                endMin = bEnd,
                onStartChange = { bStart = it },
                onEndChange = { bEnd = it }
            )
            TimingSlotEditorRow(
                label = "Lunch",
                startMin = lStart,
                endMin = lEnd,
                onStartChange = { lStart = it },
                onEndChange = { lEnd = it }
            )
            TimingSlotEditorRow(
                label = "Tea",
                startMin = tStart,
                endMin = tEnd,
                onStartChange = { tStart = it },
                onEndChange = { tEnd = it }
            )
            TimingSlotEditorRow(
                label = "Dinner",
                startMin = dStart,
                endMin = dEnd,
                onStartChange = { dStart = it },
                onEndChange = { dEnd = it }
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    when {
                        bEnd <= bStart -> validationError = "Breakfast end time must be after start time."
                        lStart < bEnd -> validationError = "Lunch must start at or after Breakfast ends."
                        lEnd <= lStart -> validationError = "Lunch end time must be after start time."
                        tStart < lEnd -> validationError = "Tea must start at or after Lunch ends."
                        tEnd <= tStart -> validationError = "Tea end time must be after start time."
                        dStart < tEnd -> validationError = "Dinner must start at or after Tea ends."
                        dEnd <= dStart -> validationError = "Dinner end time must be after start time."
                        else -> {
                            validationError = null
                            onSave(
                                currentTimings.copy(
                                    breakfastStartMin = bStart.toLong(),
                                    breakfastEndMin = bEnd.toLong(),
                                    lunchStartMin = lStart.toLong(),
                                    lunchEndMin = lEnd.toLong(),
                                    teaStartMin = tStart.toLong(),
                                    teaEndMin = tEnd.toLong(),
                                    dinnerStartMin = dStart.toLong(),
                                    dinnerEndMin = dEnd.toLong()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_timings_button")
            ) {
                Icon(imageVector = Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text(if (isSaving) "Saving..." else "Save Mess Timings")
            }
        }
    }
}

@Composable
private fun TimingSlotEditorRow(
    label: String,
    startMin: Int,
    endMin: Int,
    onStartChange: (Int) -> Unit,
    onEndChange: (Int) -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                onStartChange(hourOfDay * 60 + minute)
                            },
                            startMin / 60,
                            startMin % 60,
                            false
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("From ${formatMinutesAmPm(startMin)}")
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                onEndChange(hourOfDay * 60 + minute)
                            },
                            endMin / 60,
                            endMin % 60,
                            false
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("To ${formatMinutesAmPm(endMin)}")
                }
            }
        }
    }
}
