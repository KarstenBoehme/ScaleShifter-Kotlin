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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.scaleshifter.kotlin.models.CagedPattern
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.persistence.BoardPreferences
import com.scaleshifter.kotlin.persistence.Catalog
import com.scaleshifter.kotlin.ui.components.IconPill
import com.scaleshifter.kotlin.ui.components.Pill
import com.scaleshifter.kotlin.ui.dialogs.AppDialog
import com.scaleshifter.kotlin.ui.dialogs.AppDialogs
import com.scaleshifter.kotlin.ui.fretboard.FretBoardView
import com.scaleshifter.kotlin.ui.theme.AppTheme
import com.scaleshifter.kotlin.ui.theme.Canvas
import com.scaleshifter.kotlin.ui.theme.TextPrimary

/**
 * Hosts the fretboard interface and coordinates catalog, playback, tuner,
 * and settings actions.
 */
class MainActivity : ComponentActivity() {
    private lateinit var catalog: Catalog
    private lateinit var settingsStore: BoardPreferences
    private lateinit var board: FretBoard
    private lateinit var player: NotePlayer
    private var displayMode = "SCALE"
    private var notation = "SHARP"
    private var cagedPattern by mutableStateOf<CagedPattern?>(null)
    private var leftHanded = false
    private var visibleFrets by mutableStateOf<Float?>(null)
    private var loadError: String? = null
    private var version by mutableIntStateOf(0)
    private var dialog by mutableStateOf<AppDialog>(AppDialog.None)
    private var chord by mutableStateOf<Chord?>(null)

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
        settingsStore = BoardPreferences(this)
        player = NotePlayer(this)
        try {
            val settings = settingsStore.load(catalog)
            board = settings.board
            displayMode = settings.displayMode
            notation = settings.notation
            cagedPattern = settings.cagedPattern
            leftHanded = settings.leftHanded
            visibleFrets = settings.visibleFrets
            chord = settings.chord
        } catch (e: Exception) {
            loadError = "Catalog could not be loaded: ${e.message}"
        }
        setContent {
            AppTheme {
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
        settingsStore.save(
            board,
            displayMode,
            notation,
            cagedPattern,
            leftHanded,
            visibleFrets,
            chord
        )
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
        dialog = AppDialog.None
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
                dialog = AppDialog.Tuner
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
                                dialog = AppDialog.Tuner
                            } else {
                                permission.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        }
                        Pill(" ${board.tuning.display(flat)}  ▾") {
                            dialog = AppDialog.Tuning
                        }
                        Pill(" ${board.scale.name}  ▾") { dialog = AppDialog.Scale }
                        Pill(" ${board.root.display(flat)}  ▾") {
                            dialog = AppDialog.Key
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
                    ) { dialog = AppDialog.Settings }
                }
                FretBoardView(
                    modifier = Modifier.fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp),
                    boardVersion = version,
                    board = board,
                    player = player,
                    displayMode = displayMode,
                    notation = notation,
                    flat = flat,
                    cagedPattern = cagedPattern,
                    leftHanded = leftHanded,
                    visibleFrets = visibleFrets,
                    chord = chord,
                    onVisibleFretsChange = { visibleFrets = it },
                    onChordChoice = { dialog = AppDialog.ChordChoice(it) },
                    saveSettings = ::save,
                    refresh = ::refresh
                )
            }
        }
        AppDialogs(
            dialog = dialog,
            onDialogChange = { dialog = it },
            catalog = catalog,
            board = board,
            flat = flat,
            displayMode = displayMode,
            notation = notation,
            leftHanded = leftHanded,
            chord = chord,
            version = version,
            onDisplayModeChange = { displayMode = it },
            onNotationChange = { notation = it },
            onLeftHandedToggle = {
                leftHanded = !leftHanded
                refresh()
            },
            onChordChange = { chord = it },
            refresh = ::refresh
        )
    }
}
