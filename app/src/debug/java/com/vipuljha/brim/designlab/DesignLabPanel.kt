package com.vipuljha.brim.designlab

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.designsystem.charts.BarChart
import com.vipuljha.brim.designsystem.charts.BarDatum
import com.vipuljha.brim.designsystem.charts.HourChart
import com.vipuljha.brim.designsystem.charts.OutcomeBar
import com.vipuljha.brim.designsystem.charts.OutcomeSlice
import com.vipuljha.brim.designsystem.components.BackHeader
import com.vipuljha.brim.designsystem.components.BrimBackground
import com.vipuljha.brim.designsystem.components.BrimModalSheet
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.DigitCounter
import com.vipuljha.brim.designsystem.components.GlassButton
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.NavItem
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.SegmentedControl
import com.vipuljha.brim.designsystem.components.SwitchRow
import com.vipuljha.brim.designsystem.components.TabBar
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimMotion
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.SpringToken
import com.vipuljha.brim.designsystem.water.WaterCard
import com.vipuljha.brim.feature.alert.AlertSamples
import com.vipuljha.brim.feature.alert.AlertScreen
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.ui.DebugPanel
import com.vipuljha.brim.ui.currentLocale
import com.vipuljha.brim.ui.format.formatAmount
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Plays every key animation on demand, with live spring controls (DESIGN.md §4.6). */
class DesignLabPanel @Inject constructor(private val tools: DebugTools) : DebugPanel {
    @Composable
    override fun Content(onBack: () -> Unit) = DesignLab(onBack, tools)
}

@Composable
private fun DesignLab(onBack: () -> Unit, tools: DebugTools) {
    var motion by remember { mutableStateOf(BrimMotion()) }
    var dark by remember { mutableStateOf(false) }
    var reduced by remember { mutableStateOf(false) }
    BrimTheme(darkTheme = dark, motion = motion, reducedMotion = reduced) {
        BrimBackground {
            ScreenColumn(spacing = 14.dp) {
                BackHeader(
                    "Design Lab",
                    "Back",
                    onBack,
                    subtitle = "Play each animation and tune the springs. Debug builds only."
                )
                ReminderTools(tools)
                GlassCard {
                    SwitchRow("Dark", dark, { dark = it })
                    SwitchRow("Reduced motion", reduced, { reduced = it })
                }
                WaterDemo()
                ControlsDemo()
                ChartsDemo()
                AlertDemo()
                TuningCard(motion, onChange = { motion = it })
            }
        }
    }
}

@Composable
private fun Demo(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
        BrimText(title, BrimTheme.type.heading, modifier = Modifier.padding(bottom = 12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun ReminderTools(tools: DebugTools) {
    val scope = rememberCoroutineScope()
    val settings by tools.settings.collectAsStateWithLifecycle(initialValue = null)
    val offset by tools.clockOffset.collectAsStateWithLifecycle()
    var style by remember { mutableStateOf(AlertStyle.HEADS_UP) }
    var seedResult by remember { mutableStateOf<String?>(null) }
    val now by produceState(tools.now(), offset) {
        while (true) {
            value = tools.now()
            delay(1_000)
        }
    }
    val locale = currentLocale()
    Demo("Reminder tools") {
        ChipGroup(
            options = listOf(
                ChipOption(AlertStyle.HEADS_UP, "Heads-up"),
                ChipOption(AlertStyle.STICKY, "Sticky"),
                ChipOption(AlertStyle.STICKY_HEADS_UP, "Nudge"),
                ChipOption(AlertStyle.FULL_SCREEN, "Full screen"),
                ChipOption(AlertStyle.ALARM, "Alarm")
            ),
            selected = style,
            onSelect = { style = it },
            columns = 3
        )
        PrimaryButton("Fire a reminder now", { scope.launch { tools.fire(style) } }, Modifier.fillMaxWidth())
        SwitchRow(
            "Remind every minute",
            settings?.schedule?.interval == Duration.ofMinutes(1),
            { on -> scope.launch { tools.setEveryMinute(on) } }
        )
        BrimText(
            "App time: " + DateTimeFormatter.ofPattern("EEE d MMM, HH:mm:ss", locale)
                .format(now.atZone(ZoneId.systemDefault())) + offsetLabel(offset),
            BrimTheme.type.body
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("+1 h", { scope.launch { tools.shiftClock(Duration.ofHours(1)) } }, Modifier.weight(1f))
            GlassButton("+1 day", { scope.launch { tools.shiftClock(Duration.ofDays(1)) } }, Modifier.weight(1f))
            GlassButton("Reset", { scope.launch { tools.shiftClock(null) } }, Modifier.weight(1f))
        }
        GlassButton("Add 90 days of sample data", {
            scope.launch {
                val added = tools.seed()
                seedResult = if (added == null) {
                    "There's already history before today."
                } else {
                    "Added ${added.first} drinks and ${added.second} reminders."
                }
            }
        }, Modifier.fillMaxWidth())
        seedResult?.let { BrimText(it, BrimTheme.type.caption, color = BrimTheme.colors.ink2) }
    }
}

private fun offsetLabel(offset: Duration): String {
    if (offset.isZero) return ""
    val days = offset.toDays()
    val hours = offset.minusDays(days).toHours()
    return buildString {
        append(" (+")
        if (days > 0) append("${days}d")
        if (days > 0 && hours > 0) append(' ')
        if (hours > 0) append("${hours}h")
        append(')')
    }
}

@Composable
private fun WaterDemo() {
    var level by remember { mutableFloatStateOf(0.4f) }
    var splash by remember { mutableIntStateOf(0) }
    var celebrate by remember { mutableIntStateOf(0) }
    Demo("Water: fill, splash, goal") {
        WaterCard(
            level = level,
            splashKey = splash,
            celebrateKey = celebrate,
            modifier = Modifier.fillMaxWidth().height(300.dp)
        ) { water ->
            val onWater = water.covers(40.dp)
            BrimText(
                "${(level * 100).roundToInt()}%",
                BrimTheme.type.display,
                color = BrimTheme.colors.ink,
                modifier = Modifier.padding(22.dp)
            )
            BrimText(
                if (onWater) "Text on water" else "Text on glass",
                BrimTheme.type.headline,
                color = if (onWater) BrimTheme.colors.onAccent else BrimTheme.colors.ink,
                modifier = Modifier.align(Alignment.BottomStart).padding(22.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Log", {
                level = (level + 0.125f).coerceAtMost(1f)
                splash++
            }, Modifier.weight(1f))
            GlassButton("Undo", { level = (level - 0.125f).coerceAtLeast(0f) }, Modifier.weight(1f))
            GlassButton("Goal", {
                level = 1f
                celebrate++
            }, Modifier.weight(1f))
            GlassButton("Empty", { level = 0f }, Modifier.weight(1f))
        }
        LabSlider("Level", level, 0f..1f) { level = it }
    }
}

@Composable
private fun ControlsDemo() {
    var amount by remember { mutableIntStateOf(1500) }
    var chip by remember { mutableIntStateOf(60) }
    var segment by remember { mutableStateOf("Week") }
    var switch by remember { mutableStateOf(true) }
    var tab by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(false) }
    Demo("Digits, presses, chips, switch, tabs, sheet") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DigitCounter(formatAmount(amount, false, currentLocale()), BrimTheme.type.amount, Modifier.weight(1f))
            GlassButton("−250", { amount = (amount - 250).coerceAtLeast(0) })
            GlassButton("+250", { amount += 250 })
        }
        ChipGroup(listOf(30, 60, 90, 120).map { ChipOption(it, "$it m") }, chip, { chip = it })
        SegmentedControl(
            listOf("Week", "Month", "All time").map {
                ChipOption(it, it)
            },
            segment,
            { segment = it },
            Modifier.fillMaxWidth()
        )
        SwitchRow("Switch", switch, { switch = it })
        TabBar(
            listOf(
                NavItem("Home", BrimIcons.Home),
                NavItem("Dashboard", BrimIcons.Dashboard),
                NavItem("History", BrimIcons.History),
                NavItem("Settings", BrimIcons.Settings)
            ),
            tab,
            { tab = it }
        )
        PrimaryButton("Open a sheet", { sheet = true }, Modifier.fillMaxWidth())
    }
    if (sheet) {
        BrimModalSheet(onDismiss = { sheet = false }, title = "Sheet", closeLabel = "Close") { dismiss ->
            BrimText("Drag down, tap the scrim or use Back to close.", BrimTheme.type.body)
            PrimaryButton("Done", dismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ChartsDemo() {
    var key by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    val values = remember(key) { List(7) { 1200f + ((it * 37 + key * 53) % 13) * 110f } }
    Demo("Charts draw in") {
        androidx.compose.runtime.key(key) {
            BarChart(
                bars = values.mapIndexed { i, v -> BarDatum("MTWTFSS"[i].toString(), v, "") },
                goal = 2000f,
                max = 2600f,
                goalLabel = "Goal 2,000",
                selectedIndex = selected,
                onSelect = { selected = it }
            )
            HourChart(List(16) { ((it * 7 + key * 3) % 10) / 10f + 0.1f }, listOf("07", "11", "15", "19", "22"), "")
            OutcomeBar(listOf(OutcomeSlice("Drank", 71), OutcomeSlice("Snoozed", 17), OutcomeSlice("Missed", 10)))
        }
        GlassButton("Replay", { key++ }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun AlertDemo() {
    var logged by remember { mutableStateOf(false) }
    Demo("Alert: I drank morph") {
        Box(Modifier.fillMaxWidth().height(640.dp).clip(BrimShapes.cardL)) {
            BrimBackground {
                AlertScreen(AlertSamples.reminder.copy(logged = logged), onIntent = { logged = !logged })
            }
        }
        GlassButton("Reset", { logged = false }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun TuningCard(motion: BrimMotion, onChange: (BrimMotion) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Demo("Springs and water") {
        SpringEditor("spatialFast", motion.spatialFast) { onChange(motion.copy(spatialFast = it)) }
        SpringEditor("spatial", motion.spatial) { onChange(motion.copy(spatial = it)) }
        SpringEditor("spatialSlow", motion.spatialSlow) { onChange(motion.copy(spatialSlow = it)) }
        SpringEditor("water", motion.water) { onChange(motion.copy(water = it)) }
        SpringEditor("pop", motion.pop) { onChange(motion.copy(pop = it)) }
        SpringEditor("effects", motion.effects) { onChange(motion.copy(effects = it)) }
        SpringEditor("slosh", motion.slosh) { onChange(motion.copy(slosh = it)) }
        LabSlider("Wave amplitude (dp)", motion.waveAmplitude.value, 0f..12f) {
            onChange(motion.copy(waveAmplitude = it.dp))
        }
        LabSlider("Wave period (s)", motion.wavePeriodMillis / 1000f, 2f..14f) {
            onChange(
                motion.copy(
                    wavePeriodMillis = (
                        it *
                            1000
                        ).roundToInt()
                )
            )
        }
        LabSlider("Splash boost", motion.splashBoost, 1f..5f) { onChange(motion.copy(splashBoost = it)) }
        LabSlider("Droplets", motion.dropletCount.toFloat(), 0f..16f) {
            onChange(motion.copy(dropletCount = it.roundToInt()))
        }
        LabSlider("Droplet speed", motion.dropletSpeed, 80f..400f) { onChange(motion.copy(dropletSpeed = it)) }
        LabSlider("Gravity", motion.dropletGravity, 300f..2000f) { onChange(motion.copy(dropletGravity = it)) }
        LabSlider("Caustics", motion.causticStrength, 0f..3f) { onChange(motion.copy(causticStrength = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Reset", { onChange(BrimMotion()) }, Modifier.weight(1f))
            GlassButton("Copy values", {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("BrimMotion", motion.toString())))
                }
            }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SpringEditor(name: String, token: SpringToken, onChange: (SpringToken) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BrimText(name, BrimTheme.type.rowTitle)
        LabSlider("damping", token.damping, 0.1f..1f) { onChange(token.copy(damping = it)) }
        LabSlider("stiffness", token.stiffness, 20f..4000f) { onChange(token.copy(stiffness = it)) }
    }
}

@Composable
private fun LabSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val colors = BrimTheme.colors
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            BrimText(label, BrimTheme.type.micro, color = colors.ink2, modifier = Modifier.weight(1f))
            BrimText(String.format(Locale.US, "%.2f", value), BrimTheme.type.micro, color = colors.ink2)
        }
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(range) {
                    fun at(x: Float) =
                        range.start + (x / size.width).coerceIn(0f, 1f) * (range.endInclusive - range.start)
                    detectTapGestures { onChange(at(it.x)) }
                }
                .pointerInput(range) {
                    fun at(x: Float) =
                        range.start + (x / size.width).coerceIn(0f, 1f) * (range.endInclusive - range.start)
                    detectHorizontalDragGestures { change, _ -> onChange(at(change.position.x)) }
                }
        ) {
            Box(
                Modifier.align(
                    Alignment.CenterStart
                ).fillMaxWidth().height(4.dp).clip(BrimShapes.full).background(colors.track)
            )
            Box(
                Modifier.align(
                    Alignment.CenterStart
                ).fillMaxWidth(fraction).height(4.dp).clip(BrimShapes.full).background(colors.accent)
            )
            val thumb = 20.dp
            Box(
                Modifier
                    .offset { IntOffset(((maxWidth - thumb) * fraction).roundToPx(), 4.dp.roundToPx()) }
                    .size(thumb)
                    .clip(BrimShapes.full)
                    .background(Color.White)
            )
        }
    }
}
