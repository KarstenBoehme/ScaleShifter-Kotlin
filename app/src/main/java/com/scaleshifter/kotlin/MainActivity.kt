package com.scaleshifter.kotlin

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ScrollState
import kotlin.math.roundToInt
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.ui.draw.alpha

private class FretSnapFlingBehavior(
    private val scrollState: ScrollState,
    private val stepSizePx: Float,
    private val decay: DecayAnimationSpec<Float>
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val start = scrollState.value.toFloat()
        val maxAlignedOffset = (scrollState.maxValue / stepSizePx).toInt() * stepSizePx
        val projectedOffset = decay.calculateTargetValue(start, initialVelocity)
        val target = (projectedOffset / stepSizePx).roundToInt() * stepSizePx
        val boundedTarget = target.coerceIn(0f, maxAlignedOffset)
        var previousValue = start

        animate(
            initialValue = start,
            targetValue = boundedTarget,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) { value, _ ->
            previousValue += scrollBy(value - previousValue)
        }
        return 0f
    }
}

private val Canvas = Color(16, 21, 28)
private val Surface = Color(27, 35, 44)
private val Raised = Color(39, 50, 61)
private val Border = Color(60, 74, 84)
private val TextPrimary = Color(239, 244, 241)
private val TextMuted = Color(162, 179, 183)
private val Mint = Color(128, 213, 193)
private val DarkMint = Color(43, 128, 108)
private val Coral = Color(255, 177, 130)

/** Dialogs that can be displayed above the fretboard. */
private sealed interface Dialog {
    data object None : Dialog
    data object Key : Dialog
    data object Scale : Dialog
    data object Tuning : Dialog
    data object SaveTuning : Dialog
    data object DeleteTuning : Dialog
    data class ConfirmDelete(
        val tuning: com.scaleshifter.kotlin.Tuning
    ) : Dialog
    data object Settings : Dialog
    data class Choice(val setting: Int) : Dialog
    data object Tuner : Dialog
    data class ChordChoice(val root: Note) : Dialog
}

/**
 * Hosts the fretboard interface and coordinates catalog, playback, tuner,
 * and settings actions.
 */
class MainActivity : ComponentActivity() {
    private lateinit var catalog: Catalog
    private lateinit var board: FretBoard
    private lateinit var player: NotePlayer
    private var displayMode = "SCALE"
    private var notation = "SHARP"
    private var cagedPattern by mutableStateOf<CagedPattern?>(null)
    private var leftHanded = false
    private var visibleFrets by mutableStateOf<Float?>(null)
    private var loadError: String? = null
    private var version by mutableIntStateOf(0)
    private var dialog by mutableStateOf<Dialog>(Dialog.None)
    private var chord by mutableStateOf<Chord?>(null)
    private val prefs by lazy {
        getSharedPreferences("scale_shifter", MODE_PRIVATE)
    }

    /**
     * Initializes app state from preferences and catalogs, then sets the
     * Compose content.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                AndroidColor.rgb(16, 21, 28)),
            navigationBarStyle = SystemBarStyle.dark(
                AndroidColor.rgb(16, 21, 28)
            )
        )
        catalog = Catalog(this)
        player = NotePlayer(this)
        try {
            val scales = catalog.scales()
            val tunings = catalog.tunings()
            val tuning =
                tunings.firstOrNull {
                    it.id == prefs.getLong("tuning", 1)
                } ?: tunings.first()
            val savedNotes = prefs.getString("notes", null)
                ?.split(',')
                ?.mapNotNull { name ->
                    Note.entries.firstOrNull { it.name == name }
                }
            val current =
                if (savedNotes?.size == 6) {
                    tuning.copy(notes = savedNotes)
                } else {
                    tuning
                }
            val scale =
                scales.firstOrNull {
                    it.id == prefs.getInt("scale", 8)
                } ?: scales.first()
            val note =
                Note.entries.firstOrNull {
                    it.name == prefs.getString("key", "C")
                } ?: Note.C
            board = FretBoard(
                current,
                scale,
                note,
                prefs.getInt("capo", 0).coerceIn(0, 23)
            )
            displayMode = prefs.getString("display", "SCALE") ?: "SCALE"
            notation = prefs.getString("notation", "SHARP") ?: "SHARP"
            cagedPattern = prefs.getString("caged_pattern", null)
                ?.let { value ->
                    CagedPattern.entries.firstOrNull { it.name == value }
                }
            leftHanded = prefs.getBoolean("left", false)
            visibleFrets = prefs.getInt("visible_frets", 0)
                .takeIf { it > 0 }
                ?.toFloat()
                ?.coerceIn(MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS)
            val chordRoot = Note.entries.firstOrNull {
                it.name == prefs.getString("chord_root", null)
            }
            val chordType = ChordType.entries.firstOrNull {
                it.name == prefs.getString("chord_type", null)
            }
            chord = if (chordRoot != null && chordType != null) {
                Chord(chordRoot, chordType)
            } else {
                null
            }
        } catch (e: Exception) {
            loadError = "Catalog could not be loaded: ${e.message}"
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint,
                onPrimary = Canvas,
                background = Canvas,
                surface = Surface,
                onSurface = TextPrimary,
                onBackground = TextPrimary,
                tertiary = Coral
            )) {
                val error = loadError
                if (error != null) {
                    Text(
                        error,
                        color = TextPrimary,
                        modifier = Modifier.fillMaxSize()
                            .background(Canvas)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
                else App()
            }
        }
    }

    /**
     * Persists the current board and display settings to shared preferences.
     */
    private fun save() {
        prefs.edit()
            .putLong("tuning", board.tuning.id)
            .putString(
                "notes",
                board.tuning.notes.joinToString(",") { it.name }
            )
            .putInt("scale", board.scale.id)
            .putString("key", board.root.name)
            .putInt("capo", board.capo)
            .putString("display", displayMode)
            .putString("notation", notation)
            .putString("caged_pattern", cagedPattern?.name)
            .putBoolean("left", leftHanded)
            .putInt("visible_frets", visibleFrets?.roundToInt() ?: 0)
            .putString("chord_root", chord?.root?.name)
            .putString("chord_type", chord?.type?.name)
            .apply()
    }

    /**
     * Saves state and triggers recomposition to reflect the current settings.
     */
    private fun refresh() { save(); version++ }

    /**
     * Stops tuner and note playback when the activity is no longer in the
     * foreground.
     */
    override fun onPause() {
        dialog = Dialog.None
        if (::player.isInitialized) player.stop()
        super.onPause()
    }

    private val flat get() = notation == "FLAT"

    /** Root composable: toolbar, fretboard, and dialogs. */
    @Composable
    private fun App() {
        version // read to subscribe to board changes
        val context = LocalContext.current
        val permission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                dialog = Dialog.Tuner
            } else {
                Toast.makeText(
                    context,
                    "Microphone permission required",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        val toolbarScroll = rememberScrollState()
        Box(
            Modifier.fillMaxSize()
                .background(Canvas)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val barHeight = minOf(48.dp)
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth()
                        .height(barHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(toolbarScroll),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconPill(R.drawable.ic_tuner, "Tuner", emphasized = true) {
                            if (
                                checkSelfPermission(
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                dialog = Dialog.Tuner
                            } else {
                                permission.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        }
                        Pill(" ${board.tuning.display(flat)}  ▾") {
                            dialog = Dialog.Tuning
                        }
                        Pill(" ${board.scale.name}  ▾") { dialog = Dialog.Scale }
                        Pill(" ${board.root.display(flat)}  ▾") {
                            dialog = Dialog.Key
                        }
                        chord?.let { selected ->
                            Pill(
                                "Chord: ${selected.root.display(flat)} " +
                                        "${selected.type.label}  ×",
                                Modifier.fillMaxHeight().semantics {
                                    contentDescription =
                                        "Clear chord ${selected.root.display(flat)}" +
                                                " ${selected.type.label}"
                                }
                            ) {
                                chord = null
                                refresh()
                            }
                        }
                        Pill("CAGED: ${cagedPattern?.name ?: "Off"}") {
                            val nextPatternIndex = cagedPattern?.let {
                                CagedPattern.entries.indexOf(it) + 1
                            } ?: 0
                            cagedPattern =
                                CagedPattern.entries.getOrNull(nextPatternIndex)
                            refresh()
                        }
                    }
                    IconPill(
                        R.drawable.ic_settings,
                        "Settings"
                    ) { dialog = Dialog.Settings }
                }
                FretBoardView(
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp),
                    version
                )
            }
        }
        Dialogs(context)
    }

    /** Draws the fixed tuning controls and the scrollable fretboard. */
    @Composable
    private fun FretBoardView(modifier: Modifier, boardVersion: Int) {
        var tuningExpanded by rememberSaveable { mutableStateOf(false) }
        val fretScrollState = rememberScrollState()
        val splineDecay = rememberSplineBasedDecay<Float>()
        var pinchOffset by remember { mutableStateOf<Float?>(null) }
        LaunchedEffect(fretScrollState) {
            snapshotFlow { pinchOffset }.filterNotNull().collect {
                // The scroll range only matches the new width after layout.
                withFrameNanos {}
                // User priority, so it replaces the fling of an aborted drag.
                fretScrollState.scroll(MutatePriority.UserInput) {
                    scrollBy(it - fretScrollState.value)
                }
            }
        }
        val frets =
            if (leftHanded) {
                (0..23).reversed().toList()
            } else {
                (0..23).toList()
            }
        val markedFrets = listOf(3, 5, 7, 9, 12, 15, 17, 19, 21)
        val selectedChord = chord
        val chordNotes = selectedChord?.notes()
        Row(
            modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Surface)
                .border(1.dp, Border, RoundedCornerShape(16.dp))
                .padding(8.dp)
        ) {
            if (!leftHanded) {
                StringTuningControls(tuningExpanded, board.tuning.notes, flat, leftHanded) {
                    tuningExpanded = !tuningExpanded
                }
            }
            var viewportPx by remember { mutableIntStateOf(0) }
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .onSizeChanged { viewportPx = it.width }
            ) {
                // Composing before the width is known would clamp the scroll.
                if (viewportPx == 0) return@Box
                val density = LocalDensity.current
                val shownFrets = visibleFrets
                    ?: (viewportPx / with(density) { 52.dp.toPx() })
                        .roundToInt().toFloat()
                        .coerceIn(MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS)
                val cellPx = fretWidthPx(viewportPx, shownFrets)
                val cellWidth = with(density) { cellPx.toDp() }
                val fretFlingBehavior =
                    remember(fretScrollState, cellPx, splineDecay) {
                        FretSnapFlingBehavior(
                            fretScrollState,
                            cellPx.toFloat(),
                            splineDecay
                        )
                    }
                // Gesture state that must not wait for recomposition. The
                // gesture keeps its first callbacks, so they read only state.
                var zoom = shownFrets
                var offset = 0f
                Column(
                    Modifier.fillMaxSize()
                        .horizontalPinch(
                            key = viewportPx,
                            onStart = {
                                zoom = visibleFrets ?: shownFrets
                                offset = fretScrollState.value.toFloat()
                                pinchOffset = null
                            },
                            onPinch = { scale, previousFocusX, focusX ->
                                val oldCell = fretWidthPx(viewportPx, zoom)
                                zoom = (zoom / scale).coerceIn(
                                    MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS
                                )
                                val newCell = fretWidthPx(viewportPx, zoom)
                                offset = zoomedOffset(
                                    offset,
                                    previousFocusX,
                                    focusX,
                                    newCell.toFloat() / oldCell,
                                    (frets.size * newCell - viewportPx).toFloat()
                                )
                                visibleFrets = zoom
                                pinchOffset = offset
                            },
                            onEnd = {
                                val oldCell = fretWidthPx(viewportPx, zoom)
                                zoom = zoom.roundToInt().toFloat()
                                val newCell = fretWidthPx(viewportPx, zoom)
                                val fretIndex = (offset / oldCell).roundToInt()
                                    .coerceIn(0, frets.size - zoom.toInt())
                                visibleFrets = zoom
                                pinchOffset = (fretIndex * newCell).toFloat()
                                save()
                            }
                        )
                        .horizontalScroll(
                            fretScrollState,
                            flingBehavior = fretFlingBehavior
                        )
                ) {
                    Row(
                        Modifier.weight(0.67f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        frets.forEach { fret ->
                            Row(
                                Modifier.width(cellWidth),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (fret == 0) {
                                    Pill(
                                        if (cellWidth < 36.dp) "0" else "Open",
                                        Modifier.width(cellWidth).fillMaxHeight().padding(vertical = 2.dp),
                                        "Strum open strings"
                                    ) {
                                        player.strum(board)
                                    }
                                } else {
                                    Text(
                                        fret.toString(),
                                        color = if (fret in markedFrets) Mint else TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (fret in markedFrets) {
                                    if (fret == 12) {
                                        Column(
                                            modifier = Modifier.padding(start = 3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                ":",
                                                color = Mint,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold)
                                        }
                                    } else {
                                        Text(
                                            "•",
                                            color = Mint,
                                            fontSize = 7.sp,
                                            modifier = Modifier.padding(start = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    GuitarString.entries.forEach { string ->
                        Row(
                            Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            frets.forEach { fret ->
                                key(boardVersion) {
                                    FretCell(
                                        string, fret, cellWidth,
                                        selectedChord, chordNotes
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (leftHanded) {
                StringTuningControls(tuningExpanded, board.tuning.notes, flat, leftHanded) {
                    tuningExpanded = !tuningExpanded
                }
            }
        }
    }

    @Composable
    private fun StringTuningControls(
        expanded: Boolean,
        notes: List<Note>,
        displayFlat: Boolean,
        controlsOnRight: Boolean,
        onToggle: () -> Unit
    ) {
        Column(Modifier.width(if (expanded) 144.dp else 48.dp).fillMaxHeight()) {
            Row(
                Modifier.weight(0.67f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (expanded) {
                    Pill(
                        "−",
                        Modifier.width(48.dp)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        GuitarString.entries.forEach { board.tune(it, -1) }
                        refresh()
                    }
                }
                Pill(
                    if (expanded != controlsOnRight) "‹" else "›",
                    Modifier.width(48.dp)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    if (expanded) "Collapse tuning controls" else "Expand tuning controls",
                    onClick = onToggle
                )
                if (expanded) {
                    Pill(
                        "+",
                        Modifier.width(48.dp)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        GuitarString.entries.forEach { board.tune(it, 1) }
                        refresh()
                    }
                }
            }
            GuitarString.entries.forEach { string ->
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expanded) {
                        Pill(
                            "−",
                            Modifier.width(48.dp)
                                .fillMaxHeight()
                                .padding(vertical = 2.dp),
                            "Tune ${string.name} down"
                        ) {
                            board.tune(string, -1)
                            refresh()
                        }
                    }
                    Text(
                        notes[string.ordinal].display(displayFlat),
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(48.dp)
                    )
                    if (expanded) {
                        Pill(
                            "+",
                            Modifier.width(48.dp)
                                .fillMaxHeight()
                                .padding(vertical = 2.dp),
                            "Tune ${string.name} up"
                        ) {
                            board.tune(string, 1)
                            refresh()
                        }
                    }
                }
            }
        }
    }

    /** Draws a single fret cell with its optional note marker. */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun FretCell(
        string: GuitarString,
        fret: Int,
        cellWidth: Dp,
        selectedChord: Chord?,
        chordNotes: Set<Note>?
    ) {
        val position = board.position(string, fret)
        val active = fret >= board.capo
        val visible = position.isVisible(displayMode, active, chordNotes)
        val text =
            if (!visible) {
                ""
            } else if (notation == "INTERVAL") {
                if (selectedChord != null) {
                    FretBoard.interval(selectedChord.root, position.note)
                } else {
                    position.interval
                }
            } else {
                position.note.display(flat)
            }
        val description =
            "${string.name}, " +
                "${if (fret == 0) "open string" else "fret $fret"}, " +
                position.note.display(flat)
        val playable = selectedChord != null && active ||
            displayMode == "ALL" || position.scaleNote && active
        val modifier = Modifier.width(cellWidth).fillMaxHeight()
            .background(
                if (fret == board.capo && fret > 0) {
                    Raised
                } else {
                    Color.Transparent
                }
            )
            .drawBehind {
                drawLine(
                    Border,
                    Offset(0f, size.height / 2),
                    Offset(size.width, size.height / 2),
                    1.dp.toPx()
                )
                drawLine(
                    Border,
                    Offset(size.width, 0f),
                    Offset(size.width, size.height),
                    if (fret == 0) 5.dp.toPx() else 1.dp.toPx()
                )
                val markedFret = fret in listOf(3, 5, 7, 9, 12, 15, 17, 19, 21)
                val doubleMarker = fret == 12 || fret == 24
                val markerString =
                    if (doubleMarker) {
                        string == GuitarString.B || string == GuitarString.D
                    } else {
                        string == GuitarString.G
                    }
                if (markedFret && markerString) {
                    drawCircle(
                        color = TextMuted,
                        radius = 4.dp.toPx(),
                        center = Offset(size.width / 2, size.height)
                    )
                }
            }
            .semantics { contentDescription = description }
            .combinedClickable(
                onClick = { if (playable) player.play(position) },
                onLongClickLabel = "Choose chord",
                onLongClick = { dialog = Dialog.ChordChoice(position.note) }
            )
        Box(modifier, contentAlignment = Alignment.Center) {
            if (visible) {
                val marker = minOf(38.dp, cellWidth - 2.dp)
                val color = when {
                    selectedChord != null && active &&
                        position.note == selectedChord.root -> Coral
                    selectedChord != null && active &&
                        position.note in chordNotes.orEmpty() -> Mint
                    selectedChord != null -> Raised
                    active && position.root -> Coral
                    active && position.scaleNote -> Mint
                    else -> Raised
                }
                Box(
                    // Stays square even if the cell is lower than the marker.
                    Modifier.sizeIn(maxWidth = marker, maxHeight = marker)
                        .aspectRatio(1f)
                        .alpha(
                            if (
                                position.isDimmed(
                                    displayMode,
                                    active,
                                    if (selectedChord != null) chordNotes else null
                                ) ||
                                cagedPattern?.let {
                                    !board.isInPattern(fret, it)
                                } == true
                            ) 0.5f else 1f
                        )
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (position.isChordToneOutsideScale(
                                    active,
                                    if (selectedChord != null) chordNotes else null
                                )
                            ) {
                                Modifier.border(2.dp, DarkMint, CircleShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text,
                        color = if (color == Raised) TextPrimary else Canvas,
                        fontSize =
                            minOf(
                                13.sp.value,
                                marker.value * 0.45f
                            ).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    /** Rounded text button. */
    @Composable
    private fun Pill(
        text: String,
        modifier: Modifier = Modifier.fillMaxHeight(),
        description: String? = null,
        emphasized: Boolean = false,
        onClick: () -> Unit
    ) {
        val shape = RoundedCornerShape(25.dp)
        Box(modifier.clip(shape)
            .background(if (emphasized) Mint else Raised)
            .then(
                if (emphasized) {
                    Modifier
                } else {
                    Modifier.border(1.dp, Border, shape)
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                if (description != null) {
                    contentDescription = description
                }
            }
            .padding(horizontal = if (description == null) 14.dp else 0.dp),
            contentAlignment = Alignment.Center) {
            Text(
                text,
                color = if (emphasized) Canvas else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    /** Accessible icon button, optionally showing [sign] beside the icon. */
    @Composable
    private fun IconPill(
        icon: Int,
        description: String,
        sign: String? = null,
        emphasized: Boolean = false,
        buttonWidth: Dp = 48.dp,
        iconWidth: Dp = 24.dp,
        onClick: () -> Unit
    ) {
        val shape = RoundedCornerShape(25.dp)
        val color = if (emphasized) Canvas else TextPrimary
        Row(
            Modifier.width(buttonWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(if (emphasized) Mint else Raised)
            .then(
                if (emphasized) {
                    Modifier
                } else {
                    Modifier.border(1.dp, Border, shape)
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(icon),
                null,
                Modifier.width(iconWidth)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                colorFilter = ColorFilter.tint(color)
            )
            if (sign != null) {
                Text(
                    sign,
                    color = color,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    /** Renders the currently active dialog, if any. */
    @Composable
    private fun Dialogs(context: android.content.Context) {
        val close = { dialog = Dialog.None }
        val cancel: @Composable () -> Unit = {
            TextButton(onClick = close) { Text("Cancel") }
        }
        when (val d = dialog) {
            Dialog.None -> {}
            Dialog.Key -> RadioListDialog(
                title = "Key",
                items = Note.entries.map { it.display(flat) },
                initialIndex = board.root.ordinal,
                close = close
            ) { index ->
                board.root = Note.entries[index]
                close()
                refresh()
            }
            Dialog.Scale -> {
                val scales = remember { catalog.scales() }
                RadioListDialog(
                    title = "Scale",
                    items = scales.map { it.name },
                    initialIndex = scales.indexOf(board.scale).coerceAtLeast(0),
                    close = close
                ) { index ->
                    board.scale = scales[index]
                    close()
                    refresh()
                }
            }
            Dialog.Tuning -> {
                val tunings = remember(version) { catalog.tunings() }
                RadioListDialog(
                    title = "Select tuning",
                    items = tunings.map {
                        "${it.display(flat)}  ${it.description}"
                    },
                    initialIndex = tunings.indexOf(board.tuning).coerceAtLeast(0),
                    close = close,
                    neutral = {
                        TextButton(
                            onClick = { dialog = Dialog.SaveTuning }
                        ) { Text("Save") }
                        TextButton(
                            onClick = { dialog = Dialog.DeleteTuning }
                        ) { Text("Delete") }
                    }
                ) { index ->
                    board.tuning = tunings[index]
                    close()
                    refresh()
                }
            }
            Dialog.SaveTuning -> {
                var description by remember {
                    mutableStateOf(board.tuning.display(flat = false))
                }
                AlertDialog(
                    onDismissRequest = close,
                    title = { Text("Save tuning") },
                    text = {
                        OutlinedTextField(
                            description,
                            { description = it },
                            placeholder = { Text("Description") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val text = description.trim()
                            val id = catalog.addTuning(board.tuning, text)
                            board.tuning = board.tuning.copy(
                                id = id,
                                description = text,
                                locked = false
                            )
                            close(); refresh()
                        }) { Text("Save") }
                    }, dismissButton = cancel)
            }
            Dialog.DeleteTuning -> {
                val tunings = remember {
                    catalog.tunings().filterNot { it.locked }
                }
                if (tunings.isEmpty()) {
                    Toast.makeText(
                        context,
                        "No tunings available to delete",
                        Toast.LENGTH_SHORT
                    ).show()
                    close()
                } else ListDialog(
                    "Delete tuning",
                    tunings.map {
                        "${it.display()}  ${it.description}"
                    },
                    close
                ) {
                    dialog = Dialog.ConfirmDelete(tunings[it])
                }
            }
            is Dialog.ConfirmDelete -> AlertDialog(
                onDismissRequest = close,
                text = { Text("Delete ${d.tuning.description}?") },
                confirmButton = {
                    TextButton(onClick = {
                        catalog.deleteTuning(d.tuning)
                        if (board.tuning.id == d.tuning.id) {
                            board.tuning =
                                catalog.tunings().first { it.id == 1L }
                        }
                        close(); refresh()
                    }) { Text("Delete") }
                }, dismissButton = cancel)
            Dialog.Settings -> AlertDialog(
                onDismissRequest = close,
                title = { Text("Settings") },
                text = {
                    Column {
                        listOf(
                            "Note display: ${settingLabel(displayMode)}",
                            "Notation: ${settingLabel(notation)}",
                            "Left-handed: ${if (leftHanded) "Yes" else "No"}"
                        ).forEachIndexed { index, item ->
                            Text(
                                item,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                modifier = Modifier.fillMaxWidth()
                                    .clickable {
                                        if (index < 2) {
                                            dialog = Dialog.Choice(index)
                                        } else {
                                            leftHanded = !leftHanded
                                            refresh()
                                        }
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Capo",
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Pill(
                                    "−",
                                    description = "Decrease capo",
                                    modifier = Modifier.width(48.dp).height(32.dp)
                                ) {
                                    board.capo =
                                        (board.capo - 1).coerceAtLeast(0)
                                    refresh()
                                }
                                Text(
                                    "${board.capo}",
                                    color = Mint,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(28.dp).semantics {
                                        contentDescription = "Capo ${board.capo}"
                                    }
                                )
                                Pill(
                                    "+",
                                    modifier = Modifier.width(48.dp).height(32.dp),
                                    description = "Increase capo",
                                ) {
                                    board.capo =
                                        (board.capo + 1).coerceAtMost(23)
                                    refresh()
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = close) { Text("Close") } }
            )
            is Dialog.Choice -> {
                val choices =
                    if (d.setting == 0) {
                        listOf("ALL", "SCALE", "NONE")
                    } else {
                        listOf("SHARP", "FLAT", "INTERVAL")
                    }
                ListDialog(
                    if (d.setting == 0) "Note display" else "Notation",
                    choices.map { settingLabel(it) },
                    close
                ) {
                    if (d.setting == 0) {
                        displayMode = choices[it]
                    } else {
                        notation = choices[it]
                    }
                    close()
                    refresh()
                }
            }
            Dialog.Tuner -> TunerDialog(close)
            is Dialog.ChordChoice -> {
                var selected by remember(d.root) {
                    mutableStateOf(ChordType.MAJOR)
                }
                AlertDialog(
                    onDismissRequest = close,
                    title = { Text("Chord: ${d.root.display(flat)}") },
                    text = {
                        Column(
                            Modifier.selectableGroup()
                                .verticalScroll(rememberScrollState())
                        ) {
                            ChordType.entries.forEach { type ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .selectable(
                                            selected = selected == type,
                                            role = Role.RadioButton,
                                            onClick = { selected = type }
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected == type,
                                        onClick = null
                                    )
                                    Text(type.label)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            chord = Chord(d.root, selected)
                            close()
                            refresh()
                        }) { Text("Apply") }
                    },
                    dismissButton = cancel
                )
            }
        }
    }

    /** Dialog showing a radio-button list of [items]. */
    @Composable
    private fun RadioListDialog(
        title: String,
        items: List<String>,
        initialIndex: Int,
        close: () -> Unit,
        neutral: (@Composable () -> Unit)? = null,
        onApply: (Int) -> Unit
    ) {
        var selected by remember(initialIndex) {
            mutableIntStateOf(initialIndex)
        }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(title) },
            text = {
                Column(
                    Modifier.selectableGroup()
                        .verticalScroll(rememberScrollState())
                ) {
                    items.forEachIndexed { index, item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected == index,
                                    role = Role.RadioButton,
                                    onClick = { selected = index }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected == index,
                                onClick = null
                            )
                            Text(item)
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    neutral?.invoke()
                    TextButton(onClick = { onApply(selected) }) {
                        Text("Apply")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = close) { Text("Cancel") }
            }
        )
    }

    /** Dialog showing a clickable list of [items]. */
    @Composable
    private fun ListDialog(
        title: String,
        items: List<String>,
        close: () -> Unit,
        closeLabel: String = "Cancel",
        neutral: (@Composable () -> Unit)? = null,
        onPick: (Int) -> Unit
    ) {
        AlertDialog(onDismissRequest = close, title = { Text(title) },
            text = {
                LazyColumn {
                    items(items.size) { index ->
                        Text(
                            items[index],
                            color = TextPrimary,
                            fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onPick(index) }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = { neutral?.invoke() },
            dismissButton = {
                TextButton(onClick = close) { Text(closeLabel) }
            }
        )
    }

    /** Tuner dialog that listens to the microphone while visible. */
    @Composable
    private fun TunerDialog(close: () -> Unit) {
        var output by remember { mutableStateOf("Waiting for a note …") }
        DisposableEffect(Unit) {
            val tuner = GuitarTuner { output = it }.also { it.start() }
            onDispose { tuner.stop() }
        }
        AlertDialog(
            onDismissRequest = close,
            title = { Text("Tuner") },
            text = {
                Text(
                    output,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            },
            confirmButton = { TextButton(onClick = close) { Text("Close") } })
    }

    /** Converts an internal setting value into its user-facing label. */
    private fun settingLabel(value: String) = when (value) {
        "ALL" -> "All notes"
        "SCALE" -> "Scale notes"
        "NONE" -> "No notes"
        "SHARP" -> "Sharps (♯)"
        "FLAT" -> "Flats (♭)"
        "INTERVAL" -> "Intervals"
        else -> value
    }
}

