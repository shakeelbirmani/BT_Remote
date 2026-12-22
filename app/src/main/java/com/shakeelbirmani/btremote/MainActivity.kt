package com.shakeelbirmani.btremote

import kotlin.math.atan2
import android.content.pm.ActivityInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.drag
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import kotlinx.coroutines.delay
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.appwidget.AppWidgetManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.hypot
import kotlin.math.roundToInt

val PAL = listOf(
    listOf(Color(0xFF7F00FF), Color(0xFF00B4FF)),
    listOf(Color(0xFFFF512F), Color(0xFFDD2476)),
    listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    listOf(Color(0xFF2193B0), Color(0xFF6DD5ED)),
    listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
    listOf(Color(0xFFEC008C), Color(0xFFFC6767))
)

/**
 * Drives the vibrator directly. View.performHapticFeedback is silently ignored on many phones
 * when system touch feedback is off.
 */
fun hapticTick(ctx: Context, ms: Long = 50L) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        ctx.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
    }
    vibrator?.vibrate(android.os.VibrationEffect.createOneShot(ms, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
}

/** Text colour for accent-filled controls: dark on the yellow accent. */
fun onAccent(accent: Int): Color = if (accent == 4) Color(0xFF1C1C1E) else Color.White

/** Bluetooth runtime permissions that are still missing (empty = all granted). */
fun missingBtPermissions(ctx: Context): List<String> {
    val wanted = if (Build.VERSION.SDK_INT >= 31) {
        listOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    return wanted.filter { ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED }
}

data class AppThemeColors(
    val name: String,
    val isLight: Boolean,
    val bg: Color,
    val card: Color,
    val key: Color,
    val textPrimary: Color,
    val textDim: Color,
    val border: Color,
    val remoteTop: Color,
    val remoteBottom: Color,
    val navBg: Color,
    val navActivePill: Color
)

val THEMES = listOf(
    AppThemeColors(
        name = "AMOLED Black",
        isLight = false,
        bg = Color(0xFF000000),
        card = Color(0xFF0F0F12),
        key = Color(0xFF1D1D22),
        textPrimary = Color(0xFFFFFFFF),
        textDim = Color(0xFF8E8E93),
        border = Color(0xFF26262C),
        remoteTop = Color(0xFF151519),
        remoteBottom = Color(0xFF070709),
        navBg = Color(0xF2121216),
        navActivePill = Color(0xFF25252D)
    ),
    AppThemeColors(
        name = "Midnight Dark",
        isLight = false,
        bg = Color(0xFF0D1117),
        card = Color(0xFF161B22),
        key = Color(0xFF21262D),
        textPrimary = Color(0xFFF0F6FC),
        textDim = Color(0xFF8B949E),
        border = Color(0xFF30363D),
        remoteTop = Color(0xFF1C222B),
        remoteBottom = Color(0xFF12161D),
        navBg = Color(0xF2161B22),
        navActivePill = Color(0xFF28303D)
    ),
    AppThemeColors(
        name = "Light Mode",
        isLight = true,
        bg = Color(0xFFF3F5F9),
        card = Color(0xFFFFFFFF),
        key = Color(0xFFE6EAF2),
        textPrimary = Color(0xFF111318),
        textDim = Color(0xFF646B78),
        border = Color(0xFFD5DCE8),
        remoteTop = Color(0xFFFFFFFF),
        remoteBottom = Color(0xFFEFF2F8),
        navBg = Color(0xF5FFFFFF),
        navActivePill = Color(0xFFE7ECF5)
    )
)

val LocalAppTheme = compositionLocalOf { THEMES[0] }

val PillShape: Shape = RoundedCornerShape(50)
val OneUiNavShape: Shape = RoundedCornerShape(18.dp)
val PillCardShape: Shape = RoundedCornerShape(32.dp)
val PillRemoteShape: Shape = RoundedCornerShape(58.dp)

fun <T> bouncySpring(damping: Float = 0.56f, stiffness: Float = 420f) =
    spring<T>(dampingRatio = damping, stiffness = stiffness)

// ---------- button catalog ----------
class K(val name: String, val ic: String, val txt: String = "", val grad: Boolean = false, val act: (HidManager) -> Unit)

val CAT = linkedMapOf(
    "back" to K("Back", "back") { it.consumer(0x224) },
    "home" to K("Home", "home", grad = true) { it.consumer(0x223) },
    "menu" to K("Menu", "menu") { it.consumer(0x40) },
    "pp" to K("Play / Pause", "pp", grad = true) { it.consumer(0xCD) },
    "prev" to K("Previous", "prev") { it.consumer(0xB6) },
    "next" to K("Next", "next") { it.consumer(0xB5) },
    "rw" to K("Rewind", "rw") { it.consumer(0xB4) },
    "ff" to K("Fast forward", "ff") { it.consumer(0xB3) },
    "stop" to K("Stop", "stop") { it.consumer(0xB7) },
    "mute" to K("Mute", "mute") { it.consumer(0xE2) },
    "volup" to K("Volume +", "volup") { it.consumer(0xE9) },
    "voldown" to K("Volume −", "voldown") { it.consumer(0xEA) },
    "chup" to K("Channel +", "", "CH +") { it.consumer(0x9C) },
    "chdown" to K("Channel −", "", "CH −") { it.consumer(0x9D) },
    "search" to K("Search", "search") { it.consumer(0x221) },
    "enter" to K("Enter", "enter") { it.key(0x28) },
    "delete" to K("Delete", "bksp") { it.key(0x2A) }
)
val ROCK = linkedMapOf("vol" to "Volume rocker", "ch" to "Channel rocker")
const val DEF_LAYOUT = "back,home,menu,vol,pp,ch,prev,mute,next"

val ALL_NAV_TABS = linkedMapOf(
    "remote" to ("Remote" to "remote"),
    "pad" to ("Touchpad" to "pad"),
    "keys" to ("Keys" to "keys"),
    "gamepad" to ("Gamepad" to "gamepad"),
    "bt" to ("Devices" to "bt"),
    "sliders" to ("Settings" to "sliders")
)
const val DEF_BOTTOM_TABS = "remote,pad,keys,gamepad,bt,sliders"

fun nameOf(id: String): String = CAT[id]?.name ?: ROCK[id] ?: id

class RemoteLayout(ctx: Context) {
    private val p = ctx.getSharedPreferences("bt", 0)
    val items = mutableStateListOf<String>().apply {
        addAll((p.getString("layout", DEF_LAYOUT) ?: DEF_LAYOUT).split(",").filter { it in CAT || it in ROCK })
    }
    val keySizes = mutableStateMapOf<String, Float>().apply {
        val raw = p.getString("key_sizes", "") ?: ""
        raw.split(";").filter { it.contains(":") }.forEach { pair ->
            val parts = pair.split(":")
            val id = parts[0]
            val sz = parts.getOrNull(1)?.toFloatOrNull()
            if ((id in CAT || id in ROCK) && sz != null) {
                put(id, sz.coerceIn(0.70f, 1.35f))
            }
        }
    }
    val keyPos = mutableStateMapOf<String, Pair<Float, Float>>().apply {
        val raw = p.getString("key_pos", "") ?: ""
        raw.split(";").filter { it.contains("=") }.forEach { entry ->
            val parts = entry.split("=")
            val id = parts[0]
            val xy = parts.getOrNull(1)?.split(",")
            val x = xy?.getOrNull(0)?.toFloatOrNull()
            val y = xy?.getOrNull(1)?.toFloatOrNull()
            if ((id in CAT || id in ROCK) && x != null && y != null) {
                put(id, x.coerceIn(0.06f, 0.94f) to y.coerceIn(0.05f, 0.95f))
            }
        }
    }

    val bottomTabs = mutableStateListOf<String>().apply {
        val saved = p.getString("bottom_tabs", DEF_BOTTOM_TABS) ?: DEF_BOTTOM_TABS
        val filtered = saved.split(",").filter { it in ALL_NAV_TABS }.toMutableList()
        if ("sliders" !in filtered) filtered.add("sliders")
        if (filtered.isNotEmpty()) addAll(filtered) else addAll(DEF_BOTTOM_TABS.split(","))
    }

    var dpad by mutableStateOf(p.getBoolean("dpad", true))
    var top by mutableStateOf(p.getBoolean("top", true))
    var scale by mutableFloatStateOf(p.getFloat("scale", 1f).coerceIn(0.75f, 1.35f))
    var themeIndex by mutableIntStateOf(p.getInt("theme_idx", 0).coerceIn(0, THEMES.lastIndex))

    fun moveBottomTab(fromIndex: Int, delta: Int) {
        val toIndex = fromIndex + delta
        if (fromIndex in bottomTabs.indices && toIndex in bottomTabs.indices) {
            val temp = bottomTabs[fromIndex]
            bottomTabs[fromIndex] = bottomTabs[toIndex]
            bottomTabs[toIndex] = temp
            save()
        }
    }

    fun removeBottomTab(id: String) {
        if (id == "sliders") return
        if (bottomTabs.size > 1 && bottomTabs.remove(id)) {
            save()
        }
    }

    fun addBottomTab(id: String) {
        if (id in ALL_NAV_TABS && id !in bottomTabs) {
            bottomTabs.add(id)
            save()
        }
    }

    fun resetBottomTabs() {
        bottomTabs.clear()
        bottomTabs.addAll(DEF_BOTTOM_TABS.split(","))
        save()
    }

    fun sizeOf(id: String): Float = keySizes[id] ?: 1f

    fun setSize(id: String, value: Float) {
        keySizes[id] = value.coerceIn(0.70f, 1.35f)
        save()
    }

    fun resetSize(id: String) {
        keySizes.remove(id)
        save()
    }

    fun defaultPosFor(index: Int, totalCount: Int): Pair<Float, Float> {
        val cols = 3
        val rows = ((totalCount + cols - 1) / cols).coerceAtLeast(1)
        val r = index / cols
        val c = index % cols
        val nx = ((c + 0.5f) / cols.toFloat()).coerceIn(0.16f, 0.84f)
        val ny = ((r + 0.5f) / rows.toFloat()).coerceIn(0.12f, 0.88f)
        return nx to ny
    }

    fun effectivePos(id: String, index: Int = items.indexOf(id).coerceAtLeast(0)): Pair<Float, Float> {
        return keyPos[id] ?: defaultPosFor(index, items.size.coerceAtLeast(1))
    }

    fun setPos(id: String, nx: Float, ny: Float, persist: Boolean = true) {
        keyPos[id] = nx.coerceIn(0.06f, 0.94f) to ny.coerceIn(0.05f, 0.95f)
        if (persist) save()
    }

    fun swapPositions(firstId: String, secondId: String) {
        if (firstId == secondId) return
        val firstIndex = items.indexOf(firstId).coerceAtLeast(0)
        val secondIndex = items.indexOf(secondId).coerceAtLeast(0)
        val p1 = effectivePos(firstId, firstIndex)
        val p2 = effectivePos(secondId, secondIndex)
        keyPos[firstId] = p2
        keyPos[secondId] = p1
        save()
    }

    fun resetPos(id: String) {
        keyPos.remove(id)
        save()
    }

    /** Everything that "Reset layout" changes, so a reset can be undone. */
    class Snapshot(
        val items: List<String>,
        val sizes: Map<String, Float>,
        val pos: Map<String, Pair<Float, Float>>,
        val dpad: Boolean,
        val top: Boolean
    )

    fun snapshot() = Snapshot(items.toList(), keySizes.toMap(), keyPos.toMap(), dpad, top)

    fun restore(snap: Snapshot) {
        items.clear(); items.addAll(snap.items)
        keySizes.clear(); keySizes.putAll(snap.sizes)
        keyPos.clear(); keyPos.putAll(snap.pos)
        dpad = snap.dpad
        top = snap.top
        save()
    }

    /**
     * Restores the default button set, order, sizes and positions (buttons you removed come back).
     * Scale, theme and the bottom navigation have their own reset controls.
     */
    fun resetLayout(includeToggles: Boolean = true) {
        items.clear()
        items.addAll(DEF_LAYOUT.split(","))
        keySizes.clear()
        keyPos.clear()
        if (includeToggles) {
            dpad = true
            top = true
        }
        save()
    }

    fun resetAllPositions() {
        keyPos.clear()
        save()
    }

    fun moveItem(fromIndex: Int, delta: Int) {
        val toIndex = fromIndex + delta
        if (fromIndex in items.indices && toIndex in items.indices) {
            val temp = items[fromIndex]
            items[fromIndex] = items[toIndex]
            items[toIndex] = temp
            keyPos.remove(items[fromIndex])
            keyPos.remove(items[toIndex])
            save()
        }
    }

    fun moveItemToIndex(fromId: String, toIndex: Int) {
        val fromIndex = items.indexOf(fromId)
        if (fromIndex >= 0 && toIndex in items.indices && fromIndex != toIndex) {
            items.removeAt(fromIndex)
            items.add(toIndex, fromId)
            keyPos.clear()
            save()
        }
    }

    fun save() {
        val serializedSizes = keySizes.entries.joinToString(";") { "${it.key}:${it.value}" }
        val serializedPos = keyPos.entries.joinToString(";") { "${it.key}=${it.value.first},${it.value.second}" }
        p.edit()
            .putString("layout", items.joinToString(","))
            .putString("bottom_tabs", bottomTabs.joinToString(","))
            .putString("key_sizes", serializedSizes)
            .putString("key_pos", serializedPos)
            .putBoolean("dpad", dpad)
            .putBoolean("top", top)
            .putFloat("scale", scale.coerceIn(0.75f, 1.35f))
            .putInt("theme_idx", themeIndex)
            .apply()
    }

    fun reset() {
        items.clear()
        items.addAll(DEF_LAYOUT.split(","))
        bottomTabs.clear()
        bottomTabs.addAll(DEF_BOTTOM_TABS.split(","))
        keySizes.clear()
        keyPos.clear()
        dpad = true
        top = true
        scale = 1f
        save()
    }

    fun estH(): Float {
        val rows = ((items.size + 2) / 3).coerceAtLeast(1)
        val freeH = maxOf(260f, rows * 96f)
        return 50f + (if (top) 64f else 0f) + (if (dpad) 220f else 0f) + freeH
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val h = HidManager.get(this)
        val lay = RemoteLayout(this)
        val launcher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { h.start() }
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
            perms.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Only ask for what is missing, and only on a fresh start (not after every rotation).
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty() && savedInstanceState == null) {
            launcher.launch(missing.toTypedArray())
        }
        setContent { App(h, lay) }
    }

    // Optional: use the phone's volume rocker as the TV volume while the app is open.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val h = HidManager.get(this)
        if (h.volumeKeys && h.connected) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> { h.consumer(0xE9); return true }
                KeyEvent.KEYCODE_VOLUME_DOWN -> { h.consumer(0xEA); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}

// ---------- icons (24x24 grid) ----------
@Composable
fun Ic(k: String, sz: Dp = 24.dp, color: Color = LocalAppTheme.current.textPrimary) {
    Canvas(Modifier.size(sz)) {
        val s = this.size.width / 24f
        val sw = 2.15f * s
        val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun Path.m(x: Float, y: Float) = moveTo(x * s, y * s)
        fun Path.l(x: Float, y: Float) = lineTo(x * s, y * s)
        fun ln(a: Float, b: Float, c: Float, d: Float) =
            drawLine(color, Offset(a * s, b * s), Offset(c * s, d * s), sw, StrokeCap.Round)
        fun line(p: Path) = drawPath(p, color, style = st)
        fun solid(p: Path) { drawPath(p, color); drawPath(p, color, style = st) }
        fun spk() = solid(Path().apply { m(4f, 10f); l(8f, 10f); l(13f, 6f); l(13f, 18f); l(8f, 14f); l(4f, 14f); close() })
        fun wave(r: Float) = drawArc(color, -50f, 100f, false, Offset((13f - r) * s, (12f - r) * s),
            Size(2f * r * s, 2f * r * s), style = st)
        when (k) {
            "up" -> line(Path().apply { m(6f, 15f); l(12f, 9f); l(18f, 15f) })
            "down" -> line(Path().apply { m(6f, 9f); l(12f, 15f); l(18f, 9f) })
            "left" -> line(Path().apply { m(15f, 6f); l(9f, 12f); l(15f, 18f) })
            "right" -> line(Path().apply { m(9f, 6f); l(15f, 12f); l(9f, 18f) })
            "back" -> line(Path().apply { m(19f, 12f); l(5f, 12f); m(11f, 6f); l(5f, 12f); l(11f, 18f) })
            "home" -> line(Path().apply { m(4f, 11f); l(12f, 4f); l(20f, 11f); m(6f, 10f); l(6f, 20f); l(18f, 20f); l(18f, 10f) })
            "menu" -> { ln(5f, 7f, 19f, 7f); ln(5f, 12f, 19f, 12f); ln(5f, 17f, 19f, 17f) }
            "plus" -> { ln(12f, 5f, 12f, 19f); ln(5f, 12f, 19f, 12f) }
            "minus" -> ln(5f, 12f, 19f, 12f)
            "close" -> { ln(6f, 6f, 18f, 18f); ln(18f, 6f, 6f, 18f) }
            "check" -> line(Path().apply { m(5f, 12f); l(10f, 17f); l(19f, 7f) })
            "play" -> solid(Path().apply { m(8f, 5f); l(19f, 12f); l(8f, 19f); close() })
            "next" -> { solid(Path().apply { m(6f, 5f); l(16f, 12f); l(6f, 19f); close() }); ln(19f, 5f, 19f, 19f) }
            "prev" -> { solid(Path().apply { m(18f, 5f); l(8f, 12f); l(18f, 19f); close() }); ln(5f, 5f, 5f, 19f) }
            "pp" -> { solid(Path().apply { m(3f, 6f); l(11f, 12f); l(3f, 18f); close() }); ln(15f, 6f, 15f, 18f); ln(20f, 6f, 20f, 18f) }
            "ff" -> {
                solid(Path().apply { m(3f, 6f); l(11f, 12f); l(3f, 18f); close() })
                solid(Path().apply { m(12f, 6f); l(20f, 12f); l(12f, 18f); close() })
            }
            "rw" -> {
                solid(Path().apply { m(21f, 6f); l(13f, 12f); l(21f, 18f); close() })
                solid(Path().apply { m(12f, 6f); l(4f, 12f); l(12f, 18f); close() })
            }
            "stop" -> solid(Path().apply { m(7f, 7f); l(17f, 7f); l(17f, 17f); l(7f, 17f); close() })
            "volup" -> { spk(); wave(5f); wave(8f) }
            "voldown" -> { spk(); wave(5f) }
            "mute" -> { spk(); ln(16f, 9f, 21f, 15f); ln(21f, 9f, 16f, 15f) }
            "power" -> {
                drawArc(color, -60f, 300f, false, Offset(5f * s, 5f * s), Size(14f * s, 14f * s), style = st)
                ln(12f, 3f, 12f, 11f)
            }
            "full" -> line(Path().apply {
                m(4f, 9f); l(4f, 4f); l(9f, 4f); m(15f, 4f); l(20f, 4f); l(20f, 9f)
                m(20f, 15f); l(20f, 20f); l(15f, 20f); m(9f, 20f); l(4f, 20f); l(4f, 15f)
            })
            "exit" -> line(Path().apply {
                m(9f, 4f); l(9f, 9f); l(4f, 9f); m(15f, 4f); l(15f, 9f); l(20f, 9f)
                m(20f, 15f); l(15f, 15f); l(15f, 20f); m(4f, 15f); l(9f, 15f); l(9f, 20f)
            })
            "edit" -> { line(Path().apply { m(4f, 20f); l(5f, 15f); l(16f, 4f); l(20f, 8f); l(9f, 19f); close() }); ln(13f, 7f, 17f, 11f) }
            "remote" -> {
                drawRoundRect(color, Offset(6.5f * s, 2f * s), Size(11f * s, 20f * s), CornerRadius(5.5f * s), style = st)
                drawCircle(color, 2.3f * s, Offset(12f * s, 8.5f * s), style = st)
                ln(10.2f, 14.5f, 13.8f, 14.5f)
                ln(10.2f, 17.5f, 13.8f, 17.5f)
            }
            "pad" -> {
                drawRoundRect(color, Offset(2.5f * s, 3.5f * s), Size(19f * s, 17f * s), CornerRadius(6f * s), style = st)
                ln(2.5f, 14.5f, 21.5f, 14.5f)
                ln(12f, 14.5f, 12f, 20.5f)
                drawCircle(color, 1.1f * s, Offset(16.5f * s, 9f * s))
            }
            "keys" -> {
                drawRoundRect(color, Offset(2f * s, 5f * s), Size(20f * s, 14f * s), CornerRadius(4.5f * s), style = st)
                listOf(6f, 10f, 14f, 18f).forEach { drawCircle(color, 0.95f * s, Offset(it * s, 9.5f * s)) }
                listOf(7.5f, 12f, 16.5f).forEach { drawCircle(color, 0.95f * s, Offset(it * s, 12.5f * s)) }
                ln(7.5f, 15.8f, 16.5f, 15.8f)
            }
            "bt" -> {
                line(Path().apply { m(7.5f, 7.5f); l(16.5f, 16.5f); l(12f, 21f); l(12f, 3f); l(16.5f, 7.5f); l(7.5f, 16.5f) })
                drawCircle(color, 1.1f * s, Offset(18.8f * s, 12f * s))
            }
            "gamepad" -> {
                drawRoundRect(color, Offset(2.5f * s, 6.5f * s), Size(19f * s, 11f * s), CornerRadius(5.5f * s), style = st)
                drawCircle(color, 1.8f * s, Offset(7.5f * s, 12f * s))
                drawCircle(color, 1.1f * s, Offset(16.5f * s, 10.5f * s))
                drawCircle(color, 1.1f * s, Offset(18.5f * s, 13.5f * s))
                ln(10.5f, 10.5f, 10.5f, 13.5f)
                ln(9f, 12f, 12f, 12f)
            }
            "sliders" -> {
                ln(3.5f, 6.5f, 12.5f, 6.5f); ln(17.5f, 6.5f, 20.5f, 6.5f)
                drawCircle(color, 2.3f * s, Offset(15f * s, 6.5f * s), style = st)
                ln(3.5f, 12f, 6.5f, 12f); ln(11.5f, 12f, 20.5f, 12f)
                drawCircle(color, 2.3f * s, Offset(9f * s, 12f * s), style = st)
                ln(3.5f, 17.5f, 11.5f, 17.5f); ln(16.5f, 17.5f, 20.5f, 17.5f)
                drawCircle(color, 2.3f * s, Offset(14f * s, 17.5f * s), style = st)
            }
            "search" -> { drawCircle(color, 6f * s, Offset(10.5f * s, 10.5f * s), style = st); ln(15f, 15f, 20f, 20f) }
            "trash" -> line(Path().apply {
                m(5f, 7f); l(19f, 7f); m(9f, 7f); l(9f, 4f); l(15f, 4f); l(15f, 7f)
                m(7f, 7f); l(8f, 20f); l(16f, 20f); l(17f, 7f)
            })
            "send" -> { line(Path().apply { m(4f, 4f); l(20f, 12f); l(4f, 20f); l(7f, 12f); close() }); ln(7f, 12f, 20f, 12f) }
            "bksp" -> {
                line(Path().apply { m(9f, 6f); l(20f, 6f); l(20f, 18f); l(9f, 18f); l(3f, 12f); close() })
                ln(12f, 9f, 17f, 15f); ln(17f, 9f, 12f, 15f)
            }
            "enter" -> line(Path().apply { m(19f, 5f); l(19f, 13f); l(6f, 13f); m(10f, 9f); l(6f, 13f); l(10f, 17f) })
            else -> {}
        }
    }
}

// ---------- shared pieces ----------
/**
 * Fires [onClick] immediately on touch-down and, if the finger stays down longer than
 * [initialDelayMs], keeps firing every [repeatIntervalMs] until release.
 */
@Composable
fun Modifier.repeatPress(
    initialDelayMs: Long = 550L,
    repeatIntervalMs: Long = 90L,
    onClick: () -> Unit
): Modifier {
    // pointerInput(Unit) lives for the whole composition, so always call the newest lambda.
    val current by rememberUpdatedState(onClick)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            current()
            // withTimeoutOrNull returns non-null only if the finger lifted / gesture was
            // cancelled before the delay ran out, i.e. a plain tap: do not repeat.
            var ended: Boolean? = withTimeoutOrNull(initialDelayMs) {
                waitForUpOrCancellation()
                true
            }
            while (ended == null) {
                // Safety net: never keep repeating if the finger is already up.
                if (currentEvent.changes.all { !it.pressed }) break
                current()
                ended = withTimeoutOrNull(repeatIntervalMs) {
                    waitForUpOrCancellation()
                    true
                }
            }
        }
    }
}

@Composable
fun Modifier.btn(
    shape: Shape = PillShape,
    bg: Brush?,
    press: Float = 0.86f,
    repeat: Boolean = true,
    enabled: Boolean = true,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val h = HidManager.get(LocalContext.current)
    val ctx = LocalContext.current
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    // Quick taps still dip visibly: on release, finish most of the press before springing back.
    val scale = remember { Animatable(1f) }
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(src, press) {
        src.interactions.filterIsInstance<PressInteraction>().collectLatest {
            if (it is PressInteraction.Press) {
                repeated = false
                scale.animateTo(press, tween(70))
            } else {
                if (it is PressInteraction.Release && scale.value > (1f + press) / 2f) {
                    scale.animateTo(press, tween(50))
                }
                scale.animateTo(1f, bouncySpring(0.5f, 500f))
            }
        }
    }

    val current by rememberUpdatedState(onClick)
    fun fire(buzz: Boolean = true) {
        if (haptic && buzz && h.shouldBuzz) hapticTick(ctx)
        current()
    }
    // Repeat only while clickable reports a press, so a scroll or swipe never sends a key.
    LaunchedEffect(down) {
        if (down && repeat && enabled) {
            repeated = false
            delay(450)
            while (true) { fire(buzz = !repeated); repeated = true; delay(90) }
        }
    }

    return this.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .clip(shape)
        .then(if (bg != null) Modifier.background(bg) else Modifier)
        .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled) {
            if (!repeated) fire()
            repeated = false
        }
}

@Composable
fun Scaled(f: Float, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * f, d.fontScale)) { content() }
}

@Composable
fun GradBtn(
    label: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    on: Boolean = true,
    compact: Boolean = false,
    repeat: Boolean = true,
    onClick: () -> Unit
) {
    val h = HidManager.get(LocalContext.current)
    val theme = LocalAppTheme.current
    val bg: Brush = if (on) Brush.linearGradient(PAL[h.accent]) else SolidColor(theme.key)
    val contentColor = if (on) onAccent(h.accent) else theme.textPrimary
    val iconSize = if (compact) 17.dp else 22.dp
    val fontSize = if (compact) 13.sp else 16.sp
    Row(
        modifier.btn(PillShape, bg, 0.95f, repeat = repeat, onClick = onClick),
        Arrangement.Center, Alignment.CenterVertically
    ) {
        if (icon != null) {
            Ic(icon, iconSize, contentColor)
            Spacer(Modifier.width(if (compact) 5.dp else 8.dp))
        }
        Text(label, color = contentColor, fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RBtn(
    icon: String,
    size: Dp = 50.dp,
    grad: Boolean = false,
    txt: String = "",
    selected: Boolean = false,
    swapTarget: Boolean = false,
    enabled: Boolean = true,
    repeat: Boolean = true,
    onClick: () -> Unit
) {
    val h = HidManager.get(LocalContext.current)
    val theme = LocalAppTheme.current
    val bg: Brush = if (grad) Brush.linearGradient(PAL[h.accent]) else SolidColor(theme.key)
    val contentColor = if (grad) Color.White else theme.textPrimary
    val animSize by animateDpAsState(size, bouncySpring(0.56f, 440f), label = "rbtnSize")
    val borderColor = when {
        swapTarget -> PAL[h.accent][1]
        selected -> theme.textPrimary
        else -> Color.Transparent
    }
    Box(
        Modifier.size(animSize)
            .then(if (selected || swapTarget) Modifier.border(2.5.dp, borderColor, CircleShape) else Modifier)
            .btn(CircleShape, bg, repeat = repeat, enabled = enabled, onClick = onClick),
        Alignment.Center
    ) {
        if (txt.isNotEmpty()) Text(txt, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        else Ic(icon, animSize * 0.42f, contentColor)
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalAppTheme.current
    Card(
        Modifier.fillMaxWidth(),
        PillCardShape,
        CardDefaults.cardColors(containerColor = theme.card),
        border = if (theme.isLight) BorderStroke(1.dp, theme.border) else null
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = theme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
fun CollapsibleCard(
    title: String,
    defaultExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppTheme.current
    var expanded by rememberSaveable(title) { mutableStateOf(defaultExpanded) }
    val rot by animateFloatAsState(if (expanded) 0f else 180f, label = "chev_$title")
    Card(
        Modifier.fillMaxWidth(),
        PillCardShape,
        CardDefaults.cardColors(containerColor = theme.card),
        border = if (theme.isLight) BorderStroke(1.dp, theme.border) else null
    ) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(PillCardShape)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                Arrangement.SpaceBetween,
                Alignment.CenterVertically
            ) {
                Text(title, color = theme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.graphicsLayer { rotationZ = rot }) { Ic("up", 20.dp, theme.textDim) }
            }
            if (expanded) {
                Column(
                    Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) { content() }
            }
        }
    }
}

/** Connection pill. Tap it to switch between recent devices or open device management. */
@Composable
fun StatusPill(
    h: HidManager,
    dot: Color,
    pulse: () -> Float,
    compact: Boolean,
    onManage: () -> Unit
) {
    val theme = LocalAppTheme.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(PillShape)
                .background(theme.card)
                .border(1.dp, theme.border, PillShape)
                .clickable { menu = true }
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(if (compact) 7.dp else 9.dp)
                    .graphicsLayer {
                        val sc = if (h.connected) pulse() else 1f
                        scaleX = sc
                        scaleY = sc
                    }
                    .clip(CircleShape)
                    .background(dot)
            )
            Spacer(Modifier.width(if (compact) 6.dp else 10.dp))
            // Compact header shows just the device name when connected; the long form shows the status.
            val text = if (compact && h.connected) h.connectedName else h.status
            AnimatedContent(
                text,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically(bouncySpring(0.58f, 460f)) { it / 2 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 2 })
                },
                label = "status"
            ) { s ->
                Text(
                    s,
                    color = theme.textPrimary,
                    fontSize = if (compact) 11.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = if (compact) 110.dp else 260.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Ic("down", if (compact) 14.dp else 16.dp, theme.textDim)
        }
        DeviceSwitcherMenu(h, menu, { menu = false }, onManage)
    }
}

@Composable
fun DeviceSwitcherMenu(h: HidManager, expanded: Boolean, onDismiss: () -> Unit, onManage: () -> Unit) {
    val theme = LocalAppTheme.current
    val recent = remember(expanded, h.tick) { if (expanded) h.recentDevices() else emptyList() }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(theme.card)
    ) {
        Text(
            "Switch device",
            color = theme.textDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
        if (recent.isEmpty()) {
            DropdownMenuItem(
                text = { Text("No recent devices yet", color = theme.textDim) },
                enabled = false,
                onClick = {}
            )
        }
        recent.forEach { d ->
            val on = h.isConnectedTo(d)
            DropdownMenuItem(
                text = {
                    Column {
                        Text(d.name ?: d.address, color = theme.textPrimary, fontSize = 15.sp)
                        Text(
                            if (on) "Connected" else "Tap to switch",
                            color = if (on) Color(0xFF30D158) else theme.textDim,
                            fontSize = 11.sp
                        )
                    }
                },
                onClick = {
                    onDismiss()
                    if (!on) h.switchTo(d)
                }
            )
        }
        HorizontalDivider(color = theme.border)
        if (h.connected) {
            DropdownMenuItem(
                text = { Text("Disconnect", color = theme.textPrimary) },
                onClick = { onDismiss(); h.disconnect() }
            )
        }
        DropdownMenuItem(
            text = { Text("Manage devices…", color = theme.textPrimary) },
            onClick = { onDismiss(); onManage() }
        )
    }
}

@Composable
fun DeviceRow(name: String, sub: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Row(
        Modifier.fillMaxWidth().btn(PillShape, null, 0.95f, repeat = false, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(theme.key), Alignment.Center) {
            Ic("bt", 22.dp, theme.textPrimary)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(name, color = theme.textPrimary, fontSize = 17.sp)
            Text(sub, color = theme.textDim, fontSize = 13.sp)
        }
    }
}

// ---------- app shell ----------
@Composable
fun App(h: HidManager, lay: RemoteLayout) {
    var activeTabKey by rememberSaveable { mutableStateOf("remote") }
    var editing by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(false) }
    var hideHeader by remember { mutableStateOf(false) }
    val view = LocalView.current
    val screenStates = rememberSaveableStateHolder()
    val lifecycleOwner = LocalLifecycleOwner.current
    val theme = THEMES[lay.themeIndex.coerceIn(0, THEMES.lastIndex)]

    DisposableEffect(lifecycleOwner, h) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                h.onResumeSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val immersive = full || (activeTabKey == "gamepad" && !editing)
    LaunchedEffect(immersive, theme.isLight, h.keepAwake) {
        val w = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(w, view)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.isAppearanceLightStatusBars = theme.isLight
        c.isAppearanceLightNavigationBars = theme.isLight
        if (immersive) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = immersive || h.keepAwake
    }
    LaunchedEffect(activeTabKey, editing) {
        if (activeTabKey != "remote" || editing) hideHeader = false
    }
    BackHandler(full) { full = false }
    BackHandler(editing && !full) { editing = false }
    var backPressedTime by remember { mutableStateOf(0L) }
    val ctx = LocalContext.current
    BackHandler(!full && !editing) {
        if (activeTabKey != "remote") {
            activeTabKey = "remote"
        } else {
            if (System.currentTimeMillis() - backPressedTime < 2000L) {
                (ctx as? Activity)?.finish()
            } else {
                backPressedTime = System.currentTimeMillis()
                Toast.makeText(ctx, "Press back again to exit", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val currentScreen = if (editing) "editor" else activeTabKey
    val isRemote = currentScreen == "remote"
    var isRearranging by rememberSaveable { mutableStateOf(false) }

    // The infinite animation only exists while connected (saves battery when idle).
    // Keep it as a State and read it only inside graphicsLayer {} (draw phase). Reading the
    // value directly here would recompose the whole App on every animation frame.
    val pulseState: State<Float> = if (h.connected) {
        val infiniteTransition = rememberInfiniteTransition(label = "ledPulse")
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }
    val pulseScale by pulseState

    CompositionLocalProvider(LocalAppTheme provides theme) {
        MaterialTheme(
            colorScheme = if (theme.isLight) {
                lightColorScheme(background = theme.bg, surface = theme.card)
            } else {
                darkColorScheme(background = theme.bg, surface = theme.card)
            }
        ) {
            if (h.powerPrompt) AlertDialog(
                onDismissRequest = { h.dismissPowerPrompt() },
                title = { Text("Send Power?") },
                text = { Text("This switches the connected TV or PC on, off or to standby.") },
                confirmButton = { TextButton(onClick = { h.confirmPowerNow() }) { Text("Power") } },
                dismissButton = { TextButton(onClick = { h.dismissPowerPrompt() }) { Text("Cancel") } }
            )
            val mode = when {
                activeTabKey == "gamepad" && !editing -> "gamepad"
                full -> "full"
                else -> "main"
            }
            AnimatedContent(
                mode, Modifier.fillMaxSize().background(theme.bg),
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(bouncySpring(0.62f, 380f), 0.94f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), 0.96f))
                }, label = "fs"
            ) { m ->
                if (m == "gamepad") {
                    GamepadScreen(h) { activeTabKey = "remote" }
                } else if (m == "full") {
                    FullScreen(h, lay) { full = false }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        Scaffold(
                            containerColor = theme.bg,
                        ) { pad ->
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(pad)
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val dot by animateColorAsState(
                                    if (h.connected) Color(0xFF30D158) else Color(0xFFFF453A),
                                    bouncySpring(0.55f, 420f),
                                    label = "dot"
                                )
                                AnimatedVisibility(
                                    visible = !(isRemote && hideHeader),
                                    enter = fadeIn(tween(180)) + expandVertically(bouncySpring(0.6f, 420f)),
                                    exit = fadeOut(tween(150)) + shrinkVertically(tween(160))
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                                        Arrangement.SpaceBetween,
                                        Alignment.CenterVertically
                                    ) {
                                        Text(
                                            when {
                                                editing -> "Edit remote"
                                                isRemote -> "BT Remote"
                                                else -> ALL_NAV_TABS[activeTabKey]?.first ?: "BT Remote"
                                            },
                                            color = theme.textPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(h, dot, { pulseScale }, compact = true) {
                                                editing = false; activeTabKey = "bt"
                                            }
                                            if (isRemote) Box(
                                                Modifier
                                                    .size(34.dp)
                                                    .btn(CircleShape, SolidColor(theme.card), 0.86f, repeat = false, haptic = false) { full = true }
                                                    .border(1.dp, theme.border, CircleShape),
                                                Alignment.Center
                                            ) { Ic("full", 16.dp, theme.textPrimary) }
                                        }
                                    }
                                }
                                Box(Modifier.weight(1f).fillMaxWidth()) {
                                    AnimatedContent(
                                        currentScreen, Modifier.fillMaxSize(),
                                        transitionSpec = {
                                            fun pos(x: String) = lay.bottomTabs.indexOf(x)
                                                .let { if (it < 0) lay.bottomTabs.size else it }
                                            val dir = if (pos(targetState) > pos(initialState)) 1 else -1
                                            (slideInHorizontally(tween(280)) { dir * it / 5 } + fadeIn(tween(220, delayMillis = 60))) togetherWith
                                                    (slideOutHorizontally(tween(280)) { -dir * it / 5 } + fadeOut(tween(90)))
                                        }, label = "page"
                                    ) { screen ->
                                        screenStates.SaveableStateProvider(screen) {
                                            val sc = if (screen == "remote" || screen == "pad" || screen == "gamepad" || screen == "editor") Modifier.fillMaxSize()
                                            else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                            Box(sc) {
                                                when (screen) {
                                                    "remote" -> RemoteTab(
                                                        h = h,
                                                        lay = lay,
                                                        isRearranging = isRearranging,
                                                        onStopRearrange = { isRearranging = false },
                                                        onScrollHeader = { shouldHide -> hideHeader = shouldHide }
                                                    )
                                                    "pad" -> TouchTab(h)
                                                    "keys" -> KeyboardTab(h)
                                                    "gamepad" -> Unit // drawn full screen, see GamepadScreen
                                                    "bt" -> DevicesTab(h)
                                                    "sliders" -> SettingsTab(
                                                        h = h,
                                                        lay = lay,
                                                        onStartRearrange = { activeTabKey = "remote"; isRearranging = true },
                                                        onOpenEditor = { editing = true }
                                                    )
                                                    else -> EditorTab(h, lay) { editing = false }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating bottom navigation bar above screen
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(start = 12.dp, end = 12.dp, bottom = 16.dp)
                                .fillMaxWidth()
                                .graphicsLayer { shadowElevation = 22f }
                                .clip(OneUiNavShape)
                                .background(Brush.verticalGradient(listOf(theme.navBg, theme.navBg.copy(alpha = 0.88f))))
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                lay.bottomTabs.forEach { key ->
                                    val t = ALL_NAV_TABS[key] ?: return@forEach
                                    val sel = activeTabKey == key && !editing
                                    val pillBg by animateColorAsState(
                                        if (sel) theme.navActivePill else Color.Transparent,
                                        tween(200),
                                        label = "pillBg_$key"
                                    )
                                    val iconTint by animateColorAsState(
                                        if (sel) PAL[h.accent][1] else theme.textDim,
                                        tween(200),
                                        label = "tc_$key"
                                    )
                                    // The selected tab gets extra room for its label.
                                    val tabWeight by animateFloatAsState(if (sel) 1.6f else 1f, tween(200), label = "tw_$key")
                                    Column(
                                        Modifier
                                            .weight(tabWeight)
                                            .clip(OneUiNavShape)
                                            .background(pillBg)
                                            .clickable {
                                                editing = false
                                                activeTabKey = key
                                            }
                                            .padding(horizontal = 2.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Ic(t.second, 22.dp, iconTint)
                                        AnimatedVisibility(
                                            visible = sel,
                                            enter = fadeIn(tween(150)) + expandVertically(tween(150)),
                                            exit = fadeOut(tween(120)) + shrinkVertically(tween(120))
                                        ) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                t.first,
                                                color = theme.textPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- the remote ----------
@Composable
fun DPad(h: HidManager) {
    val theme = LocalAppTheme.current
    val dpadGrad = if (theme.isLight) {
        listOf(Color(0xFFE3E8F2), Color(0xFFD5DCE9))
    } else {
        listOf(Color(0xFF2A2A2F), Color(0xFF18181B))
    }
    Box(
        Modifier.size(206.dp).clip(CircleShape)
            .background(Brush.radialGradient(dpadGrad))
            .border(1.dp, theme.border, CircleShape)
    ) {
        Zone(Alignment.TopCenter, "up") { h.key(0x52) }
        Zone(Alignment.BottomCenter, "down") { h.key(0x51) }
        Zone(Alignment.CenterStart, "left") { h.key(0x50) }
        Zone(Alignment.CenterEnd, "right") { h.key(0x4F) }
        Box(
            Modifier.align(Alignment.Center).size(78.dp)
                .btn(CircleShape, Brush.linearGradient(PAL[h.accent]), 0.88f) { h.key(0x28) },
            Alignment.Center
        ) { Text("OK", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun BoxScope.Zone(a: Alignment, icon: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Box(Modifier.align(a).size(56.dp).btn(CircleShape, null, 0.82f, onClick = onClick), Alignment.Center) {
        Ic(icon, 26.dp, theme.textPrimary)
    }
}

@Composable
fun Rocker(
    label: String,
    scale: Float = 1f,
    selected: Boolean = false,
    swapTarget: Boolean = false,
    up: () -> Unit,
    down: () -> Unit,
    enabled: Boolean = true
) {
    val theme = LocalAppTheme.current
    val animScale by animateFloatAsState(scale, bouncySpring(0.56f, 440f), label = "rockScale")
    val borderColor = when {
        swapTarget -> Color(0xFF38EF7D)
        selected -> theme.textPrimary
        else -> Color.Transparent
    }
    Column(
        Modifier
            .width(56.dp * animScale)
            .height(122.dp * animScale)
            .clip(PillShape)
            .background(theme.key)
            .then(if (selected || swapTarget) Modifier.border(2.5.dp, borderColor, PillShape) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.weight(1f).fillMaxWidth().btn(RectangleShape, null, 0.94f, enabled = enabled, onClick = up), Alignment.Center) {
            Ic("plus", 21.dp * animScale, theme.textPrimary)
        }
        Text(label, color = theme.textDim, fontSize = (10f * animScale).sp, fontWeight = FontWeight.Bold)
        Box(Modifier.weight(1f).fillMaxWidth().btn(RectangleShape, null, 0.94f, enabled = enabled, onClick = down), Alignment.Center) {
            Ic("minus", 21.dp * animScale, theme.textPrimary)
        }
    }
}

@Composable
fun KeyCell(
    id: String,
    h: HidManager,
    lay: RemoteLayout,
    enabled: Boolean = true,
    swapTarget: Boolean = false
) {
    val s = lay.sizeOf(id)
    when (id) {
        "vol" -> Rocker(
            "VOL", s, false, swapTarget,
            { h.consumer(0xE9) }, { h.consumer(0xEA) }, enabled
        )
        "ch" -> Rocker(
            "CH", s, false, swapTarget,
            { h.consumer(0x9C) }, { h.consumer(0x9D) }, enabled
        )
        else -> CAT[id]?.let { k ->
            RBtn(
                k.ic, 50.dp * s, k.grad, k.txt,
                swapTarget = swapTarget, enabled = enabled,
                repeat = id != "mute" && id != "pp"
            ) { k.act(h) }
        }
    }
}

@Composable
fun DraggableKeyWrapper(
    id: String,
    index: Int,
    containerSize: IntSize,
    centers: MutableMap<String, Offset>,
    h: HidManager,
    lay: RemoteLayout,
    draggingId: String?,
    swapTargetId: String?,
    onDragStart: (String) -> Unit,
    onDragMove: (String, Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val ctx = LocalContext.current
    var itemSize by remember { mutableStateOf(IntSize.Zero) }
    val isDragging = draggingId == id

    val pos = lay.effectivePos(id, index)
    var dragOffset by remember(id) { mutableStateOf(Offset.Zero) }

    val baseX = if (containerSize.width > 0) (containerSize.width * pos.first) - itemSize.width * 0.5f else 0f
    val baseY = if (containerSize.height > 0) (containerSize.height * pos.second) - itemSize.height * 0.5f else 0f

    val maxX = (containerSize.width - itemSize.width).coerceAtLeast(0).toFloat()
    val maxY = (containerSize.height - itemSize.height).coerceAtLeast(0).toFloat()

    val currentX = if (isDragging) (baseX + dragOffset.x).coerceIn(0f, maxX) else baseX
    val currentY = if (isDragging) (baseY + dragOffset.y).coerceIn(0f, maxY) else baseY

    // The pointerInput block below lives across recompositions. It must read the LATEST
    // positions/sizes instead of the values captured when it was first created.
    val latestBaseX by rememberUpdatedState(baseX)
    val latestBaseY by rememberUpdatedState(baseY)
    val latestMaxX by rememberUpdatedState(maxX)
    val latestMaxY by rememberUpdatedState(maxY)
    val latestContainer by rememberUpdatedState(containerSize)
    val latestItemSize by rememberUpdatedState(itemSize)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestSwapTarget by rememberUpdatedState(swapTargetId)

    LaunchedEffect(currentX, currentY, itemSize) {
        if (itemSize.width > 0 && itemSize.height > 0) {
            centers[id] = Offset(currentX + itemSize.width * 0.5f, currentY + itemSize.height * 0.5f)
        }
    }

    val liftScale by animateFloatAsState(
        if (isDragging) 1.14f else 1f,
        bouncySpring(0.52f, 480f),
        label = "lift_$id"
    )

    Box(
        Modifier
            .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                shadowElevation = if (isDragging) 20f else 0f
            }
            .onSizeChanged { itemSize = it }
            .pointerInput(id) {
                detectDragGestures(
                    onDragStart = {
                        dragOffset = Offset.Zero
                        latestOnDragStart(id)
                        if (h.shouldBuzz) hapticTick(ctx, 60L)
                    },
                    onDragEnd = {
                        val cs = latestContainer
                        val isz = latestItemSize
                        if (cs.width > 0 && cs.height > 0) {
                            val finalCenterX = (latestBaseX + dragOffset.x).coerceIn(0f, latestMaxX) + isz.width * 0.5f
                            val finalCenterY = (latestBaseY + dragOffset.y).coerceIn(0f, latestMaxY) + isz.height * 0.5f
                            val dropX = (finalCenterX / cs.width.toFloat()).coerceIn(0.06f, 0.94f)
                            val dropY = (finalCenterY / cs.height.toFloat()).coerceIn(0.05f, 0.95f)

                            // Dropped on another key -> swap them; otherwise keep it exactly where
                            // it was dropped. Other keys' custom positions are left untouched.
                            val target = latestSwapTarget
                            if (target != null) lay.swapPositions(id, target) else lay.setPos(id, dropX, dropY)
                        }
                        dragOffset = Offset.Zero
                        latestOnDragEnd()
                    },
                    onDragCancel = {
                        dragOffset = Offset.Zero
                        latestOnDragEnd()
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragOffset += amount
                        val isz = latestItemSize
                        val curCenter = Offset(
                            (latestBaseX + dragOffset.x).coerceIn(0f, latestMaxX) + isz.width * 0.5f,
                            (latestBaseY + dragOffset.y).coerceIn(0f, latestMaxY) + isz.height * 0.5f
                        )
                        latestOnDragMove(id, curCenter)
                    }
                )
            }
    ) {
        // enabled = false: grabbing a key to move it must NOT send that key to the TV.
        KeyCell(id, h, lay, enabled = false, swapTarget = swapTargetId == id)
    }
}

@Composable
fun RemoteBody(
    h: HidManager,
    lay: RemoteLayout,
    isLandscape: Boolean = false,
    isRearranging: Boolean = false
) {
    val theme = LocalAppTheme.current
    val density = LocalDensity.current
    val led by animateColorAsState(
        if (h.connected) Color(0xFF30D158) else theme.textDim.copy(alpha = 0.55f),
        bouncySpring(0.55f, 420f),
        label = "led"
    )
    var freeAreaSize by remember { mutableStateOf(IntSize.Zero) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var swapTargetId by remember { mutableStateOf<String?>(null) }
    val centers = remember { mutableStateMapOf<String, Offset>() }

    val rows = ((lay.items.size + 2) / 3).coerceAtLeast(1)
    val freeAreaHeight = maxOf(310, rows * 105).dp
    val remoteWidth = if (isLandscape) 480.dp else 308.dp

    // Each part is drawn exactly once (the old landscape layout drew power + D-pad twice).
    @Composable
    fun TopBar(modifier: Modifier) {
        if (lay.top) {
            Row(modifier, Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(led))
                RBtn("power", if (isLandscape) 42.dp else 46.dp, repeat = false) { h.requestPower() }
            }
        }
    }

    @Composable
    fun FreeArea(modifier: Modifier) {
        Box(
            modifier
                .height(freeAreaHeight)
                .onSizeChanged { freeAreaSize = it }
        ) {
            if (isRearranging) {
                val ordered = lay.items.mapIndexedNotNull { idx, id ->
                    if (id == draggingId) null else (idx to id)
                } + lay.items.mapIndexedNotNull { idx, id ->
                    if (id == draggingId) (idx to id) else null
                }

                ordered.forEach { (idx, id) ->
                    key(id) {
                        DraggableKeyWrapper(
                            id = id,
                            index = idx,
                            containerSize = freeAreaSize,
                            centers = centers,
                            h = h,
                            lay = lay,
                            draggingId = draggingId,
                            swapTargetId = swapTargetId,
                            onDragStart = { activeId ->
                                draggingId = activeId
                                swapTargetId = null
                            },
                            onDragMove = { activeId, curCenter ->
                                val nearest = lay.items
                                    .filter { it != activeId }
                                    .mapNotNull { otherId ->
                                        centers[otherId]?.let { c -> otherId to hypot(curCenter.x - c.x, curCenter.y - c.y) }
                                    }
                                    .minByOrNull { it.second }
                                swapTargetId = if (nearest != null && nearest.second < with(density) { 40.dp.toPx() }) nearest.first else null
                            },
                            onDragEnd = {
                                draggingId = null
                                swapTargetId = null
                            }
                        )
                    }
                }
            } else {
                lay.items.forEachIndexed { idx, id ->
                    val pos = lay.effectivePos(id, idx)
                    val s = lay.sizeOf(id)
                    val widthDp = if (id == "vol" || id == "ch") 56.dp * s else 50.dp * s
                    val heightDp = if (id == "vol" || id == "ch") 122.dp * s else 50.dp * s
                    val wPx = with(density) { widthDp.toPx() }
                    val hPx = with(density) { heightDp.toPx() }

                    val baseX = if (freeAreaSize.width > 0) (freeAreaSize.width * pos.first) - (wPx * 0.5f) else 0f
                    val baseY = if (freeAreaSize.height > 0) (freeAreaSize.height * pos.second) - (hPx * 0.5f) else 0f
                    Box(
                        Modifier.offset { IntOffset(baseX.roundToInt(), baseY.roundToInt()) }
                    ) {
                        KeyCell(id, h, lay)
                    }
                }
            }
        }
    }

    Box(
        Modifier
            .width(remoteWidth)
            .clip(PillRemoteShape)
            .background(Brush.verticalGradient(listOf(theme.remoteTop, theme.remoteBottom)))
            .border(1.dp, theme.border, PillRemoteShape)
    ) {
        if (isLandscape) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TopBar(Modifier.width(206.dp))
                    if (lay.dpad) DPad(h)
                }
                FreeArea(Modifier.weight(1f))
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp, horizontal = 20.dp)
                    .animateContentSize(bouncySpring(0.58f, 380f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TopBar(Modifier.fillMaxWidth())
                if (lay.dpad) DPad(h)
                FreeArea(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun RemoteTab(
    h: HidManager,
    lay: RemoteLayout,
    isRearranging: Boolean = false,
    onStopRearrange: () -> Unit = {},
    onScrollHeader: (Boolean) -> Unit
) {
    val scrollState = rememberScrollState()
    val configuration = LocalConfiguration.current
    val ctx = LocalContext.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var undo by remember { mutableStateOf<RemoteLayout.Snapshot?>(null) }

    // Only hide the header when there is clearly more to scroll than the header's own height,
    // otherwise hiding it removes the overflow and it pops straight back.
    val minOverflow = with(LocalDensity.current) { 80.dp.toPx() }
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value to scrollState.maxValue }.collect { (value, max) ->
            if (value == 0) onScrollHeader(false)
            else if (value > 24 && max > minOverflow) onScrollHeader(true)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxFit = if (isLandscape) {
            (maxHeight.value / 450f).coerceIn(0.6f, 1.1f)
        } else {
            (maxWidth.value / 308f).coerceIn(0.75f, 1.35f)
        }
        val f = minOf(lay.scale, maxFit)
        Scaled(f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (isLandscape) Modifier.wrapContentSize(Alignment.Center) else Modifier.verticalScroll(scrollState))
                    .padding(bottom = 110.dp),
                Alignment.TopCenter
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isRearranging) {
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = OneUiNavShape,
                            colors = CardDefaults.cardColors(containerColor = LocalAppTheme.current.card),
                            border = BorderStroke(1.dp, PAL[h.accent][0])
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Rearranging Mode", color = LocalAppTheme.current.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Drag buttons to move or swap", color = LocalAppTheme.current.textDim, fontSize = 12.sp)
                                    if (undo != null) {
                                        Text(
                                            "Layout reset · Undo",
                                            color = PAL[h.accent][0],
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .clickable { undo?.let { lay.restore(it) }; undo = null }
                                                .padding(vertical = 6.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GradBtn("Reset", Modifier.width(76.dp).height(38.dp), "trash", false, repeat = false) {
                                        undo = lay.snapshot()
                                        lay.resetLayout(includeToggles = false)
                                        Toast.makeText(ctx, "Layout reset to default", Toast.LENGTH_SHORT).show()
                                    }
                                    GradBtn("Done", Modifier.width(80.dp).height(38.dp), "check", true, repeat = false) {
                                        onStopRearrange()
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    RemoteBody(h = h, lay = lay, isLandscape = isLandscape, isRearranging = isRearranging)
                }
            }
        }
    }
}

@Composable
fun FullScreen(h: HidManager, lay: RemoteLayout, onExit: () -> Unit) {
    val theme = LocalAppTheme.current
    BoxWithConstraints(Modifier.fillMaxSize().background(theme.bg).displayCutoutPadding()) {
        val f = minOf(maxWidth.value / 328f, maxHeight.value / lay.estH()).coerceIn(0.75f, 1.8f)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            Arrangement.Center, Alignment.CenterHorizontally
        ) { Scaled(f) { RemoteBody(h, lay) } }
        Box(
            Modifier.align(Alignment.BottomEnd).padding(20.dp).size(48.dp).alpha(0.8f)
                .btn(CircleShape, SolidColor(theme.key), 0.85f, repeat = false, haptic = false, onClick = onExit),
            Alignment.Center
        ) { Ic("exit", 22.dp, theme.textPrimary) }
    }
}

// ---------- layout editor ----------
@Composable
fun KIcon(id: String) {
    val theme = LocalAppTheme.current
    val k = CAT[id]
    when {
        k == null -> Ic(if (id == "vol") "volup" else "up", 22.dp, theme.textPrimary)
        k.txt.isNotEmpty() -> Text(k.txt, color = theme.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        else -> Ic(k.ic, 22.dp, theme.textPrimary)
    }
}

@Composable
fun MiniBtn(icon: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Box(Modifier.padding(start = 6.dp).size(38.dp).btn(CircleShape, SolidColor(theme.key), 0.85f, repeat = false, onClick = onClick), Alignment.Center) {
        Ic(icon, 18.dp, theme.textPrimary)
    }
}

@Composable
fun EditorTab(h: HidManager, lay: RemoteLayout, onDone: () -> Unit) {
    val theme = LocalAppTheme.current
    val acc = PAL[h.accent][0]
    val ctx = LocalContext.current
    val avail = (CAT.keys + ROCK.keys).filter { it !in lay.items }
    var undo by remember { mutableStateOf<RemoteLayout.Snapshot?>(null) }
    fun doReset() {
        undo = lay.snapshot()
        lay.resetLayout()
        Toast.makeText(ctx, "Layout reset to default", Toast.LENGTH_SHORT).show()
    }
    LazyColumn(
        Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item(key = "opts") {
            SectionCard("Layout") {
                ToggleRow("Show D-pad", lay.dpad, acc) { lay.dpad = it; lay.save() }
                ToggleRow("Show top bar (power)", lay.top, acc) { lay.top = it; lay.save() }
                Spacer(Modifier.height(4.dp))
                GradBtn("Reset layout to default", Modifier.fillMaxWidth().height(44.dp), "trash", false, compact = true, repeat = false) {
                    doReset()
                }
                if (undo != null) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Layout was reset", color = theme.textDim, fontSize = 13.sp)
                        TextButton(onClick = { undo?.let { lay.restore(it) }; undo = null }) {
                            Text("Undo", color = acc, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item(key = "t1") {
            Text(
                "Your buttons (reorder or remove)",
                color = theme.textDim,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp)
            )
        }
        itemsIndexed(lay.items.toList(), key = { _, id -> "k$id" }) { i, id ->
            var expanded by remember { mutableStateOf(false) }
            Column(
                Modifier.animateItem(
                    fadeInSpec = null,
                    placementSpec = bouncySpring(0.56f, 420f),
                    fadeOutSpec = null
                ).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(theme.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(theme.key), Alignment.Center) { KIcon(id) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).clickable { expanded = !expanded }) {
                        Text(nameOf(id), color = theme.textPrimary, fontSize = 16.sp)
                        Text("Size: ${(lay.sizeOf(id) * 100).toInt()}% (tap to resize)", color = theme.textDim, fontSize = 12.sp)
                    }
                    MiniBtn("up") { lay.moveItem(i, -1) }
                    MiniBtn("down") { lay.moveItem(i, 1) }
                    MiniBtn("close") {
                        lay.items.remove(id)
                        lay.keyPos.remove(id)
                        lay.keySizes.remove(id)
                        lay.save()
                    }
                }
                AnimatedVisibility(visible = expanded) {
                    Column(Modifier.padding(top = 8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Button size", color = theme.textDim, fontSize = 12.sp)
                            Text(
                                "Reset",
                                color = acc,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { lay.resetSize(id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Slider(
                            value = lay.sizeOf(id),
                            onValueChange = { lay.keySizes[id] = it.coerceIn(0.70f, 1.35f) },
                            onValueChangeFinished = { lay.save() },
                            valueRange = 0.70f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = theme.textPrimary, activeTrackColor = acc)
                        )
                    }
                }
            }
        }
        item(key = "t2") {
            Text("Add buttons", color = theme.textDim, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
        }
        items(avail, key = { "a$it" }) { id ->
            Row(
                Modifier.animateItem(
                    fadeInSpec = null,
                    placementSpec = bouncySpring(0.56f, 420f),
                    fadeOutSpec = null
                ).fillMaxWidth().clip(PillShape).background(theme.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(theme.key), Alignment.Center) { KIcon(id) }
                Spacer(Modifier.width(12.dp))
                Text(nameOf(id), color = theme.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(38.dp).btn(CircleShape, Brush.linearGradient(PAL[h.accent]), 0.85f, repeat = false) {
                        if (id !in lay.items) lay.items.add(id)
                        lay.save()
                    },
                    Alignment.Center
                ) { Ic("plus", 18.dp, Color.White) }
            }
        }
        item(key = "done") {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradBtn("Done", Modifier.weight(1f).height(54.dp), "check", true, repeat = false, onClick = onDone)
                GradBtn("Reset", Modifier.weight(1f).height(54.dp), "trash", false, repeat = false) {
                    doReset()
                }
            }
        }
    }
}

// ---------- other tabs ----------
@Composable
fun TouchTab(h: HidManager) {
    val ctx = LocalContext.current
    val theme = LocalAppTheme.current
    val shape = PillCardShape
    Column(Modifier.fillMaxSize().padding(bottom = 92.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(shape).background(theme.card)
                    .border(1.dp, theme.border, shape)
                    .pointerInput(Unit) {
                        // One handler for every gesture, so one and two fingers never conflict.
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val slop = 2.dp.toPx()
                            val scrollStep = 8.dp.toPx()
                            var lastTime = down.uptimeMillis
                            var travelled = 0f
                            var scrolled = false
                            var longPressed = false
                            var accX = 0f
                            var accY = 0f
                            var accScroll = 0f
                            while (true) {
                                val canLongPress = !scrolled && !longPressed && travelled <= slop
                                val event = if (canLongPress) {
                                    val left = viewConfiguration.longPressTimeoutMillis - (lastTime - down.uptimeMillis)
                                    withTimeoutOrNull(left.coerceAtLeast(1L)) { awaitPointerEvent() }
                                } else awaitPointerEvent()
                                if (event == null) {
                                    longPressed = true
                                    if (h.shouldBuzz) hapticTick(ctx, 60L)
                                    h.rightClick()
                                    continue
                                }
                                lastTime = event.changes.first().uptimeMillis
                                val fingers = event.changes.filter { it.pressed }
                                if (fingers.isEmpty()) break
                                if (fingers.size >= 2) {
                                    scrolled = true
                                    accScroll += fingers.map { it.positionChange().y }.average().toFloat()
                                    val steps = (accScroll / scrollStep).toInt()
                                    if (steps != 0) {
                                        h.move(0, 0, -steps)
                                        accScroll -= steps * scrollStep
                                    }
                                } else if (!scrolled) {
                                    // After a scroll, a leftover finger must not move the pointer.
                                    val d = fingers.first().positionChange()
                                    travelled += d.getDistance()
                                    if (travelled > slop) {
                                        accX += d.x * h.speed
                                        accY += d.y * h.speed
                                        val dx = accX.toInt()
                                        val dy = accY.toInt()
                                        if (dx != 0 || dy != 0) {
                                            h.move(dx, dy)
                                            accX -= dx
                                            accY -= dy
                                        }
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            }
                            if (!scrolled && !longPressed && travelled <= slop) {
                                if (h.shouldBuzz) hapticTick(ctx)
                                h.click()
                            }
                        }
                    },
                Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Ic("pad", 44.dp, theme.textDim)
                    Text("Drag to move", color = theme.textDim)
                    Text("Two fingers = scroll", color = theme.textDim, fontSize = 12.sp)
                    Text("Tap = click · Long-press = right click", color = theme.textDim, fontSize = 12.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradBtn("Left", Modifier.weight(1f).height(58.dp), null, false, repeat = false) { h.click(1) }
            GradBtn("Middle", Modifier.weight(1f).height(58.dp), null, false, repeat = false) { h.click(4) }
            GradBtn("Right", Modifier.weight(1f).height(58.dp), null, false, repeat = false) { h.rightClick() }
        }
    }
}

@Composable
fun ChipToggle(label: String, on: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val theme = LocalAppTheme.current
    val h = HidManager.get(LocalContext.current)
    val bg: Brush = if (on) Brush.linearGradient(PAL[h.accent]) else SolidColor(theme.key)
    val ctx = LocalContext.current
    Box(
        modifier.height(42.dp).clip(PillShape).background(bg).clickable { if (h.shouldBuzz) hapticTick(ctx); onToggle() },
        Alignment.Center
    ) {
        Text(
            label,
            color = if (on) Color.White else theme.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun KeyboardTab(h: HidManager) {
    val theme = LocalAppTheme.current
    val ctx = LocalContext.current
    var t by rememberSaveable { mutableStateOf("") }
    var ctrl by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    var shift by remember { mutableStateOf(false) }
    var win by remember { mutableStateOf(false) }

    fun mods(): Int =
        (if (ctrl) 0x01 else 0) or (if (shift) 0x02 else 0) or (if (alt) 0x04 else 0) or (if (win) 0x08 else 0)

    // Modifier chips apply to the next key only, then switch off again.
    fun press(usage: Int) {
        h.key(usage, mods())
        ctrl = false; alt = false; shift = false; win = false
    }

    Column(Modifier.padding(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = t, onValueChange = { t = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Type text to send") }, shape = PillShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = theme.textPrimary, unfocusedTextColor = theme.textPrimary,
                focusedLabelColor = theme.textPrimary, unfocusedLabelColor = theme.textDim,
                focusedContainerColor = theme.card, unfocusedContainerColor = theme.card,
                focusedBorderColor = PAL[h.accent][1], unfocusedBorderColor = theme.border)
        )
        GradBtn(
            if (h.typing) "Stop typing" else "Send",
            Modifier.fillMaxWidth().height(56.dp),
            if (h.typing) "close" else "send",
            repeat = false
        ) {
            if (h.typing) {
                h.cancelTyping()
            } else {
                val skipped = h.type(t)
                if (skipped < 0) {
                    Toast.makeText(ctx, "Not connected. Your text was kept.", Toast.LENGTH_SHORT).show()
                } else {
                    if (skipped > 0) {
                        Toast.makeText(ctx, "$skipped unsupported character(s) skipped (US keyboard only)", Toast.LENGTH_LONG).show()
                    }
                    t = ""
                }
            }
        }

        SectionCard("Modifiers (next key only)") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipToggle("Ctrl", ctrl, Modifier.weight(1f)) { ctrl = !ctrl }
                ChipToggle("Alt", alt, Modifier.weight(1f)) { alt = !alt }
                ChipToggle("Shift", shift, Modifier.weight(1f)) { shift = !shift }
                ChipToggle("Win/Cmd", win, Modifier.weight(1.3f)) { win = !win }
            }
        }

        SectionCard("Keys") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradBtn("Esc", Modifier.weight(1f).height(44.dp), null, false, true) { press(0x29) }
                GradBtn("Tab", Modifier.weight(1f).height(44.dp), null, false, true) { press(0x2B) }
                GradBtn("Space", Modifier.weight(1.2f).height(44.dp), null, false, true) { press(0x2C) }
                GradBtn("Enter", Modifier.weight(1.2f).height(44.dp), null, false, true) { press(0x28) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RBtn("left", 48.dp) { press(0x50) }
                RBtn("up", 48.dp) { press(0x52) }
                RBtn("down", 48.dp) { press(0x51) }
                RBtn("right", 48.dp) { press(0x4F) }
                RBtn("bksp", 48.dp) { press(0x2A) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (n in 1..12) {
                    GradBtn("F$n", Modifier.width(56.dp).height(40.dp), null, false, true) { press(0x3A + n - 1) }
                }
            }
        }

        SectionCard("Shortcuts (Windows / Linux)") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradBtn("Copy", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x06, 0x01) }
                GradBtn("Paste", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x19, 0x01) }
                GradBtn("Cut", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x1B, 0x01) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradBtn("Undo", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x1D, 0x01) }
                GradBtn("Select all", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x04, 0x01) }
                GradBtn("Save", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x16, 0x01) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradBtn("Alt+Tab", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0x2B, 0x04) }
                GradBtn("Close (Alt+F4)", Modifier.weight(1.4f).height(44.dp), null, false, true, false) { h.key(0x3D, 0x04) }
                GradBtn("Win key", Modifier.weight(1f).height(44.dp), null, false, true, false) { h.key(0, 0x08) }
            }
        }
    }
}

@Composable
fun GamepadScreen(h: HidManager, onExit: () -> Unit) {
    val theme = LocalAppTheme.current
    val activity = LocalContext.current as? Activity
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            h.padReset()
            // Rotating recreates the activity; only unlock when really leaving the gamepad.
            if (activity?.isChangingConfigurations == false) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(theme.bg).displayCutoutPadding()) {
        // Designed for 760 x 360 dp and scaled to fit the actual screen.
        val f = minOf(maxWidth.value / 760f, maxHeight.value / 360f).coerceIn(0.45f, 1.6f)
        Scaled(f) {
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                val shoulder = Modifier.width(70.dp).height(46.dp)
                val small = Modifier.width(66.dp).height(36.dp)
                Row(Modifier.align(Alignment.TopStart), Arrangement.spacedBy(10.dp)) {
                    PadButton(h, shoulder, "LT", 0x0040)
                    PadButton(h, shoulder, "LB", 0x0010)
                }
                Row(Modifier.align(Alignment.TopEnd), Arrangement.spacedBy(10.dp)) {
                    PadButton(h, shoulder, "RB", 0x0020)
                    PadButton(h, shoulder, "RT", 0x0080)
                }
                Column(Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(36.dp).btn(CircleShape, SolidColor(theme.card), 0.9f, repeat = false, haptic = false, onClick = onExit),
                            Alignment.Center
                        ) { Ic("close", 18.dp, theme.textPrimary) }
                        PadButton(h, small, "SELECT", 0x0100)
                        PadButton(h, small, "HOME", 0x0400)
                        PadButton(h, small, "START", 0x0200)
                    }
                    Text(
                        h.status, color = if (h.connected) Color(0xFF30D158) else Color(0xFFFF453A),
                        fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp)
                    )
                }
                PadStick(h, false, Modifier.align(Alignment.CenterStart).padding(start = 20.dp, bottom = 30.dp).size(140.dp))
                PadHat(h, Modifier.align(Alignment.BottomStart).padding(start = 170.dp).size(124.dp))
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp, bottom = 30.dp).size(176.dp)) {
                    val face = Modifier.size(62.dp)
                    PadButton(h, face.align(Alignment.TopCenter), "Y", 0x0008, Color(0xFFFFD60A))
                    PadButton(h, face.align(Alignment.CenterStart), "X", 0x0004, Color(0xFF3B9DFF))
                    PadButton(h, face.align(Alignment.CenterEnd), "B", 0x0002, Color(0xFFFF453A))
                    PadButton(h, face.align(Alignment.BottomCenter), "A", 0x0001, Color(0xFF30D158))
                }
                PadStick(h, true, Modifier.align(Alignment.BottomEnd).padding(end = 170.dp).size(124.dp))
                Row(Modifier.align(Alignment.BottomCenter), Arrangement.spacedBy(10.dp)) {
                    PadButton(h, Modifier.size(44.dp), "L3", 0x0800)
                    PadButton(h, Modifier.size(44.dp), "R3", 0x1000)
                }
            }
        }
    }
}

@Composable
fun PadButton(h: HidManager, modifier: Modifier, label: String, bits: Int, tint: Color? = null) {
    val theme = LocalAppTheme.current
    val ctx = LocalContext.current
    var down by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (down) 0.9f else 1f, bouncySpring(0.5f, 700f), label = "pad")
    val lit = tint ?: PAL[h.accent][1]
    Box(
        modifier
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(PillShape)
            .background(if (down) lit else theme.key)
            .border(1.5.dp, lit.copy(alpha = 0.5f), PillShape)
            .semantics { contentDescription = label }
            .pointerInput(bits) {
                awaitEachGesture {
                    awaitFirstDown()
                    down = true
                    if (h.shouldBuzz) hapticTick(ctx)
                    h.padHold(true, bits)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        down = false
                        h.padHold(false, bits)
                    }
                }
            },
        Alignment.Center
    ) {
        Text(
            label, color = if (down) Color.Black else tint ?: theme.textPrimary,
            fontSize = if (label.length > 2) 12.sp else 20.sp, fontWeight = FontWeight.Bold
        )
    }
}

/** Analog stick with a 10% dead zone; it springs to centre when released. */
@Composable
fun PadStick(h: HidManager, right: Boolean, modifier: Modifier) {
    val theme = LocalAppTheme.current
    var knob by remember { mutableStateOf(Offset.Zero) }
    var diameter by remember { mutableStateOf(0) }
    Box(
        modifier
            .onSizeChanged { diameter = it.width }
            .clip(CircleShape)
            .background(theme.card)
            .border(1.5.dp, theme.border, CircleShape)
            .semantics { contentDescription = if (right) "Right stick" else "Left stick" }
            .pointerInput(right) {
                awaitEachGesture {
                    val first = awaitFirstDown()
                    fun update(p: Offset) {
                        var v = (p - Offset(size.width / 2f, size.height / 2f)) / (size.width * 0.32f)
                        val len = v.getDistance()
                        if (len > 1f) v /= len
                        knob = v
                        val reach = len.coerceAtMost(1f)
                        val out = if (reach < 0.1f) Offset.Zero else v * ((reach - 0.1f) / 0.9f / reach)
                        h.padStick(right, (out.x * 127).roundToInt(), (out.y * 127).roundToInt())
                    }
                    update(first.position)
                    try {
                        drag(first.id) { it.consume(); update(it.position) }
                    } finally {
                        knob = Offset.Zero
                        h.padStick(right, 0, 0)
                    }
                }
            },
        Alignment.Center
    ) {
        Box(
            Modifier
                .offset { IntOffset((knob.x * diameter * 0.26f).roundToInt(), (knob.y * diameter * 0.26f).roundToInt()) }
                .fillMaxSize(0.46f)
                .clip(CircleShape)
                .background(Brush.linearGradient(PAL[h.accent]))
        )
    }
}

/** 8-way D-pad: slide the thumb to change direction, corners give diagonals. */
@Composable
fun PadHat(h: HidManager, modifier: Modifier) {
    val theme = LocalAppTheme.current
    val ctx = LocalContext.current
    var dir by remember { mutableStateOf(HidManager.HAT_NONE) }
    Box(
        modifier
            .clip(CircleShape)
            .background(theme.card)
            .border(1.5.dp, theme.border, CircleShape)
            .semantics { contentDescription = "D-pad" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val first = awaitFirstDown()
                    fun update(p: Offset) {
                        val d = p - Offset(size.width / 2f, size.height / 2f)
                        val next = if (d.getDistance() < size.width * 0.12f) HidManager.HAT_NONE else {
                            val deg = Math.toDegrees(atan2(d.x.toDouble(), -d.y.toDouble()))
                            (((deg + 382.5) % 360) / 45).toInt()
                        }
                        if (next != dir) {
                            dir = next
                            if (next != HidManager.HAT_NONE && h.shouldBuzz) hapticTick(ctx)
                            h.padHat(next)
                        }
                    }
                    update(first.position)
                    try {
                        drag(first.id) { it.consume(); update(it.position) }
                    } finally {
                        dir = HidManager.HAT_NONE
                        h.padHat(dir)
                    }
                }
            }
    ) {
        fun tint(vararg on: Int) = if (dir in on) PAL[h.accent][1] else theme.textPrimary
        Box(Modifier.align(Alignment.TopCenter).padding(10.dp)) { Ic("up", 28.dp, tint(7, 0, 1)) }
        Box(Modifier.align(Alignment.CenterEnd).padding(10.dp)) { Ic("right", 28.dp, tint(1, 2, 3)) }
        Box(Modifier.align(Alignment.BottomCenter).padding(10.dp)) { Ic("down", 28.dp, tint(3, 4, 5)) }
        Box(Modifier.align(Alignment.CenterStart).padding(10.dp)) { Ic("left", 28.dp, tint(5, 6, 7)) }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DevicesTab(h: HidManager) {
    val theme = LocalAppTheme.current
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    val paired = remember(h.tick) { h.bonded() }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { h.start() }
    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { h.start() }
    val missing = remember(h.tick, h.status) { missingBtPermissions(ctx) }
    Column(Modifier.padding(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (missing.isNotEmpty()) {
            SectionCard("Permission needed") {
                Text("BT Remote needs the Nearby devices permission to find and connect to your TV.", color = theme.textDim, fontSize = 14.sp)
                GradBtn("Grant permission", Modifier.fillMaxWidth().height(48.dp), "check", repeat = false) {
                    permLauncher.launch(missing.toTypedArray())
                }
                GradBtn("Open app settings", Modifier.fillMaxWidth().height(48.dp), "sliders", false, repeat = false) {
                    try {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))
                        )
                    } catch (_: Exception) {
                    }
                }
            }
        } else if (h.status == "Bluetooth off") {
            SectionCard("Bluetooth is off") {
                GradBtn("Turn on Bluetooth", Modifier.fillMaxWidth().height(48.dp), "bt", repeat = false) {
                    try {
                        enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    } catch (_: Exception) {
                        Toast.makeText(ctx, "Turn Bluetooth on from system settings", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradBtn(if (h.scanning) "Scanning…" else "Add device", Modifier.weight(1f).height(54.dp), "plus", repeat = false) { h.scan() }
            GradBtn("Discoverable", Modifier.weight(1f).height(54.dp), "search", false, repeat = false) {
                try {
                    ctx.startActivity(
                        Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120))
                } catch (_: Exception) {
                    Toast.makeText(ctx, "Cannot make this phone discoverable", Toast.LENGTH_SHORT).show()
                }
            }
        }
        SectionCard("Paired devices") {
            if (paired.isEmpty()) Text("None yet", color = theme.textDim)
            paired.forEach { d ->
                val isOn = h.isConnectedTo(d)
                DeviceRow(
                    d.name ?: d.address,
                    if (isOn) "Connected · tap to disconnect" else "Tap to connect"
                ) { if (isOn) h.disconnect(d) else h.connect(d) }
            }
        }
        SectionCard("Nearby devices") {
            if (h.found.isEmpty()) Text("Tap Add device to scan", color = theme.textDim)
            h.found.forEach { d -> DeviceRow(d.name ?: d.address, "Tap to pair") { h.pair(d) } }
        }
        GradBtn("System Bluetooth settings", Modifier.fillMaxWidth().height(54.dp), "bt", false, repeat = false) {
            ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
        GradBtn("Forget saved device", Modifier.fillMaxWidth().height(54.dp), "trash", false, repeat = false) { confirm = true }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Forget saved device?") },
        text = { Text("This disconnects and unpairs only the device BT Remote last connected to. Your other Bluetooth devices are not touched.") },
        confirmButton = { TextButton(onClick = { h.forgetSavedDevice(); confirm = false }) { Text("Forget") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
    )
}

@Composable
fun ToggleRow(title: String, v: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    val theme = LocalAppTheme.current
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(title, color = theme.textPrimary, fontSize = 16.sp,
            modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = v, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color.White)
        )
    }
}

@Composable
fun SettingsTab(h: HidManager, lay: RemoteLayout, onStartRearrange: () -> Unit, onOpenEditor: () -> Unit) {
    val theme = LocalAppTheme.current
    val ctx = LocalContext.current
    val acc = PAL[h.accent][0]
    val sliderColors = SliderDefaults.colors(thumbColor = theme.textPrimary, activeTrackColor = acc)
    var confirmResetAll by remember { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CollapsibleCard("Appearance & Theme", defaultExpanded = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                THEMES.forEachIndexed { idx, th ->
                    val isSelected = lay.themeIndex == idx
                    val bg = if (isSelected) Brush.linearGradient(PAL[h.accent]) else SolidColor(theme.key)
                    val txtColor = if (isSelected) onAccent(h.accent) else theme.textPrimary
                    Box(
                        Modifier
                            .weight(1f)
                            .height(42.dp)
                            .btn(PillShape, bg, 0.9f) {
                                lay.themeIndex = idx
                                lay.save()
                                refreshAllWidgets(ctx)
                            },
                        Alignment.Center
                    ) {
                        Text(
                            th.name.substringBefore(" "),
                            color = txtColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Accent gradient", color = theme.textDim, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PAL.forEachIndexed { i, p ->
                    val selScale by animateFloatAsState(
                        if (h.accent == i) 1.08f else 1f,
                        bouncySpring(0.52f, 480f),
                        label = "pal_$i"
                    )
                    Box(
                        Modifier
                            .graphicsLayer { scaleX = selScale; scaleY = selScale }
                            .size(40.dp).clip(CircleShape).background(Brush.linearGradient(p))
                            .border(if (h.accent == i) 3.dp else 0.dp, theme.textPrimary, CircleShape)
                            .clickable { h.accent = i; h.save(); refreshAllWidgets(ctx) }
                    )
                }
            }
        }
        CollapsibleCard("Remote", defaultExpanded = true) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Remote scale: ${(lay.scale * 100).toInt()}%", color = theme.textPrimary, fontSize = 16.sp)
                Text(
                    "Reset",
                    color = acc,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable { lay.scale = 1f; lay.save() }
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                )
            }
            Slider(
                value = lay.scale, onValueChange = { lay.scale = it }, onValueChangeFinished = { lay.save() },
                valueRange = 0.75f..1.35f, colors = sliderColors
            )
            Spacer(Modifier.height(4.dp))
            GradBtn("Rearrange buttons", Modifier.fillMaxWidth().height(48.dp), "edit", true, repeat = false, onClick = onStartRearrange)
            Spacer(Modifier.height(4.dp))
            GradBtn("Edit layout & buttons", Modifier.fillMaxWidth().height(48.dp), "edit", false, repeat = false, onClick = onOpenEditor)
        }
        CollapsibleCard("Touchpad", defaultExpanded = false) {
            Text("Pointer speed", color = theme.textPrimary, fontSize = 17.sp)
            Slider(
                value = h.speed, onValueChange = { h.speed = it }, onValueChangeFinished = { h.save() },
                valueRange = 0.5f..4f, colors = sliderColors
            )
            ToggleRow("Natural scrolling", h.natural, acc) { h.natural = it; h.save() }
        }
        CollapsibleCard("Bottom Navigation Pill", defaultExpanded = false) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Navigation tabs", color = theme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Reset pill",
                    color = acc,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable { lay.resetBottomTabs() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            lay.bottomTabs.forEachIndexed { i, key ->
                val tabInfo = ALL_NAV_TABS[key] ?: return@forEachIndexed
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(theme.key)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(tabInfo.second, 20.dp, theme.textPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text(tabInfo.first, color = theme.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    MiniBtn("up") { lay.moveBottomTab(i, -1) }
                    MiniBtn("down") { lay.moveBottomTab(i, 1) }
                    if (lay.bottomTabs.size > 1 && key != "sliders") {
                        MiniBtn("close") { lay.removeBottomTab(key) }
                    }
                }
            }
            val inactiveTabs = ALL_NAV_TABS.keys.filter { it !in lay.bottomTabs }
            if (inactiveTabs.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Add to bottom pill:", color = theme.textDim, fontSize = 13.sp)
                inactiveTabs.forEach { key ->
                    val tabInfo = ALL_NAV_TABS[key] ?: return@forEach
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(PillShape)
                            .background(theme.card)
                            .border(1.dp, theme.border, PillShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Ic(tabInfo.second, 20.dp, theme.textPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text(tabInfo.first, color = theme.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.size(34.dp).btn(CircleShape, Brush.linearGradient(PAL[h.accent]), 0.85f) {
                                lay.addBottomTab(key)
                            },
                            Alignment.Center
                        ) { Ic("plus", 16.dp, Color.White) }
                    }
                }
            }
        }
        CollapsibleCard("Home screen widgets", defaultExpanded = false) {
            var widgetRev by remember { mutableIntStateOf(0) }
            val widgetEditor = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { widgetRev++ }
            val placed = remember(widgetRev, h.tick) { placedWidgets(ctx) }
            Text(
                "Widgets use your app theme and accent colour. You can also long-press a widget on the home screen and choose its settings / reconfigure option.",
                color = theme.textDim, fontSize = 13.sp
            )
            if (placed.isEmpty()) {
                Text("No BT Remote widgets on your home screen yet.", color = theme.textPrimary, fontSize = 14.sp)
            }
            placed.forEach { w ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${widgetSizeLabel(w.layoutType)} widget", color = theme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            widgetKeys(ctx, w.id, w.layoutType).joinToString(" · ") { getWidgetButtonLabel(it) },
                            color = theme.textDim, fontSize = 11.sp, maxLines = 2
                        )
                    }
                    GradBtn("Edit", Modifier.width(84.dp).height(40.dp), "sliders", false, compact = true, repeat = false) {
                        widgetEditor.launch(
                            Intent(ctx, WidgetConfigActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.id)
                                .putExtra("layout_type", w.layoutType)
                        )
                    }
                }
            }
            Text("Add a widget", color = theme.textDim, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 4, 22, 32, 33).forEach { t ->
                    Box(
                        Modifier
                            .clip(PillShape)
                            .background(theme.key)
                            .clickable {
                                if (!pinWidget(ctx, t)) {
                                    Toast.makeText(ctx, "Your launcher can't add widgets from here. Long-press the home screen → Widgets → BT Remote.", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        Alignment.Center
                    ) { Text(widgetSizeLabel(t), color = theme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            GradBtn("Refresh all widgets", Modifier.fillMaxWidth().height(48.dp), "check", false, repeat = false) {
                refreshAllWidgets(ctx)
                widgetRev++
                Toast.makeText(ctx, "Widgets refreshed", Toast.LENGTH_SHORT).show()
            }
        }
        CollapsibleCard("General", defaultExpanded = true) {
            ToggleRow("Haptic feedback", h.haptic, acc) { h.haptic = it; h.save(); if (it) hapticTick(ctx, 60L) }
            if (h.haptic) ToggleRow("Vibrate only when connected", h.hapticConnectedOnly, acc) {
                h.hapticConnectedOnly = it; h.save()
            }
            ToggleRow("Auto-reconnect on launch", h.auto, acc) { h.auto = it; h.save() }
            ToggleRow("Keep screen on while app is open", h.keepAwake, acc) { h.keepAwake = it; h.save() }
            ToggleRow("Phone volume keys control TV volume", h.volumeKeys, acc) { h.volumeKeys = it; h.save() }
            ToggleRow("Confirm before Power", h.confirmPower, acc) { h.confirmPower = it; h.save() }
        }
        GradBtn("Reset all settings", Modifier.fillMaxWidth().height(54.dp), "trash", false, repeat = false) {
            confirmResetAll = true
        }
        if (confirmResetAll) AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Reset all settings?") },
            text = { Text("Restores the default layout, theme, speed and options. Your paired devices are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    h.speed = 1.5f; h.natural = false; h.haptic = true; h.hapticConnectedOnly = false; h.auto = true
                    h.accent = 0; h.keepAwake = false; h.volumeKeys = false; h.confirmPower = false
                    h.save()
                    lay.reset()
                    lay.themeIndex = 0
                    lay.save()
                    refreshAllWidgets(ctx)
                    confirmResetAll = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmResetAll = false }) { Text("Cancel") } }
        )
        SectionCard("About") {
            val versionName = remember {
                try {
                    val pInfo = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
                    pInfo.versionName ?: "1.0"
                } catch (_: Exception) {
                    "1.0"
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("BT Remote", color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("by Shakeel Ahmed Birmani", color = acc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text("Version $versionName", color = theme.textDim, fontSize = 12.sp)
            }
        }
    }
}