package com.health.lifeplus

import android.os.Bundle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.health.lifeplus.core.designsystem.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HealthActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = HealthStore(applicationContext)
        scheduleReminder(this, store)
        setContent { HealthApp(store, updateSystemBars = ::updateBars) }
    }
}

internal fun ComponentActivity.updateBars(dark: Boolean) {
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = !dark
        isAppearanceLightNavigationBars = !dark
    }
}

internal enum class Page {
    Today, Statistics, Insights, Sleep, Edit, Widgets, Items, Reminders
}

internal fun LocalDate.displayDate(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
internal fun LocalTime.displayTime(): String = format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@Composable
internal fun HealthApp(
    store: HealthStore,
    initialPage: Page = Page.Today,
    fixedDate: LocalDate? = null,
    previewTime: LocalTime? = null,
    updateSystemBars: (Boolean) -> Unit,
    onRenderReady: ((Page) -> Unit)? = null,
) {
    val context = LocalContext.current
    val prefs = store.preferences
    var route by rememberSaveable(initialPage) { mutableStateOf(initialPage.name) }
    var detailReturn by rememberSaveable { mutableStateOf(Page.Today.name) }
    var settingsReturn by rememberSaveable { mutableStateOf(Page.Today.name) }
    val page = Page.valueOf(route)
    var editingAccent by remember { mutableStateOf<Color?>(null) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    val today = fixedDate ?: currentDate
    var selectedDay by rememberSaveable { mutableStateOf<String?>(null) }
    val day = selectedDay?.let(LocalDate::parse) ?: today
    var datePicker by rememberSaveable { mutableStateOf(false) }
    var quickAdd by rememberSaveable { mutableStateOf(false) }
    var editHabit by rememberSaveable { mutableStateOf(Habit.Reading.name) }
    var logHabit by rememberSaveable { mutableStateOf<String?>(null) }
    var logId by rememberSaveable { mutableLongStateOf(0L) }
    var sleepId by rememberSaveable { mutableLongStateOf(0L) }
    var revision by remember { mutableIntStateOf(0) }
    var entryRevision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()

    LaunchedEffect(fixedDate) {
        if (fixedDate == null) while (true) {
            currentDate = LocalDate.now()
            delay(15_000)
        }
    }

    val counters = remember(revision) { dashboardOrder.map(store::counter) }
    val tracked = remember(revision, counters) { counters.filter { store.tracked(it.habit) } }
    val systemReduced = systemMotionDisabled()
    val appearance = remember(revision) {
        AppearancePreferences(
            presetId = LpPreset.valueOf(prefs.getString("preset", LpPreset.Sunset.name)!!),
            mode = LpMode.valueOf(prefs.getString("mode", LpMode.Dark.name)!!),
            contrast = if (prefs.getBoolean("high_contrast", false)) LpContrast.High else LpContrast.Standard,
            textSize = LpTextSize.valueOf(prefs.getString("text_size", LpTextSize.System.name)!!),
            reduceMotion = prefs.getBoolean("reduce_motion", false),
        )
    }
    val rangeStart = minOf(day.minusDays(370), today.minusDays(370))
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle, fixedDate) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && fixedDate == null) entryRevision++
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val request = Triple(rangeStart, today, entryRevision)
    var loaded by remember { mutableStateOf<Pair<Triple<LocalDate, LocalDate, Int>, List<HealthEntry>>?>(null) }
    LaunchedEffect(request) {
        try {
            val entries = withContext(Dispatchers.IO) { store.entries(rangeStart, today) }
            loaded = request to entries
        } catch (error: android.database.sqlite.SQLiteException) {
            val retry = snackbar.showSnackbar("Could not read your entries.", actionLabel = "Retry")
            if (retry == SnackbarResult.ActionPerformed) entryRevision++
        }
    }
    val allEntries = loaded?.second.orEmpty()
    val dayEntries = allEntries.filter { it.date == day }
    val loading = loaded?.first != request
    val editing = dayEntries.firstOrNull { it.id == logId }
    LaunchedEffect(page, loading) {
        if (!loading && onRenderReady != null) {
            withFrameNanos { }
            withFrameNanos { }
            onRenderReady(page)
        }
    }

    fun refresh() {
        revision++
        if (fixedDate != null) return
        scope.launch(Dispatchers.IO) {
            try {
                HealthWidget.refresh(context.applicationContext)
            } catch (error: RuntimeException) {
                android.util.Log.w("LifePlus", "Widget refresh failed", error)
            }
        }
    }

    fun mutate(message: String, undoable: Boolean = false, onSuccess: () -> Unit = {}, block: () -> (() -> Unit)?) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val undo = withContext(Dispatchers.IO) { block() }
                entryRevision++
                refresh()
                logHabit = null
                logId = 0
                onSuccess()
                if (undo != null && undoable) launch {
                    snackbar.currentSnackbarData?.dismiss()
                    if (snackbar.showSnackbar(message, "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                        try {
                            withContext(Dispatchers.IO) { undo() }
                            entryRevision++
                            refresh()
                        } catch (error: RuntimeException) {
                            snackbar.showSnackbar("Could not undo that change.")
                        }
                    }
                }
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                launch { snackbar.showSnackbar("Could not save your change. Try again.") }
            } finally {
                busy = false
            }
        }
    }

    fun navigate(next: Page) {
        if (next == page) return
        if (next == Page.Edit || next == Page.Sleep) detailReturn = route
        if (next == Page.Widgets && page !in listOf(Page.Items, Page.Reminders)) {
            settingsReturn = if (page == Page.Sleep) detailReturn.takeUnless { it == Page.Widgets.name } ?: Page.Today.name
                else route
        }
        route = next.name
    }

    fun back(): Unit {
        route = when (page) {
            Page.Edit, Page.Sleep -> detailReturn
            Page.Widgets -> settingsReturn
            Page.Items, Page.Reminders -> Page.Widgets.name
            else -> Page.Today.name
        }
    }

    fun editCounter(counter: Counter) {
        editHabit = counter.habit.name
        editingAccent = counterColors[counter.color]
        navigate(Page.Edit)
    }

    fun openSleep(id: Long = 0L) {
        sleepId = id
        quickAdd = false
        navigate(Page.Sleep)
    }

    fun openLog(habit: Habit, id: Long = 0L) {
        if (habit == Habit.Sleep && dayEntries.any { it.id == id && it.start != null }) {
            openSleep(id)
            return
        }
        logId = id
        logHabit = habit.name
        quickAdd = false
    }

    fun change(counter: Counter, direction: Int) {
        if (counter.habit == Habit.Sleep && direction > 0) {
            openSleep()
        } else if (!loading) {
            mutate("${counter.title} updated", undoable = true) {
                store.changeCounter(counter.habit, day, direction * counter.step)
            }
        }
    }

    BackHandler(page != Page.Today && page != Page.Edit, onBack = ::back)

    LifePlusTheme(appearance.copy(reduceMotion = appearance.reduceMotion || systemReduced), glossyControls = true) {
        val dark = LifePlus.colors.dark
        SideEffect { updateSystemBars(dark) }
        val haze = remember { HazeState() }
        val accent = if (page == Page.Edit) {
            editingAccent ?: counterColors[counters.first { it.habit.name == editHabit }.color]
        } else Gold
        val motion = LifePlus.motion
        val animatedAccent by animateColorAsState(accent, motion.transition(motion.highlight), label = "Backdrop accent")
        val atmospheric = atmosphereEnabled()
        val atmosphere = if (atmospheric) Atmosphere(page, animatedAccent, haze) else null
        val showNav = page in listOf(Page.Today, Page.Statistics, Page.Insights, Page.Sleep, Page.Widgets)
        val layoutSign = layoutMotionSign()
        val active = if (page == Page.Sleep) Page.Today else page
        CompositionLocalProvider(LocalAtmosphere provides atmosphere) {
            Box(Modifier.fillMaxSize()) {
                Crossfade(page, Modifier.matchParentSize().then(if (atmospheric) Modifier.haze(haze) else Modifier),
                    animationSpec = motion.transition(motion.routeEnter), label = "Page atmosphere") { shown ->
                    val surface = if (atmospheric) Atmosphere(shown, if (shown == Page.Edit) animatedAccent else Gold, haze) else null
                    CompositionLocalProvider(LocalAtmosphere provides surface) {
                        SunsetBackground(Modifier.fillMaxSize())
                    }
                }
                Scaffold(
                    Modifier.fillMaxSize().safeDrawingPadding(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showNav) SunsetNav(active, ::navigate, { quickAdd = true })
                    },
                    snackbarHost = { SnackbarHost(snackbar) },
                ) { padding ->
                    AnimatedContent(page, Modifier.fillMaxSize().padding(padding),
                        transitionSpec = { slideFade(motion, navigationDirection(initialState, targetState) * layoutSign) },
                        label = "Page transition",
                    ) { shown ->
                        holder.SaveableStateProvider(shown.name) {
                            Box(Modifier.fillMaxSize().outgoingLayer(shown != page), contentAlignment = Alignment.TopCenter) {
                                Column(
                                    Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()
                                        .verticalScroll(rememberScrollState()).padding(horizontal = 13.dp)
                                        .padding(bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    when (shown) {
                                        Page.Today -> Dashboard(
                                            day, today, tracked, dayEntries, loading, !busy,
                                            showSettings = { navigate(Page.Widgets) },
                                            chooseDate = { datePicker = true },
                                            stepDate = { selectedDay = day.plusDays(it).coerceIn(LocalDate.of(1900, 1, 1), today).toString() },
                                            onCounter = { if (it.habit == Habit.Sleep) openSleep() else editCounter(it) },
                                            change = ::change,
                                            editLog = { openLog(it.habit, it.id) },
                                            manage = { navigate(Page.Items) },
                                        )
                                        Page.Statistics -> Statistics(allEntries, today, counters, loading)
                                        Page.Insights -> Insights(allEntries, day, tracked, loading, ::navigate,
                                            onHabit = { habit -> if (habit == Habit.Sleep) openSleep() else openLog(habit) })
                                        Page.Sleep -> SleepScreen(
                                            allEntries, day, today, counters.first { it.habit == Habit.Sleep }, loading, busy, sleepId, ::back,
                                            onSave = { entry, onSaved -> mutate("Sleep saved", onSuccess = onSaved) { store.save(entry); null } },
                                        )
                                        Page.Edit -> CounterEditor(
                                            counters.first { it.habit.name == editHabit }, ::back,
                                            save = { store.saveCounter(it); refresh(); back() },
                                            onAccentChanged = { if (shown == page) editingAccent = it },
                                            active = shown == page,
                                        )
                                        Page.Widgets -> WidgetSettings(store, revision, counters, allEntries.filter { it.date == today }, today, previewTime, appearance, ::back, ::refresh,
                                            openItems = { navigate(Page.Items) }, openReminders = { navigate(Page.Reminders) })
                                        Page.Items -> {
                                            ScreenHeader("Manage items", back = ::back)
                                            ItemsScreen(store, revision, ::refresh, ::editCounter)
                                        }
                                        Page.Reminders -> {
                                            ScreenHeader("Smart reminders", back = ::back)
                                            RemindersScreen(store, revision, ::refresh)
                                        }
                                    }
                                }
                            }
                    }
                    }
                }
            }
        }
        if (datePicker) LpDatePicker(day, { selectedDay = it.toString(); datePicker = false }, { datePicker = false },
            bounds = LocalDate.of(1900, 1, 1)..today)

        if (quickAdd) LpSheet("Quick add", { quickAdd = false }, emptyList(), dateLabel = day.displayDate()) {
            if (tracked.isEmpty()) Text("Enable a habit in Manage items.")
            tracked.forEach { counter ->
                LpButton(counter.title, {
                    if (counter.habit == Habit.Sleep) openSleep() else openLog(counter.habit)
                }, Modifier.fillMaxWidth(), variant = LpButtonVariant.Tonal, icon = counter.icon)
            }
        }

        logHabit?.let { habit ->
            if (logId == 0L || editing != null) {
                EntryEditor(
                    Habit.valueOf(habit), day, today, editing, busy,
                    dismiss = { logHabit = null; logId = 0 },
                    save = { entry -> mutate("Entry saved") { store.save(entry); null } },
                    delete = { id -> mutate("Entry deleted") { store.delete(id); null } },
                )
            }
        }
    }
}

@Composable
private fun SunsetNav(active: Page, navigate: (Page) -> Unit, quickAdd: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp)
    val c = LifePlus.colors
    val dark = c.dark && !c.high
    val destinations = listOf(
        Triple(Page.Today, "Today", LpGlyph.Home),
        Triple(Page.Statistics, "Stats", LpGlyph.Analytics),
        Triple(Page.Insights, "Insights", LpGlyph.Bulb),
        Triple(Page.Widgets, "Me", LpGlyph.Person),
    )
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 61.dp).frostedGlass(shape)
            .then(if (dark) Modifier.drawWithCache {
                val center = Offset(size.width * .50f, size.height * .58f)
                val radius = 79.dp.toPx()
                val glow = Brush.radialGradient(
                    0f to Orange.copy(alpha = .60f), .44f to Orange.copy(alpha = .31f),
                    .72f to Gold.copy(alpha = .11f), 1f to Color.Transparent, center = center, radius = radius,
                )
                onDrawBehind { drawCircle(glow, radius, center) }
            } else Modifier).padding(horizontal = 7.dp).selectableGroup(),
        contentAlignment = Alignment.Center,
    ) {
        val selected = destinations.indexOfFirst { it.first == active }.coerceAtLeast(0)
        Box(Modifier.movingIndicator(maxWidth, if (selected >= 2) selected + 1 else selected, 5).align(Alignment.CenterStart)
            .height(48.dp).padding(horizontal = 4.dp)
            .lpGloss(RoundedCornerShape(18.dp), LpGlassFinish.Amber, accent = Color(0xFFD98847), glow = .68f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            destinations.forEachIndexed { index, (page, label, icon) ->
                if (index == 2) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        GlassIcon(LpGlyph.Add, "Quick add", quickAdd, hot = true, size = 47)
                    }
                }
                val chosen = active == page
                val ink = if (chosen) accentInk() else scenicMuted()
                Box(
                    Modifier.weight(1f).heightIn(min = 56.dp)
                        .selectable(chosen, role = Role.Tab) { navigate(page) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LpIcon(icon, Modifier.size(21.dp), tint = if (chosen) scenicText() else ink)
                        Text(label, style = LifePlus.type.meta, color = if (chosen) scenicText() else ink)
                    }
                }
            }
        }
    }
}
