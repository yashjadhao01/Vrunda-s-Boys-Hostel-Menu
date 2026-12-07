package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.MessRepository
import com.example.model.DayMenu
import com.example.model.DefaultMessData
import com.example.model.LiveTimerSnapshot
import com.example.model.MealType
import com.example.model.MessTimings
import com.example.model.MessTimerEngine
import com.example.model.OWNER_ADMIN_EMAIL
import com.example.model.SlotPhase
import com.example.model.formatCountdownCompact
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessDashboardScreen(
    currentUserId: String,
    currentUserEmail: String?,
    isEmailVerified: Boolean
) {
    val viewModel: MessViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MessViewModel(
                    repository = MessRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val weeklyMenuUi by viewModel.weeklyMenuState.collectAsStateWithLifecycle()
    val timingsUi by viewModel.timingsState.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val selectedDayId by viewModel.selectedDayId.collectAsStateWithLifecycle()
    val liveTimer by viewModel.liveTimerState.collectAsStateWithLifecycle()
    val editFeedback by viewModel.editFeedback.collectAsStateWithLifecycle()

    val weeklyMenu = (weeklyMenuUi as? UiState.Success)?.data ?: DefaultMessData.weeklyMenu
    val timings = (timingsUi as? UiState.Success)?.data ?: DefaultMessData.defaultTimings
    val todayDayId = remember { MessTimerEngine.currentDayIdAndSeconds().first }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var editingDay by remember { mutableStateOf<DayMenu?>(null) }
    var showEditTimings by remember { mutableStateOf(false) }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(editFeedback) {
        when (val fb = editFeedback) {
            is EditFeedback.Success -> {
                editingDay = null
                showEditTimings = false
                snackbarHostState.showSnackbar(fb.message)
                viewModel.clearEditFeedback()
            }
            is EditFeedback.Error -> {
                snackbarHostState.showSnackbar(fb.message)
                viewModel.clearEditFeedback()
            }
            else -> Unit
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timings.hostelName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOwner) "Owner Admin Mode" else "Student Live View",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .minimumInteractiveComponentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.VerifiedUser,
                            contentDescription = if (isOwner) "Owner Admin" else "Verified Member",
                            tint = if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { signOut(credentialManager = credentialManager, scope = scope) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.Timer else Icons.Outlined.Timer,
                            contentDescription = "Today & Timer"
                        )
                    },
                    label = { Text("Today") },
                    modifier = Modifier.testTag("nav_today")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = "Weekly Menu"
                        )
                    },
                    label = { Text("Weekly") },
                    modifier = Modifier.testTag("nav_weekly")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Rounded.Schedule else Icons.Outlined.Schedule,
                            contentDescription = "Timings & Owner"
                        )
                    },
                    label = { Text("Timings") },
                    modifier = Modifier.testTag("nav_timings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> TodayTimerTab(
                        liveTimer = liveTimer,
                        todayMenu = weeklyMenu.firstOrNull { it.id == todayDayId }
                            ?: DefaultMessData.menuById(todayDayId),
                        timings = timings,
                        isOwner = isOwner,
                        onEditToday = { day -> editingDay = day }
                    )
                    1 -> WeeklyMenuTab(
                        weeklyMenu = weeklyMenu,
                        selectedDayId = selectedDayId,
                        todayDayId = todayDayId,
                        timings = timings,
                        liveTimer = liveTimer,
                        isOwner = isOwner,
                        onSelectDay = viewModel::selectDay,
                        onEditDay = { day -> editingDay = day }
                    )
                    else -> TimingsAndOwnerTab(
                        timings = timings,
                        liveTimer = liveTimer,
                        isOwner = isOwner,
                        currentUserEmail = currentUserEmail,
                        isSaving = editFeedback is EditFeedback.Saving,
                        onEditTimings = { showEditTimings = true },
                        onEditWeeklyMenu = { selectedTab = 1 },
                        onSyncDefaults = viewModel::syncDefaultMenuToCloud
                    )
                }
            }
        }
    }

    if (editingDay != null && isOwner) {
        EditDayMenuSheet(
            dayMenu = editingDay!!,
            isSaving = editFeedback is EditFeedback.Saving,
            onDismiss = { editingDay = null },
            onSave = { b, l, t, d, note ->
                viewModel.saveDayMenu(editingDay!!, b, l, t, d, note)
            }
        )
    }

    if (showEditTimings && isOwner) {
        EditTimingsSheet(
            currentTimings = timings,
            isSaving = editFeedback is EditFeedback.Saving,
            onDismiss = { showEditTimings = false },
            onSave = { updated -> viewModel.saveMessTimings(updated) }
        )
    }
}

@Composable
private fun TodayTimerTab(
    liveTimer: LiveTimerSnapshot,
    todayMenu: DayMenu,
    timings: MessTimings,
    isOwner: Boolean,
    onEditToday: (DayMenu) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LiveMealTimerHeroCard(snapshot = liveTimer)
        }

        item {
            DailyTimelineStrip(
                slotStatuses = liveTimer.slotStatuses,
                timings = timings
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${todayMenu.dayOfWeek}'s Menu",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (isOwner) {
                    OutlinedButton(
                        onClick = { onEditToday(todayMenu) },
                        modifier = Modifier.testTag("edit_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Today")
                    }
                }
            }
        }

        if (!todayMenu.specialNote.isNullOrBlank()) {
            item {
                SpecialNoteBanner(note = todayMenu.specialNote)
            }
        }

        MealType.entries.forEach { meal ->
            item(key = "today_${meal.name}") {
                val slotStatus = liveTimer.slotStatuses.firstOrNull { it.mealType == meal }
                MealTemplateCard(
                    mealType = meal,
                    timingRange = timings.formattedRange(meal),
                    dishes = todayMenu.dishItemsFor(meal),
                    slotStatus = slotStatus,
                    isOwner = isOwner,
                    onEditClick = { onEditToday(todayMenu) }
                )
            }
        }
    }
}

@Composable
private fun WeeklyMenuTab(
    weeklyMenu: List<DayMenu>,
    selectedDayId: String,
    todayDayId: String,
    timings: MessTimings,
    liveTimer: LiveTimerSnapshot,
    isOwner: Boolean,
    onSelectDay: (String) -> Unit,
    onEditDay: (DayMenu) -> Unit
) {
    val selectedDay = weeklyMenu.firstOrNull { it.id == selectedDayId } ?: weeklyMenu.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "7-Day Mess Menu",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                WeekdaySelectorRow(
                    days = weeklyMenu,
                    selectedDayId = selectedDay.id,
                    todayDayId = todayDayId,
                    onSelectDay = onSelectDay
                )
            }
        }

        item {
            AnimatedContent(
                targetState = selectedDay,
                transitionSpec = {
                    (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 5 } + fadeOut())
                },
                label = "day_menu_transition"
            ) { day ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = day.dayOfWeek,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (day.id == todayDayId) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (isOwner) {
                            Button(
                                onClick = { onEditDay(day) },
                                modifier = Modifier.testTag("edit_selected_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update ${day.dayOfWeek.take(3)}")
                            }
                        }
                    }

                    if (!day.specialNote.isNullOrBlank()) {
                        SpecialNoteBanner(note = day.specialNote)
                    }

                    MealType.entries.forEach { meal ->
                        val slotStatus = if (day.id == todayDayId) {
                            liveTimer.slotStatuses.firstOrNull { it.mealType == meal }
                        } else {
                            null
                        }
                        MealTemplateCard(
                            mealType = meal,
                            timingRange = timings.formattedRange(meal),
                            dishes = day.dishItemsFor(meal),
                            slotStatus = slotStatus,
                            isOwner = isOwner,
                            onEditClick = { onEditDay(day) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimingsAndOwnerTab(
    timings: MessTimings,
    liveTimer: LiveTimerSnapshot,
    isOwner: Boolean,
    currentUserEmail: String?,
    isSaving: Boolean,
    onEditTimings: () -> Unit,
    onEditWeeklyMenu: () -> Unit,
    onSyncDefaults: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Official Timing Poster Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(
                                text = timings.hostelName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "{ Mess Timing Schedule }",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        liveTimer.slotStatuses.forEach { slot ->
                            val (chipBg, chipText) = mealChipColors(slot.mealType)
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
                                            .background(chipBg, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = mealIcon(slot.mealType),
                                            contentDescription = null,
                                            tint = chipText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = slot.mealType.label,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = timings.formattedRange(slot.mealType),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    color = if (slot.phase == SlotPhase.LIVE) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    val label = when (slot.phase) {
                                        SlotPhase.LIVE -> "Ends ${formatCountdownCompact(slot.remainingSeconds)}"
                                        SlotPhase.UPCOMING -> "In ${formatCountdownCompact(slot.remainingSeconds)}"
                                        SlotPhase.COMPLETED -> "Done"
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (slot.phase == SlotPhase.LIVE) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Owner Controls / Access Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (isOwner) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = if (isOwner) "Owner Controls Unlocked" else "Read-Only Student Access",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Signed in as ${currentUserEmail ?: "Hostel Member"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AnimatedVisibility(visible = isOwner) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Only your verified owner account ($OWNER_ADMIN_EMAIL) can edit the weekly menu and mess timings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = onEditTimings,
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_edit_timings_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Update Breakfast / Lunch / Tea / Dinner Timings")
                            }
                            OutlinedButton(
                                onClick = onEditWeeklyMenu,
                                enabled = !isSaving,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Edit Any Weekday Menu")
                            }
                            OutlinedButton(
                                onClick = onSyncDefaults,
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sync_default_menu_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isSaving) "Syncing..." else "Publish Default PDF Menu to Cloud")
                            }
                        }
                    }

                    AnimatedVisibility(visible = !isOwner) {
                        Text(
                            text = "Menu and timing edits are restricted exclusively to the hostel owner ($OWNER_ADMIN_EMAIL). Any updates published by the owner appear here automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecialNoteBanner(note: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
