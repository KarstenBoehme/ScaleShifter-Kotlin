package com.scaleshifter.kotlin

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min

/** Hosts the fretboard interface and coordinates catalog, playback, tuner, and settings actions. */
class MainActivity : Activity() {
    private lateinit var catalog: Catalog
    private lateinit var board: FretBoard
    private lateinit var player: NotePlayer
    private lateinit var rootView: LinearLayout
    private var displayMode = "SCALE"
    private var notation = "SHARP"
    private var leftHanded = false
    private var tuner: GuitarTuner? = null
    private var tunerDialog: AlertDialog? = null
    private var toolbarScrollX = 0
    private val prefs by lazy { getSharedPreferences("scale_shifter", MODE_PRIVATE) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private val canvas = Color.rgb(16, 21, 28)
    private val surface = Color.rgb(27, 35, 44)
    private val raised = Color.rgb(39, 50, 61)
    private val border = Color.rgb(60, 74, 84)
    private val textPrimary = Color.rgb(239, 244, 241)
    private val textMuted = Color.rgb(162, 179, 183)
    private val mint = Color.rgb(128, 213, 193)
    private val coral = Color.rgb(255, 177, 130)

    /** Initializes app state from preferences and catalogs, then renders the interface. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = Catalog(this)
        player = NotePlayer(this)
        try {
            val scales = catalog.scales()
            val tunings = catalog.tunings()
            val tuning = tunings.firstOrNull { it.id == prefs.getLong("tuning", 1) } ?: tunings.first()
            val savedNotes = prefs.getString("notes", null)?.split(',')?.mapNotNull { name -> Note.entries.firstOrNull { it.name == name } }
            val current = if (savedNotes?.size == 6) tuning.copy(notes = savedNotes) else tuning
            val scale = scales.firstOrNull { it.id == prefs.getInt("scale", 8) } ?: scales.first()
            val note = Note.entries.firstOrNull { it.name == prefs.getString("key", "C") } ?: Note.C
            board = FretBoard(current, scale, note, prefs.getInt("capo", 0).coerceIn(0, 23))
            displayMode = prefs.getString("display", "SCALE") ?: "SCALE"
            notation = prefs.getString("notation", "SHARP") ?: "SHARP"
            leftHanded = prefs.getBoolean("left", false)
            render()
        } catch (e: Exception) {
            setContentView(TextView(this).apply { text = "Katalog konnte nicht geladen werden: ${e.message}" })
        }
    }

    /** Persists the current board and display settings to shared preferences. */
    private fun save() {
        prefs.edit().putLong("tuning", board.tuning.id).putString("notes", board.tuning.notes.joinToString(",") { it.name })
            .putInt("scale", board.scale.id).putString("key", board.root.name).putInt("capo", board.capo)
            .putString("display", displayMode).putString("notation", notation).putBoolean("left", leftHanded).apply()
    }

    /** Creates a horizontal, vertically centered layout row. */
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    /** Creates a centered label using the app's primary text color. */
    private fun label(text: String, size: Float = 14f) = TextView(this).apply {
        this.text = text; textSize = size; gravity = Gravity.CENTER; setTextColor(textPrimary)
    }
    /** Creates a rounded drawable with an optional one-pixel stroke. */
    private fun shape(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }
    /** Creates a styled text button that invokes [action] when tapped. */
    private fun button(text: String, emphasized: Boolean = false, action: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; textSize = 14f; isSingleLine = true
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (emphasized) canvas else textPrimary)
        minHeight = 0; minimumHeight = 0; minWidth = 0; minimumWidth = 0;
        setPadding(dp(14), 0, dp(14), 0)
        background = RippleDrawable(ColorStateList.valueOf(if (emphasized) Color.WHITE else mint),
            shape(if (emphasized) mint else raised, 25, if (emphasized) null else border), null)
        setOnClickListener { action() }
    }
    /** Creates an accessible icon button, optionally displaying [sign] beside the icon. */
    private fun iconButton(icon: Int, description: String, sign: String? = null, emphasized: Boolean = false, action: () -> Unit) = row().apply {
        gravity = Gravity.CENTER
        val color = if (emphasized) canvas else textPrimary
        background = RippleDrawable(ColorStateList.valueOf(if (emphasized) Color.WHITE else mint),
            shape(if (emphasized) mint else raised, 25, if (emphasized) null else border), null)
        contentDescription = description
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = description
        isFocusable = true
        accessibilityDelegate = object : View.AccessibilityDelegate() {
            /** Exposes this custom view as a button to accessibility services. */
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Button::class.java.name
            }
        }
        setOnClickListener { action() }
        addView(ImageView(this@MainActivity).apply {
            setImageResource(icon); setColorFilter(color); scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(24), -1))
        if (sign != null) addView(label(sign, 18f).apply {
            setTextColor(color); typeface = Typeface.DEFAULT_BOLD
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            fitTextToHeight(this)
        }, LinearLayout.LayoutParams(dp(16), -1))
    }
    /** Adds a toolbar [view] with consistent sizing and spacing. */
    private fun addAction(container: LinearLayout, view: View) {
        if (view is TextView) fitTextToHeight(view)
        container.addView(view, LinearLayout.LayoutParams(if (view is TextView) -2 else dp(48), -1).apply { marginEnd = dp(8) })
    }
    /** Wraps [content] in a horizontal scroll container. */
    private fun scroller(content: View) = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = true
        isScrollbarFadingEnabled = false
        addView(content, FrameLayout.LayoutParams(-2, -1))
    }
    /** Limits a text view's size when its measured height changes. */
    private fun fitTextToHeight(view: TextView) {
        val originalSize = view.textSize
        view.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            val height = bottom - top
            if (height != oldBottom - oldTop && height > 0) {
                view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, min(originalSize, height * 0.6f))
            }
        }
    }
    /** Saves state and rebuilds the interface to reflect the current settings. */
    private fun refresh() { save(); render() }

    /** Rebuilds the toolbar and fretboard from the current board and display configuration. */
    private fun render() {
        var controlsScroll: View? = null
        val savedToolbarScrollX = toolbarScrollX
        rootView = object : LinearLayout(this) {
            /** Constrains toolbar height to the available screen space. */
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
                    val available = (MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom).coerceAtLeast(0)
                    val maxBarHeight = available / 4
                    controlsScroll?.layoutParams?.height = min(dp(48), maxBarHeight)
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(canvas)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        @Suppress("DEPRECATION")
        rootView.setOnApplyWindowInsetsListener { view, insets ->
            view.setPadding(dp(12) + insets.systemWindowInsetLeft, dp(8) + insets.systemWindowInsetTop,
                dp(12) + insets.systemWindowInsetRight, dp(8) + insets.systemWindowInsetBottom)
            insets
        }
        val controls = row()
        addAction(controls, iconButton(R.drawable.ic_tuner, "Tuner", emphasized = true) { openTuner() })
        addAction(controls, button(" ${board.root.display(notation == "FLAT")}  ▾") { chooseKey() })
        addAction(controls, button(" ${board.scale.name}  ▾") { chooseScale() })
        addAction(controls, button(" ${board.tuning.display(notation == "FLAT")}  ▾") { chooseTuning() })
        addAction(controls, iconButton(R.drawable.ic_settings, "Einstellungen") { settings() })
        addAction(controls, iconButton(R.drawable.ic_tune_all, "Alle Saiten tiefer stimmen", "−") {
            GuitarString.entries.forEach { board.tune(it, -1) }; refresh()
        })
        addAction(controls, iconButton(R.drawable.ic_tune_all, "Alle Saiten höher stimmen", "+") {
            GuitarString.entries.forEach { board.tune(it, 1) }; refresh()
        })
        addAction(controls, iconButton(R.drawable.ic_capo, "Capo verringern", "−") {
            board.capo = (board.capo - 1).coerceAtLeast(0); refresh()
        })
        controls.addView(label("${board.capo}", 15f).apply {
            typeface = Typeface.DEFAULT_BOLD; setTextColor(mint)
            contentDescription = "Capo ${board.capo}"
            fitTextToHeight(this)
        }, LinearLayout.LayoutParams(dp(28), -1))
        addAction(controls, iconButton(R.drawable.ic_capo, "Capo erhöhen", "+") {
            board.capo = (board.capo + 1).coerceAtMost(23); refresh()
        })
        addAction(controls, iconButton(R.drawable.ic_strum, "Anschlagen") { player.strum(board) })
        addAction(controls, iconButton(R.drawable.ic_save_tuning, "Stimmung speichern") { saveTuning() })
        controlsScroll = scroller(controls).apply {
            setOnScrollChangeListener { _, scrollX, _, _, _ -> toolbarScrollX = scrollX }
            post { scrollTo(savedToolbarScrollX, 0) }
        }
        rootView.addView(controlsScroll, LinearLayout.LayoutParams(-1, dp(48)))

        val boardRows = object : LinearLayout(this) {
            /** Adjusts board padding according to the measured available height. */
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
                    val height = MeasureSpec.getSize(heightMeasureSpec)
                    setPadding(dp(8), min(dp(4), height / 40), dp(8), min(dp(8), height / 20))
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8))
            background = shape(surface, 16, border)
        }
        val header = row()
        header.addView(label("SAITE", 11f).apply {
            setTextColor(textMuted); letterSpacing = 0.08f; typeface = Typeface.DEFAULT_BOLD
            fitTextToHeight(this)
        }, LinearLayout.LayoutParams(dp(144), -1))
        val frets = if (leftHanded) (0..23).reversed() else 0..23
        frets.forEach { fret ->
            header.addView(label(if (fret == 0) "OFFEN" else fret.toString(), 11f).apply {
                setTextColor(if (fret in listOf(3, 5, 7, 9, 12, 15, 17, 19, 21) ) mint else textMuted)
                typeface = Typeface.DEFAULT_BOLD
                fitTextToHeight(this)
            }, LinearLayout.LayoutParams(dp(52), -1))
        }
        boardRows.addView(header, LinearLayout.LayoutParams(-1, 0, 0.67f))
        GuitarString.entries.forEach { string ->
            val line = row()
            val tuningControls = row()
            tuningControls.addView(button("−") { board.tune(string, -1); refresh() }.apply {
                setPadding(0, -5, 0, -5); contentDescription = "${string.name} tiefer stimmen"
                fitTextToHeight(this)
            }, LinearLayout.LayoutParams(dp(48), -1))
            tuningControls.addView(label(board.tuning.notes[string.ordinal].display(notation == "FLAT"), 15f).apply {
                typeface = Typeface.DEFAULT_BOLD
                fitTextToHeight(this)
            }, LinearLayout.LayoutParams(dp(40), -1))
            tuningControls.addView(button("+") { board.tune(string, 1); refresh() }.apply {
                setPadding(0, 0, 0, 0); contentDescription = "${string.name} höher stimmen"
                fitTextToHeight(this)
            }, LinearLayout.LayoutParams(dp(48), -1))
            line.addView(tuningControls, LinearLayout.LayoutParams(dp(144), -1))
            frets.forEach { fret ->
                val position = board.position(string, fret)
                val visible = displayMode == "ALL" || displayMode == "SCALE" && position.scaleNote && fret >= board.capo
                val text = if (!visible) "" else if (notation == "INTERVAL") position.interval else position.note.display(notation == "FLAT")
                val cell = FrameLayout(this).apply {
                    if (fret == board.capo && fret > 0) setBackgroundColor(raised)
                    addView(View(this@MainActivity).apply { setBackgroundColor(border) },
                        FrameLayout.LayoutParams(-1, dp(1), Gravity.CENTER))
                    addView(View(this@MainActivity).apply { setBackgroundColor(border) },
                        FrameLayout.LayoutParams(dp(1), -1, Gravity.END))
                    if (visible) {
                        val markerView = label(text, 13f).apply {
                            typeface = Typeface.DEFAULT_BOLD
                            val marker = when {
                                fret >= board.capo && position.root -> coral
                                fret >= board.capo && position.scaleNote -> mint
                                else -> raised
                            }
                            setTextColor(if (marker == raised) textPrimary else canvas)
                            background = shape(marker, 24)
                            fitTextToHeight(this)
                        }
                        addView(markerView, FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER))
                        addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
                            val markerSize = min(dp(38), (bottom - top - dp(4)).coerceAtLeast(0))
                            if (markerView.layoutParams.height != markerSize) {
                                markerView.layoutParams = (markerView.layoutParams as FrameLayout.LayoutParams).apply {
                                    width = markerSize; height = markerSize
                                }
                            }
                        }
                    }
                    contentDescription = "${string.name}, ${if (fret == 0) "offene Saite" else "Bund $fret"}, ${position.note.display(notation == "FLAT")}"
                    if (displayMode == "ALL" || position.scaleNote && fret >= board.capo) setOnClickListener { player.play(position) }
                }
                line.addView(cell, LinearLayout.LayoutParams(dp(52), -1))
            }
            boardRows.addView(line, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val scroll = scroller(boardRows)
        rootView.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6) })
        setContentView(rootView)
    }

    /** Shows a dialog for selecting the root note. */
    private fun chooseKey() {
        val notes = Note.entries
        AlertDialog.Builder(this).setTitle("Tonart").setItems(notes.map { it.display(notation == "FLAT") }.toTypedArray()) { _, index -> board.root = notes[index]; refresh() }.setNegativeButton("Abbrechen", null).show()
    }

    /** Shows a dialog for selecting a scale from the catalog. */
    private fun chooseScale() {
        val scales = catalog.scales()
        AlertDialog.Builder(this).setTitle("Skala").setItems(scales.map { it.name }.toTypedArray()) { _, index -> board.scale = scales[index]; refresh() }.setNegativeButton("Abbrechen", null).show()
    }

    /** Shows the available tunings and offers an action to delete a custom tuning. */
    private fun chooseTuning() {
        val tunings = catalog.tunings()
        AlertDialog.Builder(this).setTitle("Stimmung auswählen")
            .setItems(tunings.map { "${it.display(notation == "FLAT")}  ${it.description}" }.toTypedArray()) { _, index -> board.tuning = tunings[index]; refresh() }
            .setNeutralButton("Löschen") { _, _ -> deleteTuning() }.setNegativeButton("Abbrechen", null).show()
    }

    /** Prompts for a description and saves the current tuning as a custom entry. */
    private fun saveTuning() {
        val input = EditText(this).apply { hint = "Beschreibung"; setSingleLine() }
        AlertDialog.Builder(this).setTitle("Stimmung speichern").setView(input).setPositiveButton("Speichern") { _, _ ->
            val description = input.text.toString().trim()
            val id = catalog.addTuning(board.tuning, description)
            board.tuning = board.tuning.copy(id = id, description = description, locked = false)
            refresh()
        }.setNegativeButton("Abbrechen", null).show()
    }

    /** Lets the user choose and confirm deletion of an unlocked tuning. */
    private fun deleteTuning() {
        val tunings = catalog.tunings().filterNot { it.locked }
        if (tunings.isEmpty()) { Toast.makeText(this, "Keine löschbaren Stimmungen", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Stimmung löschen").setItems(tunings.map { "${it.display()}  ${it.description}" }.toTypedArray()) { _, index ->
            val selected = tunings[index]
            AlertDialog.Builder(this).setMessage("${selected.description} löschen?").setPositiveButton("Löschen") { _, _ ->
                catalog.deleteTuning(selected)
                if (board.tuning.id == selected.id) board.tuning = catalog.tunings().first { it.id == 1L }
                refresh()
            }.setNegativeButton("Abbrechen", null).show()
        }.setNegativeButton("Abbrechen", null).show()
    }

    /** Displays the current display, notation, and handedness settings. */
    private fun settings() {
        val items = arrayOf("Notenanzeige: ${settingLabel(displayMode)}", "Schreibweise: ${settingLabel(notation)}", "Linkshändig: ${if (leftHanded) "Ja" else "Nein"}")
        AlertDialog.Builder(this).setTitle("Einstellungen").setItems(items) { _, index ->
            when (index) {
                0 -> chooseSetting("Notenanzeige", arrayOf("ALL", "SCALE", "NONE")) { displayMode = it }
                1 -> chooseSetting("Schreibweise", arrayOf("SHARP", "FLAT", "INTERVAL")) { notation = it }
                2 -> { leftHanded = !leftHanded; refresh() }
            }
        }.setNegativeButton("Schließen", null).show()
    }

    /** Converts an internal setting value into its user-facing label. */
    private fun settingLabel(value: String) = when (value) {
        "ALL" -> "Alle Noten"
        "SCALE" -> "Skalennoten"
        "NONE" -> "Keine Noten"
        "SHARP" -> "Kreuze (♯)"
        "FLAT" -> "B-Vorzeichen (♭)"
        "INTERVAL" -> "Intervalle"
        else -> value
    }

    /** Displays labeled [choices] and passes the selected value to [select]. */
    private fun chooseSetting(title: String, choices: Array<String>, select: (String) -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setItems(choices.map { settingLabel(it) }.toTypedArray()) { _, index -> select(choices[index]); refresh() }.setNegativeButton("Abbrechen", null).show()
    }

    /** Requests microphone permission if needed, then opens and starts the tuner. */
    private fun openTuner() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
            return
        }
        val output = label("Warte auf Ton …", 24f).apply { setPadding(dp(24), dp(32), dp(24), dp(32)) }
        tuner = GuitarTuner { output.text = it }.also { it.start() }
        tunerDialog = AlertDialog.Builder(this).setTitle("Stimmgerät").setView(output).setNegativeButton("Schließen", null)
            .setOnDismissListener { tuner?.stop(); tuner = null; tunerDialog = null }.show()
    }

    /** Handles the microphone permission result and resumes tuner startup if granted. */
    @Deprecated("Deprecated in Android")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) openTuner()
            else Toast.makeText(this, "Mikrofonberechtigung erforderlich", Toast.LENGTH_LONG).show()
        }
    }

    /** Stops tuner and note playback when the activity is no longer in the foreground. */
    override fun onPause() {
        tunerDialog?.dismiss()
        tuner?.stop(); tuner = null
        if (::player.isInitialized) player.stop()
        super.onPause()
    }
}

