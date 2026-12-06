package kz.kush

import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas as PlotCanvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import kz.kush.resources.Res
import kz.kush.resources.kush_mark
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF080808)
private val Leaf = Color(0xFFF1F1F1)
private val Canvas: Color @Composable get() = MaterialTheme.colorScheme.background
private val Paper: Color @Composable get() = MaterialTheme.colorScheme.surface
private val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Edge: Color @Composable get() = MaterialTheme.colorScheme.outline
private val Panel = RoundedCornerShape(28.dp)

private val Light = lightColorScheme(
    primary = Color(0xFF161616), onPrimary = Color.White, primaryContainer = Color(0xFFE5E5E5), onPrimaryContainer = Ink,
    secondary = Color(0xFF262626), onSecondary = Color.White, secondaryContainer = Color(0xFF181818), onSecondaryContainer = Color.White,
    tertiary = Color(0xFF444444), onTertiary = Color.White, tertiaryContainer = Color(0xFFE0E0E0), onTertiaryContainer = Ink,
    surfaceTint = Color(0xFF444444),
    background = Color(0xFFF3F3F3), onBackground = Ink, surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFF0F0F0), onSurfaceVariant = Color(0xFF545454), outline = Color(0xFFBBBBBB),
)

private val Dark = darkColorScheme(
    primary = Leaf, onPrimary = Ink, primaryContainer = Leaf, onPrimaryContainer = Ink,
    secondary = Leaf, onSecondary = Ink, secondaryContainer = Color(0xFFDEDEDE), onSecondaryContainer = Ink,
    tertiary = Color(0xFFCDCDCD), onTertiary = Ink, tertiaryContainer = Color(0xFF383838), onTertiaryContainer = Color.White,
    surfaceTint = Color(0xFF333333),
    background = Color(0xFF060606), onBackground = Color.White, surface = Color(0xFF151515), onSurface = Color.White,
    surfaceVariant = Color(0xFF212121), onSurfaceVariant = Color(0xFFAFAFAF), outline = Color(0xFF333333),
)

private enum class DashboardDetail { VOLUME, GOAL }

private enum class ProfileMode { FIRST_RUN, EDIT }

@Composable
private fun NavIcon(item: Screen, selected: Boolean) {
    val color = if (selected) Ink else Muted
    PlotCanvas(Modifier.size(22.dp)) {
        val width = 1.7.dp.toPx()
        fun point(x: Float, y: Float) = Offset(size.width * x, size.height * y)
        fun segment(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, point(x1, y1), point(x2, y2), width, StrokeCap.Round)
        when (item) {
            Screen.TRAIN -> {
                segment(.20f, .50f, .80f, .50f)
                segment(.30f, .18f, .30f, .82f)
                segment(.18f, .30f, .18f, .70f)
                segment(.70f, .18f, .70f, .82f)
                segment(.82f, .30f, .82f, .70f)
            }
            Screen.EXPLORE -> {
                drawCircle(color, size.width * .258f, center = point(.435f, .425f), style = Stroke(width))
                segment(.63f, .62f, .84f, .83f)
            }
            Screen.LIBRARY -> {
                segment(.18f, .16f, .18f, .85f)
                segment(.39f, .16f, .39f, .85f)
                segment(.61f, .16f, .82f, .85f)
            }
            Screen.HISTORY -> {
                segment(.16f, .79f, .38f, .54f)
                segment(.38f, .54f, .58f, .65f)
                segment(.58f, .65f, .84f, .26f)
                segment(.64f, .26f, .84f, .26f)
                segment(.84f, .26f, .84f, .46f)
            }
            Screen.CHALLENGE -> {
                drawCircle(color, size.width * .36f, center = point(.5f, .50f), style = Stroke(width))
                drawCircle(color, size.width * .16f, center = point(.5f, .50f), style = Stroke(width))
                drawCircle(color, width * .56f, center = point(.5f, .50f))
            }
        }
    }
}


/** Five equal touch targets with the full cell available for its translated label. */
@Composable
private fun KushBottomBar(screen: Screen, lang: Language, onTab: (Screen) -> Unit) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().zIndex(1f).shadow(8.dp, shape, clip = false,
            ambientColor = Color.Black.copy(alpha = .10f), spotColor = Color.Black.copy(alpha = .18f)),
        shape = shape, color = Paper, tonalElevation = 0.dp, border = BorderStroke(.5.dp, Edge),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().windowInsetsPadding(NavigationBarDefaults.windowInsets)) {
            val density = LocalDensity.current
            val measurer = rememberTextMeasurer()
            val base = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
            val labels = Screen.entries.associateWith { it.navLabel(lang) }
            val available = with(density) { (((maxWidth - 4.dp) / Screen.entries.size) - 2.dp).roundToPx() }
            val labelSize = listOf(11.sp, 10.5.sp, 10.sp, 9.5.sp, 9.sp).firstOrNull { size ->
                labels.values.all { label ->
                    measurer.measure(label, style = base.copy(fontSize = size), maxLines = 1, softWrap = false).size.width <= available
                }
            } ?: 9.sp
            Row(
                Modifier.fillMaxWidth().heightIn(min = 78.dp).selectableGroup().padding(horizontal = 2.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Screen.entries.forEach { item ->
                    val selected = item == screen
                    Column(
                        Modifier.weight(1f).heightIn(min = 62.dp)
                            .selectable(selected, role = Role.Tab, onClick = { onTab(item) }).padding(horizontal = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            Modifier.widthIn(max = 54.dp).fillMaxWidth().height(30.dp)
                                .background(if (selected) colors.primaryContainer else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { NavIcon(item, selected) }
                        Text(labels.getValue(item), style = base, fontSize = labelSize,
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageHeading(title: String, detail: String) {
    Text(title, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 39.sp)
    Spacer(Modifier.height(4.dp))
    Text(detail, color = Muted, fontSize = 15.sp)
}

@Composable
private fun Cushion(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(8.dp, Panel).background(Paper, Panel).border(1.dp, Edge, Panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun StrongButton(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }

@Composable
private fun Banner(title: String, detail: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(14.dp, Panel).background(Brush.linearGradient(listOf(Color(0xFF414141), Color(0xFF222222), Color(0xFF171717))), Panel).border(1.dp, Color(0xFF4C4C4C), Panel).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, color = Color.White, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, fontSize = 31.sp, lineHeight = 36.sp)
        Text(detail, color = Color(0xFFCCCCCC), fontSize = 14.sp, lineHeight = 20.sp)
        content()
    }
}

internal fun Language.t(kk: String, ru: String, en: String): String = when (this) {
    Language.KK -> kk
    Language.RU -> ru
    Language.EN -> en
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(
    log: WorkoutLog,
    now: () -> Long,
    initialDark: Boolean = true,
    initialFavorites: Set<String> = emptySet(),
    initialLanguage: Language = Language.RU,
    initialLibrary: String = "",
    onLibraryChanged: (String) -> Unit = {},
    onLanguageChanged: (Language) -> Unit = {},
    onFavoritesChanged: (Set<String>) -> Unit = {},
    onDarkChanged: (Boolean) -> Unit = {},
    initialProfile: String = "",
    showProfileOnFirstRun: Boolean = false,
    onLocalProfileChanged: (String) -> Unit = {},
    onProfileSetupDismissed: () -> Unit = {},
    initialChallenges: String = "",
    onChallengesChanged: (String) -> Unit = {},
    initialWeeklyPlan: String = "",
    onWeeklyPlanChanged: (String) -> Unit = {},
    localUtcOffsetMillis: (Long) -> Int = { 0 },
    initialTrainingPrograms: String = "",
    onTrainingProgramsChanged: (String) -> Unit = {},
    initialShazm: String = "",
    onShazmChanged: (String) -> Unit = {},
    initialLiftGoal: String = "",
    onLiftGoalChanged: (String) -> Unit = {},
) {
    val backupPlatform = LocalBackupPlatform.current
    var backupOpen by rememberSaveable { mutableStateOf(false) }
    var liftGoal by remember { mutableStateOf(readLiftGoal(initialLiftGoal)) }
    var liftGoalOpen by rememberSaveable { mutableStateOf(false) }
    var quickStartOpen by rememberSaveable { mutableStateOf(false) }
    fun saveLiftGoal(updated: LiftGoal?): Boolean = try {
        onLiftGoalChanged(serializeLiftGoal(updated))
        liftGoal = updated
        true
    } catch (_: Exception) {
        false
    }
    var localProfile by remember { mutableStateOf(readLocalProfile(initialProfile)) }
    var customChallenges by remember { mutableStateOf(readCustomChallenges(initialChallenges)) }
    var profilePageOpen by rememberSaveable { mutableStateOf(false) }
    var profileMode by rememberSaveable {
        mutableStateOf(if (showProfileOnFirstRun && localProfile == null) ProfileMode.FIRST_RUN else null)
    }
    fun closeProfile() {
        if (profileMode == ProfileMode.FIRST_RUN) onProfileSetupDismissed()
        profileMode = null
    }
    fun saveProfile(updated: LocalProfile) {
        onLocalProfileChanged(serializeLocalProfile(updated))
        localProfile = updated
        closeProfile()
    }
    var favorites by remember { mutableStateOf(initialFavorites) }
    val toggleFavorite: (String) -> Unit = { id ->
        favorites = if (id in favorites) favorites - id else favorites + id
        onFavoritesChanged(favorites)
    }
    var detail by remember { mutableStateOf<Exercise?>(null) }
    var dashboardDetail by remember { mutableStateOf<DashboardDetail?>(null) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var libraryEdit by remember { mutableStateOf<LibraryKind?>(null) }
    var routineEditorOpen by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<LibraryEntry?>(null) }
    var libraryTab by remember { mutableStateOf(LibraryKind.PROGRAM) }
    var libraryRecords by remember { mutableStateOf(readLibrary(initialLibrary)) }
    var weeklyPlan by remember { mutableStateOf(readWeeklyPlan(initialWeeklyPlan, libraryRecords)) }
    var trainingPrograms by remember { mutableStateOf(readTrainingPrograms(initialTrainingPrograms)) }
    var trainingProgramsOpen by remember { mutableStateOf(false) }
    var programPlanTarget by remember { mutableStateOf<ProgramSlot?>(null) }
    var weeklyPlanOpen by remember { mutableStateOf(false) }
    var editingPlanDay by remember { mutableStateOf<PlanWeekday?>(null) }
    var weeklySaveError by remember { mutableStateOf(false) }
    fun saveWeek(plan: WeeklyPlan): Boolean {
        if (plan == weeklyPlan) return true
        return try {
            onWeeklyPlanChanged(serializeWeeklyPlan(plan))
            weeklyPlan = plan
            true
        } catch (_: Exception) {
            weeklySaveError = true
            false
        }
    }
    fun openWeek() { editingPlanDay = null; weeklyPlanOpen = true }
    fun assignWeekday(day: PlanWeekday, ref: PlanRoutineRef?) {
        if (saveWeek(weeklyPlan.assign(day, ref))) editingPlanDay = null
    }
    fun saveTrainingPrograms(updated: TrainingPrograms): Boolean = try {
        onTrainingProgramsChanged(serializeTrainingPrograms(updated))
        trainingPrograms = updated
        true
    } catch (_: Exception) {
        false
    }
    var customProgram by remember { mutableStateOf<LibraryEntry?>(null) }
    var customRoutine by remember { mutableStateOf<LibraryEntry?>(null) }
    var removingTemplateId by remember { mutableStateOf<String?>(null) }
    var presetProgram by remember { mutableStateOf<PresetProgram?>(null) }
    var presetDay by remember { mutableStateOf<PresetDay?>(null) }
    val inventory = remember(libraryRecords) { exercises + libraryRecords.mapNotNull { it.exercise() } }
    val availableExerciseIds = remember(inventory) { inventory.map { it.id }.toSet() }
    var query by remember { mutableStateOf("") }
    var region by remember { mutableStateOf<ExerciseRegion?>(null) }
    var exerciseOrder by remember { mutableStateOf(ExerciseOrder.NAME) }
    var equipment by remember { mutableStateOf<Equipment?>(null) }
    var favoriteOnly by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(initialDark) }
    var lang by remember { mutableStateOf(initialLanguage) }
    var screen by remember { mutableStateOf(Screen.TRAIN) }
    var pickingForWorkout by remember { mutableStateOf(false) }
    var session by remember(log) { mutableStateOf(log.activeDraft) }
    var addedExerciseMotionId by remember { mutableStateOf<String?>(null) }
    val hasWorkoutDraft = session?.exercises?.isNotEmpty() == true
    var history by remember(log) { mutableStateOf(log.history) }
    var shazm by remember { mutableStateOf(readShazm(initialShazm)) }
    var shazmOpen by remember { mutableStateOf(false) }
    var shazmCheckInRequested by remember { mutableStateOf(false) }
    var shazmPromptedDay by remember { mutableStateOf<Long?>(null) }
    fun saveShazm(updated: ShazmState): Boolean {
        if (updated == shazm) return true
        return try {
            onShazmChanged(serializeShazm(updated))
            shazm = updated
            true
        } catch (_: Exception) {
            false
        }
    }
    fun closeShazm() {
        shazmOpen = false
        shazmCheckInRequested = false
    }
    val completedOccurrences = remember(history) { history.mapNotNull { it.programOccurrenceKey }.toSet() }
    var lastFinishedId by remember { mutableStateOf<Long?>(null) }
    val lastFinished = history.firstOrNull { it.id == lastFinishedId }
    val goalProgress = remember(liftGoal, history) { liftGoal?.progress(history) }
    val workoutsWithWorkingSets = remember(history) {
        history.count { workout -> workout.sets.any { it.type == SetType.WORKING } }
    }
    fun rateShazm(id: Long, effort: ShazmEffort): Boolean = try {
        log.rateShazm(id, effort).also { if (it) history = log.history }
    } catch (_: Exception) {
        false
    }
    var error by remember { mutableStateOf(false) }
    fun saveSession(draft: WorkoutDraft?): Boolean = try {
        log.saveDraft(draft)
        session = draft
        error = false
        true
    } catch (_: Exception) {
        error = true
        false
    }
    LaunchedEffect(session?.programOccurrenceKey, shazm.plannedProgression?.occurrenceKey) {
        val occurrenceKey = session?.programOccurrenceKey
        if (occurrenceKey != null) saveShazm(shazm.removePlanned(occurrenceKey))
    }
    var confirmDiscard by remember { mutableStateOf(false) }
    var activeRest by remember { mutableStateOf<ActiveRest?>(null) }
    var clock by remember { mutableStateOf(now()) }
    var today by remember { mutableStateOf(now().let { localPlanDay(it, localUtcOffsetMillis(it)) }) }
    var trainingDay by remember { mutableStateOf(now().let { localTrainingDay(it, localUtcOffsetMillis(it)) }) }
    // Recheck at local midnight and on returning to the dashboard/planner, including timezone changes.
    LaunchedEffect(screen, weeklyPlanOpen, trainingProgramsOpen, session != null) {
        while (true) {
            val instant = now()
            val offset = localUtcOffsetMillis(instant)
            today = localPlanDay(instant, offset)
            trainingDay = localTrainingDay(instant, offset)
            val millisInDay = (instant.mod(DayMs) + offset).mod(DayMs)
            kotlinx.coroutines.delay(minOf(60_000L, DayMs - millisInDay))
        }
    }
    val remaining = activeRest?.let { remainingRestSeconds(it.until, clock) } ?: 0L
    fun choose(exercise: Exercise) {
        val oldDraft = session
        if (oldDraft?.exercises?.none { it.exercise.id == exercise.id } != false) {
            val next = (oldDraft ?: WorkoutDraft()).add(draftExercise(exercise, log.lastSets(exercise.id)))
            if (!saveSession(next)) return
            addedExerciseMotionId = exercise.id
        }
        detail = null
        pickingForWorkout = false
        screen = Screen.TRAIN
        lastFinishedId = null
    }
    fun freshTrainingDay(): Long = now().let { localTrainingDay(it, localUtcOffsetMillis(it)) }
    fun startWorkoutDraft(draft: WorkoutDraft, scheduled: PlannedWorkout? = null): Boolean {
        val occurrenceKey = scheduled?.occurrenceKey
        if (session?.exercises?.isNotEmpty() == true ||
            (occurrenceKey != null && log.history.any { it.programOccurrenceKey == occurrenceKey })) return false
        val startDay = freshTrainingDay()
        if (scheduled != null && scheduled.date != startDay) return false
        val readiness = shazm.days[startDay]?.answers?.readiness.takeIf { shazm.enabled == true }
        val pending = shazm.plannedProgression
        val sessionDraft = if (scheduled == null) draft else
            applyPlannedShazmProgression(pending, scheduled, draft, log.history, readiness)
        if (!saveSession(sessionDraft)) return false
        if (occurrenceKey != null) saveShazm(shazm.removePlanned(occurrenceKey))
        trainingDay = startDay
        if (readiness == Readiness.READY && (pending == null || occurrenceKey != pending.occurrenceKey) &&
            shazmChanges(sessionDraft, history, readiness).isNotEmpty()) shazmOpen = true
        addedExerciseMotionId = null
        customRoutine = null; presetDay = null; presetProgram = null; customProgram = null
        activeRest = null; lastFinishedId = null
        pickingForWorkout = false
        screen = Screen.TRAIN
        return true
    }
    fun startPlan(plan: List<PresetLift>, title: String): Boolean =
        scheduledWorkoutDraft(plan, title, inventory, log::lastSets)?.let { startWorkoutDraft(it) } ?: false
    fun startScheduled(workout: PlannedWorkout): Boolean {
        if (!availableExerciseIds.containsAll(workout.prescribedExerciseIds)) return false
        val draft = workout.draft(inventory, log::lastSets) ?: return false
        return startWorkoutDraft(draft, workout)
    }
    fun closeProgramPlan() {
        trainingProgramsOpen = false
        programPlanTarget = null
    }
    fun startProgramWorkout(workout: ProgramWorkout) {
        val planned = trainingPrograms.active?.let { programPlanWorkout(it, workout) } ?: return
        if (startScheduled(planned)) closeProgramPlan()
    }
    fun resumeWorkout() {
        detail = null
        pickingForWorkout = false
        screen = Screen.TRAIN
    }
    val homeTitleCollapse = rememberTitleCollapse()
    LaunchedEffect(screen, session != null, profilePageOpen) { homeTitleCollapse.reset() }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val shazmDay = shazm.days[trainingDay]
    fun nextWorkout(date: Long, exerciseId: String? = null) =
        nextPlannedWorkout(date, weeklyPlan, trainingPrograms, libraryRecords,
            lang, completedOccurrences, availableExerciseIds, exerciseId)
    fun savedWorkout(progression: PlannedShazmProgression, date: Long) =
        findPlannedWorkout(progression.occurrenceKey, progression.date, date, weeklyPlan, trainingPrograms,
            libraryRecords, lang, completedOccurrences, availableExerciseIds)
    fun workoutPreview(workout: PlannedWorkout?): PlannedShazmPreview? {
        val draft = workout?.draft(inventory, log::lastSets) ?: return null
        return plannedShazmPreview(workout, draft, history)
    }
    fun openShazmPlan(workout: PlannedWorkout?) {
        closeShazm()
        when (val source = workout?.source) {
            is PlannedWorkoutSource.Program -> {
                programPlanTarget = source.slot
                trainingProgramsOpen = true
            }
            is PlannedWorkoutSource.Weekly -> {
                openWeek()
                editingPlanDay = source.weekday
            }
            null -> openWeek()
        }
    }
    val pendingProgression = shazm.plannedProgression
    val savedPlannedWorkout = remember(pendingProgression, weeklyPlan, trainingPrograms, trainingDay,
        libraryRecords, lang, completedOccurrences, availableExerciseIds) {
        pendingProgression?.let { savedWorkout(it, trainingDay) }
    }
    val savedPreview = remember(savedPlannedWorkout, inventory, history) {
        workoutPreview(savedPlannedWorkout)?.progression
    }
    val validProgression = savedPreview?.takeIf { pendingProgression?.matches(it) == true }
    val workoutToday = remember(history, trainingDay, localUtcOffsetMillis) {
        history.firstOrNull { localTrainingDay(it.finishedAt, localUtcOffsetMillis(it.finishedAt)) == trainingDay }
    }
    val progressionWaitingToday = validProgression?.date == trainingDay && shazmDay?.answers == null
    fun openShazmAdvice() {
        if (shazm.enabled == true || saveShazm(shazm.copy(enabled = true))) {
            shazmPromptedDay = trainingDay
            shazmOpen = true
        }
    }
    val canAskShazm = shazm.enabled == true && shazmDay == null && shazmPromptedDay != trainingDay &&
        pendingProgression == null &&
        screen == Screen.TRAIN && session == null && workoutToday == null && profileMode == null &&
        !profilePageOpen && !drawer.isOpen && !weeklyPlanOpen && !trainingProgramsOpen &&
        !liftGoalOpen && !quickStartOpen && !backupOpen
    LaunchedEffect(trainingDay, canAskShazm) {
        if (canAskShazm) {
            shazmPromptedDay = trainingDay
            shazmOpen = true
        }
    }
    val pageBack = backFrom(screen, detail != null, pickingForWorkout, session != null, region != null)
    DetailBackHandler(profileMode != null || drawer.isOpen || profilePageOpen || pageBack != ScreenBack.PLATFORM) {
        when {
            profileMode != null -> closeProfile()
            drawer.isOpen -> scope.launch { drawer.close() }
            profilePageOpen -> profilePageOpen = false
            else -> when (pageBack) {
                ScreenBack.DETAIL_TO_LIST -> detail = null
                ScreenBack.RESUME_WORKOUT, ScreenBack.SHOW_TRAIN -> resumeWorkout()
                ScreenBack.EXPLORE_ALL -> region = null
                ScreenBack.CONFIRM_DISCARD -> confirmDiscard = true
                ScreenBack.PLATFORM -> Unit
            }
        }
    }

    LaunchedEffect(activeRest) {
        val until = activeRest?.until ?: return@LaunchedEffect
        clock = now()
        while (clock < until) {
            kotlinx.coroutines.delay(200)
            clock = now()
        }
        if (activeRest?.until == until) activeRest = null
    }

    val profileSheet = profileMode
    if (profileSheet != null) {
        KushTheme(if (dark) Dark else Light, lang) {
            if (profileSheet == ProfileMode.FIRST_RUN) {
                ProfileSetup(lang, localProfile, onSave = ::saveProfile, onSkip = ::closeProfile, standalone = true)
            } else ProfileEditPage(lang, localProfile, onSave = ::saveProfile, onBack = ::closeProfile)
        }
        return
    }

    KushTheme(if (dark) Dark else Light, lang) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = drawer.isOpen,
            scrimColor = Color.Black.copy(alpha = .65f),
            drawerContent = {
                SettingsDrawer(lang, dark, localProfile?.displayName,
                    { scope.launch { drawer.close() } },
                    { chosen -> lang = chosen; onLanguageChanged(chosen) },
                    { chosen -> dark = chosen; onDarkChanged(chosen) },
                    openProfile = { scope.launch { drawer.close(); profilePageOpen = true } },
                    openBackup = backupPlatform?.let { { scope.launch { drawer.close(); backupOpen = true } } },
                    shazmEnabled = shazm.enabled == true,
                    onToggleShazm = { enabled ->
                        if (saveShazm(shazm.copy(enabled = enabled)) && !enabled) closeShazm()
                    })
            },
        ) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                if (!profilePageOpen && (screen != Screen.TRAIN || session == null)) KushBottomBar(screen, lang) { item ->
                    // Tapping the selected destination keeps context; Back leaves the detail/picker.
                    if (item != screen) {
                        screen = item; detail = null; pickingForWorkout = false
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (profilePageOpen) {
                    ProfilePage(lang, localProfile, history, now(),
                        onBack = { profilePageOpen = false },
                        onSettings = { scope.launch { drawer.open() } },
                        onEdit = { profileMode = ProfileMode.EDIT },
                        onHistory = {
                            profilePageOpen = false; detail = null; pickingForWorkout = false; screen = Screen.HISTORY
                        },
                    )
                } else {
                if (screen != Screen.TRAIN || session == null) {
                    AppHeader(lang, home = screen == Screen.TRAIN, profile = localProfile,
                        homeTitleCollapsed = homeTitleCollapse.collapsed,
                        openSettings = { scope.launch { drawer.open() } }, openProfile = { profilePageOpen = true })
                    if (error) WorkoutSaveError(lang)
                }
                Crossfade(targetState = screen, animationSpec = tween(180), label = "page") { page ->
                when (page) {
                    Screen.TRAIN -> {
                        val draft = session
                        val programHasPriority = trainingPrograms.active?.currentWeek(trainingDay) != null
                        val upcoming = if (draft == null) remember(trainingDay, weeklyPlan, trainingPrograms,
                            libraryRecords, lang, completedOccurrences, availableExerciseIds) { nextWorkout(trainingDay) } else null
                        val featuredToday = upcoming?.takeIf { it.date == trainingDay }
                        val programCard: @Composable () -> Unit = {
                            TrainingProgramHome(lang, trainingPrograms, trainingDay, { trainingProgramsOpen = true },
                                ::startProgramWorkout, completedOccurrences, availableExerciseIds,
                                featuredOccurrenceKey = featuredToday?.occurrenceKey)
                        }
                        if (draft != null) WorkoutSessionPage(
                            lang, draft, { session != null && saveSession(it) },
                            activeRest, remaining, { activeRest = null },
                            { id, row, seconds -> clock = now(); activeRest = ActiveRest(id, row, clock + seconds * 1000L) },
                            addExercise = {
                                detail = null; pickingForWorkout = true; screen = Screen.EXPLORE
                            },
                            finish = {
                                try {
                                    val finished = log.finishDraft(now())
                                    if (finished != null) {
                                        lastFinishedId = finished.id
                                        history = log.history
                                        session = null; activeRest = null; addedExerciseMotionId = null; error = false
                                    }
                                } catch (_: Exception) { error = true }
                            },
                            back = { confirmDiscard = true },
                            saveError = error,
                            addedExerciseMotionId = addedExerciseMotionId,
                            onAddedExerciseAnimated = { id ->
                                if (addedExerciseMotionId == id) addedExerciseMotionId = null
                            },
                            progressionContent = { movement, save -> WorkoutProgressionPanel(lang, movement, history, save) },
                            openShazm = if (shazm.enabled == true) ({ shazmOpen = true }) else null,
                            previousSets = log::lastSets,
                            openHistory = { screen = Screen.HISTORY },
                            firstWorkout = workoutsWithWorkingSets == 0,
                        ) else LazyColumn(
                            modifier = Modifier.collapseTitleOnScroll(homeTitleCollapse),
                            contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (lastFinished != null) item("workout-result") {
                                Cushion {
                                    when {
                                        lastFinished.hasShazmResult -> ShazmWorkoutResult(lang, lastFinished, inventory) {
                                            rateShazm(lastFinished.id, it)
                                        }
                                        workoutsWithWorkingSets == 1 && lastFinished.sets.any { it.type == SetType.WORKING } ->
                                            FirstWorkoutResult(lang, lastFinished, inventory, ::openWeek)
                                        else -> Text(lang.t("Сақталды · ${lastFinished.sets.size} тәсіл",
                                            "Сохранено · ${lastFinished.sets.size} подходов", "Saved · ${lastFinished.sets.size} sets"))
                                    }
                                }
                            }
                            item("goal-and-next-workout") {
                                val weeklyToday = if (programHasPriority) null else
                                    weeklyPlanWorkout(trainingDay, weeklyPlan, libraryRecords, lang)
                                val plannedFinished = (weeklyToday != null && weeklyToday.occurrenceKey in completedOccurrences) ||
                                    (programHasPriority && trainingPrograms.active?.workoutsOn(trainingDay)?.any {
                                        it.occurrenceKey in completedOccurrences
                                    } == true && featuredToday == null)
                                val openRoutines = {
                                    detail = null
                                    pickingForWorkout = false
                                    libraryTab = LibraryKind.ROUTINE
                                    screen = Screen.LIBRARY
                                }
                                val savedForNext = validProgression?.takeIf { it.occurrenceKey == upcoming?.occurrenceKey }
                                val canPreview = shazm.enabled == true && shazmDay?.answers?.readiness == Readiness.READY
                                val nextProgression = remember(savedForNext, upcoming, history, inventory, canPreview) {
                                    savedForNext ?: if (canPreview) workoutPreview(upcoming)?.progression else null
                                }
                                val detailText = when {
                                    featuredToday != null -> lang.t("Бүгін · ${featuredToday.title}",
                                        "Сегодня · ${featuredToday.title}", "Today · ${featuredToday.title}")
                                    plannedFinished -> lang.t("Бүгінгі жоспар орындалды.",
                                        "Тренировка по плану завершена.", "Today's planned workout is complete.")
                                    upcoming != null -> lang.t("Бүгін жоспар бойынша демалыс.",
                                        "Сегодня по плану отдых.", "Today is a scheduled rest day.")
                                    else -> lang.t("Салмақ пен қайталауды жаз.", "Запиши вес и повторы.", "Log your weights and reps.")
                                }
                                Banner(
                                    if (upcoming == null) lang.t("Бүгін залда", "Сегодня в зале", "Today at the gym")
                                    else lang.t("Келесі жаттығу", "Следующая тренировка", "Next workout"),
                                    detailText,
                                ) {
                                    if (upcoming != null && featuredToday == null) {
                                        val date = shazmRelativeDate(upcoming.date, trainingDay, lang)
                                        Text("${upcoming.title} · $date", color = Color.White,
                                            style = MaterialTheme.typography.titleMedium)
                                    }
                                    if (nextProgression != null && shazm.enabled == true) {
                                        val first = nextProgression.changes.first()
                                        val exerciseName = inventory.firstOrNull { it.id == first.exerciseId }?.name(lang) ?: first.exerciseId
                                        val targets = nextProgression.changes.size
                                        val delta = "${displayWeight(first.before.weightKg)} × ${first.before.reps} → " +
                                            "${displayWeight(first.after.weightKg)} × ${first.after.reps}"
                                        val label = if (savedForNext == null) lang.t("Shazm ұсынысы · $targets тәсіл",
                                            "Совет Shazm · $targets подх.", "Shazm advice · $targets sets")
                                        else lang.t("Shazm мақсаты сақталды · $targets тәсіл",
                                            "Цели Shazm сохранены · $targets подх.", "Shazm targets saved · $targets sets")
                                        TextButton(onClick = ::openShazmAdvice,
                                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                                            Column {
                                                Text(label, fontWeight = FontWeight.SemiBold)
                                                Text("$exerciseName · $delta", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    LiftGoalOnHome(lang, liftGoal, inventory.firstOrNull { it.id == liftGoal?.exerciseId }, goalProgress) {
                                        liftGoalOpen = true
                                    }
                                    val goalWorkout = remember(liftGoal, trainingDay, weeklyPlan, trainingPrograms, libraryRecords,
                                        lang, completedOccurrences, availableExerciseIds) {
                                        liftGoal?.let { nextWorkout(trainingDay, it.exerciseId) }
                                    }
                                    if (goalWorkout != null) {
                                        val date = shazmRelativeDate(goalWorkout.date, trainingDay, lang)
                                        val title = goalWorkout.title
                                        if (goalWorkout.occurrenceKey == upcoming?.occurrenceKey) Text(
                                            lang.t("Мақсат жаттығуы осы жоспарда.", "Упражнение для цели есть в этой тренировке.",
                                                "Your goal exercise is in this workout."),
                                            color = Color(0xFFCCCCCC), style = MaterialTheme.typography.bodySmall)
                                        else TextButton(onClick = { openShazmPlan(goalWorkout) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                                            Text(lang.t("Мақсат жаттығуы · $title · $date", "Упражнение для цели · $title · $date",
                                                "Goal exercise · $title · $date"))
                                        }
                                    }
                                    val quickStart = workoutsWithWorkingSets == 0 && featuredToday == null
                                    Button(onClick = {
                                        when {
                                            featuredToday != null -> startScheduled(featuredToday)
                                            quickStart -> quickStartOpen = true
                                            upcoming != null -> openShazmPlan(upcoming)
                                            else -> openRoutines()
                                        }
                                    }, modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = Ink)) {
                                        Text(when {
                                            featuredToday != null -> lang.t("Жоспар бойынша бастау", "Начать по плану", "Start planned workout")
                                            quickStart -> lang.t("Жылдам бастау", "Быстрый старт", "Quick start")
                                            upcoming != null -> lang.t("Жоспардан қарау", "Посмотреть в плане", "Open scheduled workout")
                                            else -> lang.t("Жаттығуды бастау", "Начать тренировку", "Start workout")
                                        })
                                    }
                                    if (upcoming != null || quickStart) TextButton(onClick = openRoutines, modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                                        Text(lang.t("Басқа жаттығуды таңдау", "Выбрать другую тренировку", "Choose another workout"))
                                    }
                                }
                            }
                            if (shazm.enabled != false) item("shazm") {
                                ShazmCard(lang, shazm.enabled, shazmDay,
                                    feedbackAvailable = shazmDay?.answers != null && workoutToday != null &&
                                        !workoutToday.hasShazmResult && workoutToday.finishedAt >= shazmDay.at,
                                    onOpen = ::openShazmAdvice,
                                    onFeedback = { feeling ->
                                        if (shazmDay != null) saveShazm(shazm.record(trainingDay, shazmDay.copy(feeling = feeling)))
                                    },
                                    animationVisible = screen == Screen.TRAIN && !shazmOpen && !drawer.isOpen &&
                                        profileMode == null && !weeklyPlanOpen && !trainingProgramsOpen &&
                                        !backupOpen && !liftGoalOpen && !quickStartOpen && dashboardDetail == null,
                                    progressionWaitingToday = progressionWaitingToday,
                                    hasSavedProgression = pendingProgression != null,
                                )
                            }
                            item("weekly-plan") { WeeklyPlanTile(lang, weeklyPlan, today, ::openWeek) }
                            item("training-program") { programCard() }
                            item { VolumeCard(lang, history, now(), onOpen = { dashboardDetail = DashboardDetail.VOLUME }) }
                            if (customChallenges.isNotEmpty()) item("home-custom-challenges") {
                                HomeChallenges(lang, customChallenges, history, now(), onOpen = {
                                    detail = null; pickingForWorkout = false; screen = Screen.CHALLENGE
                                })
                            }
                            item { GoalCard(lang, log, now()) { dashboardDetail = DashboardDetail.GOAL } }
                        }
                    }
                    Screen.EXPLORE -> {
                        val item = detail
                        if (item != null) {
                            ExercisePage(lang, item, item.id in favorites, history,
                                backLabel = lang.t("‹ Шолу", "‹ Обзор", "‹ Explore"),
                                back = { detail = null }, toggle = { toggleFavorite(item.id) }) { choose(item) }
                        } else {
                            val titleCollapse = rememberTitleCollapse()
                            LaunchedEffect(region, query, equipment, favoriteOnly, exerciseOrder, pickingForWorkout) {
                                titleCollapse.reset()
                            }
                            Column(Modifier.collapseTitleOnScroll(titleCollapse)) {
                                if (pickingForWorkout && session != null) {
                                    TextButton(onClick = ::resumeWorkout, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text(lang.t("‹ Жаттығуға оралу", "‹ К тренировке", "‹ Back to workout"))
                                    }
                                } else ScrollTitle(!titleCollapse.collapsed) {
                                    Text(lang.t("Жаттығулар шолуы", "Обзор упражнений", "Explore exercises"),
                                        style = MaterialTheme.typography.headlineMedium,
                                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 2.dp).semantics { heading() })
                                }
                                ExerciseBrowse(lang, query, { query = it }, region, { region = it },
                                    equipment, { equipment = it }, favoriteOnly, { favoriteOnly = !favoriteOnly },
                                    favorites, toggleFavorite, { detail = it }, inventory, history, exerciseOrder, { exerciseOrder = it })
                            }
                        }
                    }
                    Screen.LIBRARY -> {
                        val item = detail
                        if (item != null) {
                            ExercisePage(lang, item, item.id in favorites, history,
                                backLabel = lang.t("‹ Жаттығулар", "‹ Упражнения", "‹ Exercises"),
                                back = { detail = null }, toggle = { toggleFavorite(item.id) }) { choose(item) }
                        } else {
                            val titleCollapse = rememberTitleCollapse()
                            LaunchedEffect(libraryTab) { titleCollapse.reset() }
                            Column(Modifier.collapseTitleOnScroll(titleCollapse)) {
                                LibraryHeading(lang, libraryTab, { libraryTab = it }, { showCreateMenu = true },
                                    titleVisible = !titleCollapse.collapsed)
                                key(libraryTab) {
                                    when (libraryTab) {
                                        LibraryKind.EXERCISE -> LibraryOwnExercises(lang, inventory, favorites,
                                            onCreate = { libraryEdit = LibraryKind.EXERCISE },
                                            onInspect = { detail = it }, onFavorite = toggleFavorite)
                                        else -> LibraryCollections(lang, libraryTab, libraryRecords,
                                            { presetProgram = it }, { entry ->
                                                if (entry.kind == LibraryKind.PROGRAM) customProgram = entry else customRoutine = entry
                                            }, { presetDay = it }, { editingRoutine = null; routineEditorOpen = true },
                                            onRequestRemoveTemplate = { removingTemplateId = it.id },
                                            weeklyPlanTile = { WeeklyPlanTile(lang, weeklyPlan, today, ::openWeek) })
                                    }
                                }
                            }
                        }
                    }
                    Screen.HISTORY -> HistoryPage(lang, history, log, now(), inventory, localUtcOffsetMillis, ::rateShazm) {
                        history = log.history
                    }
                    Screen.CHALLENGE -> ChallengePage(lang, log, history, customChallenges, now) { goal ->
                        if (customChallenges.none { it.id == goal.id }) {
                            val updated = customChallenges + goal
                            onChallengesChanged(serializeCustomChallenges(updated))
                            customChallenges = updated
                        }
                    }
                }
                }
                }
            }
        }
        }
        if (liftGoalOpen) LiftGoalSheet(lang, liftGoal, inventory, { liftGoalOpen = false }, ::saveLiftGoal)
        if (quickStartOpen) StarterWorkoutSheet(lang, inventory, liftGoal?.exerciseId, { quickStartOpen = false }) {
            startPlan(it.lifts, it.title.text(lang))
        }
        if (shazmOpen && shazm.enabled == true) {
            val answers = shazmDay?.answers
            val draft = session
            if (shazmCheckInRequested || (answers == null && (draft != null || pendingProgression == null))) {
                ShazmCheckInSheet(lang, dismiss = {
                    val instant = now()
                    val date = localTrainingDay(instant, localUtcOffsetMillis(instant))
                    if (shazm.days[date] == null) saveShazm(shazm.record(date, CheckIn(instant)))
                    closeShazm()
                }, save = { completed ->
                    val instant = now()
                    val date = localTrainingDay(instant, localUtcOffsetMillis(instant))
                    val saved = saveShazm(shazm.record(date, CheckIn(instant, completed)))
                    if (saved) {
                        trainingDay = date
                        shazmCheckInRequested = false
                    }
                    saved
                })
            } else if (draft != null && answers != null) {
                val readiness = answers.readiness
                val changes = remember(draft, history, readiness) { shazmChanges(draft, history, readiness) }
                ShazmAdviceSheet(lang, draft, readiness, shazm.similarDays(trainingDay, readiness), changes,
                    dismiss = ::closeShazm, apply = {
                        val current = session
                        val currentReadiness = shazm.days[freshTrainingDay()]?.answers?.readiness
                        val changes = if (current != null && currentReadiness != null)
                            shazmChanges(current, history, currentReadiness) else emptyList()
                        current != null && changes.isNotEmpty() && saveSession(applyShazmChanges(current, changes))
                    })
            } else {
                val workout = remember(trainingDay, weeklyPlan, trainingPrograms, libraryRecords, lang,
                    completedOccurrences, availableExerciseIds) { nextWorkout(trainingDay) }
                val upcoming = remember(workout, inventory, history) { workoutPreview(workout) }
                val confirmed = validProgression?.takeIf { it.occurrenceKey == workout?.occurrenceKey }
                val readiness = answers?.readiness
                ShazmPlannedAdviceSheet(lang, trainingDay, readiness,
                    readiness?.let { shazm.similarDays(trainingDay, it) },
                    workout = workout, progression = confirmed ?: upcoming?.progression, saved = confirmed != null,
                    reason = upcoming?.reason, needsNewSuggestion = pendingProgression != null && validProgression == null,
                    inventory = inventory, dismiss = ::closeShazm, openPlan = { openShazmPlan(workout) },
                    save = {
                        val offered = upcoming?.progression
                        val date = freshTrainingDay()
                        val current = workoutPreview(nextWorkout(date))?.progression
                        val alreadySaved = shazm.plannedProgression
                        val savedElsewhere = alreadySaved != null && alreadySaved.occurrenceKey != current?.occurrenceKey &&
                            alreadySaved.matches(workoutPreview(savedWorkout(alreadySaved, date))?.progression)
                        current != null && offered != null && offered.matches(current) && offered.date == current.date &&
                            shazm.days[date]?.answers?.readiness == Readiness.READY && !savedElsewhere &&
                            alreadySaved?.matches(current) != true && saveShazm(shazm.savePlanned(current))
                    },
                    cancel = { pendingProgression != null && saveShazm(shazm.removePlanned(pendingProgression.occurrenceKey)) },
                    checkIn = { shazmCheckInRequested = true },
                    otherSaved = validProgression.takeIf { confirmed == null },
                    openSavedPlan = { openShazmPlan(savedPlannedWorkout) },
                    canCancel = pendingProgression != null,
                )
            }
        }
        if (backupOpen && backupPlatform != null) {
            BackupDataSheet(lang, now, backupPlatform, restore = { backup ->
                try {
                    backupPlatform.data.restore(backup)
                    log.reloadFromStorage()
                    history = log.history
                    session = log.activeDraft
                    activeRest = null
                    lastFinishedId = null
                    error = false
                    closeShazm()
                    val imported = backup.data
                    libraryRecords = readLibrary(imported.library)
                    weeklyPlan = readWeeklyPlan(imported.weeklyPlan, libraryRecords)
                    trainingPrograms = readTrainingPrograms(imported.programs)
                    customChallenges = readCustomChallenges(imported.challenges)
                    liftGoal = readLiftGoal(imported.liftGoal)
                    true
                } catch (_: Exception) {
                    false
                }
            }, close = { backupOpen = false })
        }
        if (weeklyPlanOpen && !routineEditorOpen) {
            WeeklyPlanSheet(lang, weeklyPlan, today, libraryRecords, editingPlanDay, { editingPlanDay = it },
                dismiss = { weeklyPlanOpen = false; editingPlanDay = null }, assign = ::assignWeekday,
                createRoutine = { editingRoutine = null; routineEditorOpen = true },
                savedProgression = validProgression.takeIf { savedPlannedWorkout?.source is PlannedWorkoutSource.Weekly },
                progressionWeekday = (savedPlannedWorkout?.source as? PlannedWorkoutSource.Weekly)?.weekday,
                inventory = inventory)
        }
        if (trainingProgramsOpen) {
            TrainingProgramsSheet(lang, trainingPrograms, trainingDay, inventory, ::saveTrainingPrograms,
                ::startProgramWorkout, ::closeProgramPlan, completedOccurrences, planTarget = programPlanTarget,
                savedProgression = validProgression.takeIf { savedPlannedWorkout?.source is PlannedWorkoutSource.Program })
        }
        if (showCreateMenu) KushSheet(
            title = lang.t("Кітапханаға қосу", "Добавить в библиотеку", "Add to library"),
            onDismiss = { showCreateMenu = false },
        ) {
            NewLibraryMenu(lang) { kind ->
                showCreateMenu = false
                if (kind == LibraryKind.ROUTINE) {
                    libraryTab = LibraryKind.ROUTINE
                    editingRoutine = null
                    routineEditorOpen = true
                } else libraryEdit = kind
            }
        }
        libraryEdit?.let { kind ->
            KushSheet(kind.title(lang), { libraryEdit = null }) {
                LibraryEditor(lang, kind, inventory, libraryRecords, { label, keys, muscles, gear ->
                    val newId = (libraryRecords.maxOfOrNull { it.id.removePrefix("local-").toLongOrNull() ?: 0L } ?: 0L) + 1
                    val entry = LibraryEntry("local-$newId", kind, label, keys, muscles, gear)
                    libraryRecords = libraryRecords + entry
                    onLibraryChanged(serializeLibrary(libraryRecords))
                    libraryTab = kind
                    if (kind == LibraryKind.EXERCISE) detail = entry.exercise()
                    libraryEdit = null
                }, { libraryEdit = null })
            }
        }
        if (routineEditorOpen) {
            val existing = editingRoutine
            val templateScroll = rememberScrollState()
            fun closeEditor() { routineEditorOpen = false; editingRoutine = null }
            KushSheet(
                if (existing == null) lang.t("Жаңа үлгі", "Новый шаблон", "New template")
                else lang.t("Үлгіні өңдеу", "Редактировать шаблон", "Edit template"),
                ::closeEditor,
                scrollState = templateScroll,
            ) {
                TemplateEditor(lang, inventory, existing, templateScroll, { name, plan, titleRef ->
                    val latestId = libraryRecords.maxOfOrNull { it.id.removePrefix("local-").toLongOrNull() ?: 0L } ?: 0L
                    val nextId = maxOf(latestId + 1, now())
                    val entry = LibraryEntry(existing?.id ?: "local-$nextId", LibraryKind.ROUTINE, name,
                        items = plan.map { it.exerciseId }, templateLifts = plan,
                        templateTitleRef = titleRef, personalTemplateTitle = titleRef == null)
                    libraryRecords = if (existing == null) libraryRecords + entry else libraryRecords.map { if (it.id == entry.id) entry else it }
                    onLibraryChanged(serializeLibrary(libraryRecords))
                    val targetDay = editingPlanDay
                    if (weeklyPlanOpen && targetDay != null) assignWeekday(targetDay, PlanRoutineRef.Saved(entry.id))
                    else libraryTab = LibraryKind.ROUTINE
                    closeEditor()
                }, ::closeEditor)
            }
        }
        customProgram?.let { entry ->
            KushSheet(entry.visibleLabel(lang), { customProgram = null }) {
                entry.items.mapNotNull { id -> libraryRecords.firstOrNull { it.id == id } }.forEach { routine ->
                    LibrarySheetRow(routine.visibleLabel(lang), lang.t("Үлгіні ашу", "Открыть шаблон", "Open routine")) {
                        customProgram = null
                        customRoutine = routine
                    }
                }
            }
        }
        removingTemplateId?.let { id ->
            val target = libraryRecords.firstOrNull { it.id == id && it.kind == LibraryKind.ROUTINE }
            if (target != null) KushSheet(
                lang.t("Үлгіні жою керек пе?", "Удалить шаблон?", "Delete this template?"),
                { removingTemplateId = null },
            ) {
                Text(target.visibleLabel(lang), style = MaterialTheme.typography.titleLarge)
                Text(lang.t(
                    "Үлгі бағдарламалар мен апталық жоспардан жойылады. Жаттығу тарихы қалады.",
                    "Шаблон будет удалён из библиотеки, программ и плана на неделю. История тренировок останется.",
                    "The template will be removed from your library, programs and weekly plan. Workout history is kept.",
                ), color = Muted)
                Button(
                    onClick = {
                        val updated = removeSavedTemplate(libraryRecords, id)
                        if (updated != null && saveWeek(weeklyPlan.withoutTemplate(id))) {
                            onLibraryChanged(serializeLibrary(updated))
                            libraryRecords = updated
                            if (customRoutine?.id == id) customRoutine = null
                            customProgram = customProgram?.let { current -> updated.firstOrNull { it.id == current.id } }
                        }
                        removingTemplateId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) { Text(lang.t("Жою", "Удалить", "Delete")) }
                TextButton(onClick = { removingTemplateId = null }, modifier = Modifier.fillMaxWidth()) {
                    Text(lang.t("Бас тарту", "Отмена", "Cancel"))
                }
            }
        }
        customRoutine?.let { entry ->
            KushSheet(entry.visibleLabel(lang), { customRoutine = null }) {
                entry.routinePlan().forEach { lift ->
                    inventory.firstOrNull { it.id == lift.exerciseId }?.let { e ->
                        if (lift.setWeightsKg.any { it != null } || lift.setReps.any { it != null }) {
                            Text(e.name(lang) + " · " + lang.t("Тәсіл: ${lift.sets}", "Подходов: ${lift.sets}", "Sets: ${lift.sets}"))
                            Text(lang.t("Салмақ пен қайталау тәсілдерде сақталды.",
                                "Вес и повторы сохранены по подходам.", "Weight and reps are saved per set."),
                                style = MaterialTheme.typography.bodySmall, color = Muted)
                        } else {
                            val load = lift.startingWeightKg?.let { " · ${displayWeight(it)} ${lang.t("кг", "кг", "kg")}" }.orEmpty()
                            val target = if (validTemplateLift(lift)) " · ${lift.sets} × ${lift.minReps}–${lift.maxReps}" else ""
                            Text(e.name(lang) + target + load)
                        }
                    }
                }
                if (hasWorkoutDraft) Text(lang.t("Алдымен ағымдағы жаттығуды аяқта.", "Сначала заверши текущую тренировку.", "Finish your current workout first."), color = Muted)
                StrongButton(lang.t("Үлгімен бастау", "Начать по шаблону", "Start routine"), !hasWorkoutDraft) {
                    startPlan(entry.routinePlan(), entry.visibleLabel(lang))
                }
                TextButton(onClick = { customRoutine = null; editingRoutine = entry; routineEditorOpen = true },
                    modifier = Modifier.fillMaxWidth()) { Text(lang.t("Өңдеу", "Редактировать", "Edit")) }
            }
        }
        presetProgram?.let { p ->
            KushSheet(p.title.text(lang), { presetProgram = null }) {
                Text(p.description.text(lang), color = Muted)
                templateDays(p).forEach { day ->
                    val count = day.lifts.size
                    LibrarySheetRow(day.title.text(lang),
                        if (day in p.days) lang.t("Жаттығулар: $count", "Упражнений: $count", "Exercises: $count")
                        else lang.t("Балама · $count жаттығу", "Альтернатива · $count упражнений", "Alternative · $count exercises")) {
                        presetProgram = null
                        presetDay = day
                    }
                }
            }
        }
        presetDay?.let { day ->
            KushSheet(day.title.text(lang), { presetDay = null }) {
                day.lifts.forEach { lift ->
                    inventory.firstOrNull { it.id == lift.exerciseId }?.let { e ->
                        Text("${e.name(lang)} · ${lift.sets} × ${lift.minReps}–${lift.maxReps}")
                    }
                }
                if (hasWorkoutDraft) Text(lang.t("Алдымен ағымдағы жаттығуды аяқта.", "Сначала заверши текущую тренировку.", "Finish your current workout first."), color = Muted)
                StrongButton(lang.t("Күнді бастау", "Начать тренировку", "Start workout"), !hasWorkoutDraft) { startPlan(day.lifts, day.title.text(lang)) }
            }
        }
        if (weeklySaveError) AlertDialog(
            onDismissRequest = { weeklySaveError = false },
            title = { Text(lang.t("Жоспар сақталмады", "Не удалось сохранить план", "Couldn’t save the plan")) },
            text = { Text(lang.t("Өзгерісті қайта енгізіп көр.", "Попробуй внести изменение ещё раз.", "Please try the change again.")) },
            confirmButton = { TextButton(onClick = { weeklySaveError = false }) { Text("OK") } },
        )
        dashboardDetail?.let { which ->
            KushSheet(
                title = when (which) {
                    DashboardDetail.VOLUME -> lang.t("Жаттығу көлемі", "Объём тренировок", "Training volume")
                    DashboardDetail.GOAL -> lang.t("Апталық мақсат", "Цель недели", "Weekly goal")
                },
                onDismiss = { dashboardDetail = null },
            ) {
                when (which) {
                    DashboardDetail.VOLUME -> {
                        Text(lang.t("Жұмыс және дроп-тәсілдер: салмақ × қайталау. Қыздыру есептелмейді.",
                            "Рабочие подходы и дроп-сеты: вес × повторения. Разминка не входит в объём.",
                            "Working and drop sets count as weight × reps. Warm-ups are excluded from volume."), color = Muted)
                        Text(lang.t("Жаттығулар: ${history.size}", "Сохранено тренировок: ${history.size}", "Workouts saved: ${history.size}"))
                    }
                    DashboardDetail.GOAL -> {
                        val present = now()
                        val done = log.challengeProgress((present - DayMs * 7).coerceAtLeast(0), present + 1, 3)
                        Text("$done / 3", fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
                        Text(lang.t("Соңғы жеті күндегі аяқталған жаттығулар есептеледі.", "Считаются завершённые тренировки за последние семь дней.", "Counts completed workouts in the last seven days."), color = Muted)
                    }
                }
                StrongButton(lang.t("Толығырақ →", "Подробнее →", "See more →")) {
                    screen = if (which == DashboardDetail.VOLUME) Screen.HISTORY else Screen.CHALLENGE
                    dashboardDetail = null
                }
                TextButton(onClick = { dashboardDetail = null }, modifier = Modifier.fillMaxWidth()) { Text(lang.t("Жабу", "Закрыть", "Close")) }
            }
        }
        if (confirmDiscard) KushSheet(
            title = lang.t("Жаттығудан бас тарту?", "Отменить тренировку?", "Discard this workout?"),
            onDismiss = { confirmDiscard = false },
        ) {
            Text(lang.t("Жазылған тәсілдер сақталмайды.", "Записанные подходы не сохранятся.", "Recorded sets will be lost."), color = Muted)
            if (error) WorkoutSaveError(lang)
            StrongButton(lang.t("Жалғастыру", "Продолжить", "Continue")) { confirmDiscard = false }
            TextButton(onClick = {
                if (saveSession(null)) {
                    activeRest = null; addedExerciseMotionId = null
                    confirmDiscard = false
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(lang.t("Бас тарту", "Отменить тренировку", "Discard workout"), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KushSheet(title: String, onDismiss: () -> Unit, scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = .64f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Edge, width = 36.dp, height = 4.dp) },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scrollState).padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text(title, fontSize = 25.sp, fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, lineHeight = 30.sp)
            content()
        }
    }
}

@Composable
private fun AppHeader(
    lang: Language, home: Boolean, profile: LocalProfile?, homeTitleCollapsed: Boolean,
    openSettings: () -> Unit, openProfile: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val menuLabel = lang.t("Баптаулар мәзірі", "Меню настроек", "Settings menu")
    val headerPadding by animateDpAsState(if (home && !homeTitleCollapsed) 8.dp else 4.dp,
        animationSpec = tween(180), label = "headerPadding")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = headerPadding),
        horizontalArrangement = Arrangement.spacedBy(if (home) 9.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val button = Modifier.size(48.dp).then(
            if (home) Modifier.clip(CircleShape).background(scheme.surface)
                .border(1.dp, scheme.outline, CircleShape) else Modifier,
        ).semantics { contentDescription = menuLabel }
        IconButton(onClick = openSettings, modifier = button) {
            PlotCanvas(Modifier.size(if (home) 22.dp else 23.dp)) {
                listOf(.28f, .50f, .72f).forEach { y ->
                    drawLine(scheme.onSurface, Offset(size.width * .15f, size.height * y),
                        Offset(size.width * .85f, size.height * y), 1.85.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        if (home) {
            BoxWithConstraints(Modifier.weight(1f)) {
                ScrollTitle(!homeTitleCollapsed) {
                    val heading = lang.t("Күшті бол", "Будь сильнее", "Get stronger")
                    val style = MaterialTheme.typography.headlineMedium.copy(fontFamily = KushHeadingFont, lineHeight = 29.sp)
                    val width = with(LocalDensity.current) { maxWidth.roundToPx() }
                    val measure = rememberTextMeasurer()
                    val fit = listOf(25.sp, 24.sp, 23.sp, 22.sp, 21.sp, 20.sp, 19.sp).firstOrNull {
                        measure.measure(heading, style.copy(fontSize = it), maxLines = 1, softWrap = false).size.width <= width
                    } ?: 19.sp
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Kush", color = scheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 17.sp,
                            fontFamily = KushBrandFont, fontWeight = FontWeight.Normal)
                        Text(heading, modifier = Modifier.semantics { heading() }, style = style, fontSize = fit,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val profileLabel = lang.t("Профильді ашу", "Открыть профиль", "Open profile")
            IconButton(onClick = openProfile, modifier = Modifier.size(48.dp).semantics { contentDescription = profileLabel }) {
                ProfileAvatar(profile, Modifier.size(40.dp))
            }
        } else {
            Spacer(Modifier.weight(1f))
            Image(painterResource(Res.drawable.kush_mark), contentDescription = null,
                modifier = Modifier.size(39.dp).clip(RoundedCornerShape(10.dp)))
        }
    }
}

@Composable
private fun SettingsDrawer(
    lang: Language, dark: Boolean, profileName: String?, close: () -> Unit,
    language: (Language) -> Unit, theme: (Boolean) -> Unit, openProfile: () -> Unit,
    openBackup: (() -> Unit)?,
    shazmEnabled: Boolean, onToggleShazm: (Boolean) -> Unit,
) {
    var section by remember { mutableStateOf(0) }
    ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 328.dp),
        drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
        drawerContainerColor = Paper,
    ) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(Res.drawable.kush_mark), contentDescription = null,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.weight(1f))
                val closeLabel = lang.t("Жабу", "Закрыть", "Close")
                IconButton(onClick = close, modifier = Modifier.semantics { contentDescription = closeLabel }) { Text("×", fontSize = 24.sp) }
            }
            Text(lang.t("Баптаулар", "Настройки", "Settings"), fontFamily = KushHeadingFont, fontWeight = FontWeight.Normal, fontSize = 25.sp)
            BuildIdentityBadge(lang)
            Surface(
                onClick = openProfile, shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(lang.t("Профиль", "Профиль", "Profile"), style = MaterialTheme.typography.titleLarge)
                        Text(profileName ?: lang.t("Аты мен мақсаты", "Имя и цель", "Name and goal"),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    Text("›", fontSize = 21.sp, color = Muted)
                }
            }
            if (openBackup != null) Surface(
                onClick = openBackup,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dataSettingsLabel(lang), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    Text("›", fontSize = 21.sp, color = Muted)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Shazm", style = MaterialTheme.typography.titleMedium)
                    Text(lang.t("Күнделікті сауалнама", "Ежедневный опрос", "Daily check-in"),
                        style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Switch(checked = shazmEnabled, onCheckedChange = onToggleShazm, modifier = Modifier.semantics {
                    contentDescription = lang.t("Shazm күнделікті сауалнамасы", "Ежедневный опрос Shazm", "Shazm daily check-in")
                })
            }
            SettingsGroup(lang.t("Тіл", "Язык", "Language"), when (lang) {
                Language.RU -> "Русский"
                Language.KK -> "Қазақша"
                Language.EN -> "English"
            }, section == 1, { section = if (section == 1) 0 else 1 }) {
                Language.entries.forEach { option ->
                    val name = when (option) { Language.KK -> "Қазақша"; Language.RU -> "Русский"; Language.EN -> "English" }
                    SettingChoice(name, lang == option) { language(option) }
                }
            }
            SettingsGroup(lang.t("Сыртқы көрініс", "Оформление", "Appearance"),
                if (dark) lang.t("Қараңғы", "Тёмная", "Dark") else lang.t("Жарық", "Светлая", "Light"),
                section == 2, { section = if (section == 2) 0 else 2 }) {
                SettingChoice(lang.t("Қараңғы", "Тёмная тема", "Dark theme"), dark) { theme(true) }
                SettingChoice(lang.t("Жарық", "Светлая тема", "Light theme"), !dark) { theme(false) }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, current: String, expanded: Boolean, toggle: () -> Unit, choices: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, shape).clip(shape)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = toggle).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(current, fontSize = 13.sp, color = Muted)
            }
            Text(if (expanded) "−" else "+", fontSize = 20.sp, color = Muted)
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), content = choices)
        }
    }
}

@Composable
private fun SettingChoice(text: String, selected: Boolean, choose: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = choose)
        .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        Text(if (selected) "✓" else "", color = Muted)
    }
}

@Composable
private fun FavoriteButton(lang: Language, saved: Boolean, toggle: () -> Unit) {
    val label = if (saved) lang.t("Таңдаулыдан алып тастау", "Убрать из избранного", "Remove from favorites")
    else lang.t("Таңдаулыға қосу", "В избранное", "Add to favorites")
    IconButton(onClick = toggle, modifier = Modifier.semantics { contentDescription = label }) {
        Text(if (saved) "★" else "☆", fontSize = 24.sp)
    }
}

@Composable
private fun ExercisePage(
    lang: Language, e: Exercise, saved: Boolean, history: List<Workout>, backLabel: String, back: () -> Unit,
    toggle: () -> Unit, add: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = back, modifier = Modifier.weight(1f)) { Text(backLabel) }
                FavoriteButton(lang, saved, toggle)
            }
            PageHeading(e.name(lang), "${e.group.title(lang)} · ${e.equipment.title(lang)}")
        }
        item { StrongButton(lang.t("Жаттығуға қосу", "Добавить в тренировку", "Add to workout"), onClick = add) }
        item { ExerciseProgressButton(lang, e, history) }
        if (exerciseVideoFor(e.id) != null) item { ExerciseTechniqueVideo(lang, e.id) }
        if (exerciseVideoFor(e.id) == null) item {
            ExerciseArtwork(lang, e, Modifier.fillMaxWidth().height(145.dp))
        }
        item { Cushion { ExerciseAnatomy(lang, e) } }
        if (e.technique(lang).isNotEmpty()) item {
            Cushion {
                Text(lang.t("Орындау техникасы", "Как выполнять", "How to perform"), style = MaterialTheme.typography.titleLarge)
                e.technique(lang).forEachIndexed { i, line -> Text("${i + 1}.  $line", color = Muted) }
            }
        }
    }
}

@Composable
private fun HistoryPage(
    lang: Language, history: List<Workout>, log: WorkoutLog, now: Long, inventory: List<Exercise>,
    utcOffsetMillis: (Long) -> Int, rateShazm: (Long, ShazmEffort) -> Boolean, changed: () -> Unit,
) {
    var editingId by remember { mutableStateOf<Long?>(null) }
    var reviewId by remember { mutableStateOf<Long?>(null) }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PageHeading(
                lang.t("Прогресс", "Прогресс", "Progress"),
                lang.t("Сақталған жаттығулар: ${history.size}", "Сохранено тренировок: ${history.size}", "Workouts saved: ${history.size}"),
            )
        }
        item { VolumeCard(lang, history, now) }
        if (history.isEmpty()) item {
            Cushion { Text(lang.t("Әзірге жаттығу жоқ", "Тренировок пока нет", "No workouts yet")) }
        }
        if (history.isNotEmpty()) {
            item {
                Cushion {
                    Text(lang.t("Жеке рекордтар", "Личные рекорды", "Personal bests"), style = MaterialTheme.typography.titleLarge)
                    inventory.forEach { e ->
                        log.bestSet(e.id)?.let { record ->
                            Text("${e.name(lang)} · ${record.weightKg} × ${record.reps}")
                        }
                    }
                }
            }
        }
        items(history, key = { it.id }) { w ->
            Cushion {
                Text(w.title ?: lang.t("Жаттығу", "Тренировка", "Workout"), style = MaterialTheme.typography.titleLarge)
                Text(remember(w.finishedAt, lang) { formatWorkoutDate(w.finishedAt, lang) }, color = Muted, fontSize = 13.sp)
                w.sets.groupBy { it.exerciseId }.forEach { (id, lifts) ->
                    Text(inventory.find { it.id == id }?.name(lang) ?: id, fontWeight = FontWeight.SemiBold)
                    Text(lifts.joinToString(" · ") { it.historyLabel(lang) }, color = Muted)
                    w.exerciseDetails[id]?.let { entry ->
                        if (entry.note.isNotBlank()) Text(entry.note, color = Muted)
                        if (entry.restSeconds > 0) Text(lang.t("Демалыс: ${entry.restSeconds} с", "Отдых: ${entry.restSeconds} с",
                            "Rest: ${entry.restSeconds} s"), color = Muted, fontSize = 12.sp)
                    }
                }
                if (w.hasShazmResult) TextButton(onClick = { reviewId = w.id }) {
                    Text(lang.t("Shazm кеңесінің нәтижесі", "Итог совета Shazm", "Shazm advice result"))
                }
                TextButton(onClick = { editingId = w.id }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(lang.t("Жаттығуды өңдеу", "Редактировать тренировку", "Edit workout"))
                }
            }
        }
    }
    history.firstOrNull { it.id == reviewId && it.hasShazmResult }?.let { workout ->
        KushSheet("Shazm", { reviewId = null }) {
            ShazmWorkoutResult(lang, workout, inventory) { rateShazm(workout.id, it) }
            TextButton(onClick = { reviewId = null }) { Text(lang.t("Жабу", "Закрыть", "Close")) }
        }
    }
    history.firstOrNull { it.id == editingId }?.let { workout ->
        key(workout.id) {
            WorkoutHistoryEditor(
                lang, workout, inventory, now, utcOffsetMillis, close = { editingId = null },
                save = { title, finishedAt, sets ->
                    try {
                        if (log.updateWorkout(workout.id, title, finishedAt, sets) == null) false
                        else {
                            changed()
                            true
                        }
                    } catch (_: Exception) {
                        false
                    }
                },
                delete = {
                    try {
                        if (!log.deleteWorkout(workout.id)) false
                        else {
                            changed()
                            true
                        }
                    } catch (_: Exception) {
                        false
                    }
                },
            )
        }
    }
}

@Composable
private fun ChallengePage(
    lang: Language, log: WorkoutLog, history: List<Workout>, challenges: List<CustomChallenge>,
    now: () -> Long, onCreate: (CustomChallenge) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { PageHeading(lang.t("Сынақ", "Челлендж", "Challenge"), lang.t("Жеке мақсат", "Личная цель", "Personal goal")) }
        item { GoalCard(lang, log, now()) }
        item("personal-challenges") { CustomChallenges(lang, history, challenges, now, onCreate) }
    }
}

@Composable
private fun GoalCard(lang: Language, log: WorkoutLog, now: Long, open: (() -> Unit)? = null) {
    val goal = 3
    val progress = log.challengeProgress((now - DayMs * 7).coerceAtLeast(0), now + 1, goal)
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ready = true }
    val fraction by animateFloatAsState(if (ready) progress / goal.toFloat() else 0f, tween(500), label = "goal")
    Cushion {
        Row(modifier = if (open != null) Modifier.fillMaxWidth().clickable(onClick = open) else Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(lang.t("АПТАЛЫҚ МАҚСАТ", "ЦЕЛЬ НЕДЕЛИ", "WEEKLY GOAL"), color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Text(
                    if (progress == goal) lang.t("Мақсат орындалды!", "Цель выполнена!", "Goal complete!")
                    else lang.t("7 күнде 3 жаттығу", "3 тренировки за 7 дней", "3 workouts in 7 days"),
                    fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxSize(),
                    strokeWidth = 5.dp, trackColor = Edge, strokeCap = StrokeCap.Round)
                Text("$progress/$goal", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
        if (open != null) TextButton(onClick = open) { Text(lang.t("Мақсатты ашу →", "К цели →", "Open goal →")) }
    }
}

@Composable
private fun VolumeCard(lang: Language, history: List<Workout>, now: Long, onOpen: (() -> Unit)? = null) {
    var days by remember { mutableStateOf(7) }
    val values = remember(days, history, now / DayMs) { volumeSeries(history, now, days) }
    val total = values.sum()
    val ink = MaterialTheme.colorScheme.primary
    val guides = Edge
    Cushion {
        Row(modifier = if (onOpen == null) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(lang.t("ЖАТТЫҒУ КӨЛЕМІ", "ОБЪЁМ ТРЕНИРОВОК", "TRAINING VOLUME"), color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                val displayed = if (total % 1.0 == 0.0) total.toLong().toString() else ((total * 10).toLong() / 10.0).toString()
                Text("$displayed ${lang.t("кг", "кг", "kg")}", fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
            }
            if (onOpen != null) {
                val arrow = Muted
                PlotCanvas(Modifier.size(21.dp)) {
                    val a = Offset(size.width * .25f, size.height * .75f)
                    val tip = Offset(size.width * .75f, size.height * .25f)
                    val w = 1.6.dp.toPx()
                    drawLine(arrow, a, tip, w, StrokeCap.Round)
                    drawLine(arrow, tip, Offset(size.width * .40f, tip.y), w, StrokeCap.Round)
                    drawLine(arrow, tip, Offset(tip.x, size.height * .60f), w, StrokeCap.Round)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30, 90).forEach { window ->
                FilterChip(days == window, { days = window }, { Text("$window ${lang.t("күн", "дн.", "days")}") }, Modifier.weight(1f), shape = RoundedCornerShape(50.dp))
            }
        }
        run {
            var ready by remember(days) { mutableStateOf(false) }
            LaunchedEffect(days) { ready = true }
            val reveal by animateFloatAsState(if (ready) 1f else 0f, tween(520), label = "volume")
            PlotCanvas(Modifier.fillMaxWidth().height(if (total == 0.0) 52.dp else 106.dp).then(if (onOpen == null) Modifier else Modifier.clickable(onClick = onOpen)).semantics {
                contentDescription = lang.t("Жаттығу көлемінің графигі", "График объёма тренировок", "Training volume chart")
            }) {
                val inset = 4.dp.toPx()
                val bottom = size.height - inset
                val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                val width = size.width - inset * 2
                repeat(3) { i ->
                    val y = inset + (bottom - inset) * i / 2
                    drawLine(guides, Offset(inset, y), Offset(size.width - inset, y), 1.dp.toPx())
                }
                val pts = values.mapIndexed { i, n -> Offset(inset + width * i / (values.size - 1), bottom - (bottom - inset) * (n / max).toFloat() * reveal) }
                fun line(): Path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.zipWithNext().forEach { (a, b) ->
                        val mid = (a.x + b.x) / 2
                        cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                    }
                }
                val fill = line().apply { lineTo(pts.last().x, bottom); lineTo(pts.first().x, bottom); close() }
                drawPath(fill, Brush.verticalGradient(listOf(ink.copy(alpha = .24f), ink.copy(alpha = .01f))))
                drawPath(line(), if (total == 0.0) ink.copy(alpha = .27f) else ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                if (total > 0.0) {
                    val peak = pts[values.indices.maxByOrNull { values[it] } ?: 0]
                    drawCircle(ink, radius = 3.dp.toPx(), center = peak)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(lang.t("${days - 1} күн бұрын", "${days - 1} дн. назад", "${days - 1} days ago"), color = Muted, fontSize = 11.sp)
            Text(lang.t("Бүгін", "Сегодня", "Today"), color = Muted, fontSize = 11.sp)
        }
        if (total == 0.0) Text(lang.t("Салмақпен жазылған тәсілдер жоқ", "Пока нет записанных подходов с весом", "No weighted sets logged yet"), color = Muted, fontSize = 13.sp)
    }
}
