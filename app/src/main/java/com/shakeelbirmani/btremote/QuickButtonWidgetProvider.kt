package com.shakeelbirmani.btremote

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import android.widget.RemoteViews

/** layoutType codes: 1=1x1, 2=2x1, 3=3x1, 4=4x1, 22=2x2, 32=3x2, 33=3x3 */
open class BaseQuickWidgetProvider(private val layoutType: Int) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, layoutType)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        // Remove the saved button choices of widgets that no longer exist.
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        for (id in appWidgetIds) {
            for (slot in 1..9) editor.remove("widget_${id}_key_$slot")
        }
        editor.apply()
    }
}

class QuickButtonWidgetProvider1x1 : BaseQuickWidgetProvider(1)
class QuickButtonWidgetProvider2x1 : BaseQuickWidgetProvider(2)
class QuickButtonWidgetProvider3x1 : BaseQuickWidgetProvider(3)
class QuickButtonWidgetProvider4x1 : BaseQuickWidgetProvider(4)
class QuickButtonWidgetProvider2x2 : BaseQuickWidgetProvider(22)
class QuickButtonWidgetProvider3x2 : BaseQuickWidgetProvider(32)
class QuickButtonWidgetProvider3x3 : BaseQuickWidgetProvider(33)

/** Default button for each slot. Shared by the widget and the configuration screen. */
val WIDGET_DEFAULT_KEYS = listOf("power", "home", "volup", "voldown", "pp", "back", "up", "down", "ok")

fun widgetButtonCount(layoutType: Int): Int = when (layoutType) {
    1 -> 1
    2 -> 2
    3 -> 3
    4 -> 4
    22 -> 4
    32 -> 6
    33 -> 9
    else -> 6
}

fun getWidgetButtonLabel(id: String): String = when (id) {
    "power" -> "POWER"
    "home" -> "HOME"
    "back" -> "BACK"
    "menu" -> "MENU"
    "pp" -> "PLAY"
    "prev" -> "PREV"
    "next" -> "NEXT"
    "rw" -> "REW"
    "ff" -> "FF"
    "stop" -> "STOP"
    "mute" -> "MUTE"
    "volup" -> "VOL +"
    "voldown" -> "VOL −"
    "chup" -> "CH +"
    "chdown" -> "CH −"
    "up" -> "UP"
    "down" -> "DOWN"
    "left" -> "LEFT"
    "right" -> "RIGHT"
    "ok" -> "OK"
    "search" -> "SEARCH"
    "enter" -> "ENTER"
    "delete" -> "DEL"
    else -> id.uppercase()
}

/** Every widget size with the provider class that implements it. */
val WIDGET_PROVIDERS: List<Pair<Class<out AppWidgetProvider>, Int>> = listOf(
    QuickButtonWidgetProvider1x1::class.java to 1,
    QuickButtonWidgetProvider2x1::class.java to 2,
    QuickButtonWidgetProvider3x1::class.java to 3,
    QuickButtonWidgetProvider4x1::class.java to 4,
    QuickButtonWidgetProvider2x2::class.java to 22,
    QuickButtonWidgetProvider3x2::class.java to 32,
    QuickButtonWidgetProvider3x3::class.java to 33
)

/** Keys drawn with the app's accent gradient (same ones that are accented inside the app). */
val WIDGET_ACCENT_KEYS = setOf("home", "pp", "ok")

fun widgetSizeLabel(layoutType: Int): String = when (layoutType) {
    1 -> "1×1"
    2 -> "2×1"
    3 -> "3×1"
    4 -> "4×1"
    22 -> "2×2"
    32 -> "3×2"
    33 -> "3×3"
    else -> "?"
}

/** Number of columns the widget lays its buttons out in (used by the config preview). */
fun widgetColumns(layoutType: Int): Int = when (layoutType) {
    1 -> 1
    2, 22 -> 2
    3, 32, 33 -> 3
    4 -> 4
    else -> 3
}

class PlacedWidget(val id: Int, val layoutType: Int)

/** All widgets of this app that are currently on a home screen. */
fun placedWidgets(context: Context): List<PlacedWidget> {
    val mgr = AppWidgetManager.getInstance(context)
    val out = ArrayList<PlacedWidget>()
    for ((cls, type) in WIDGET_PROVIDERS) {
        for (id in mgr.getAppWidgetIds(ComponentName(context, cls))) out.add(PlacedWidget(id, type))
    }
    return out
}

/** The button chosen for each slot of a widget (defaults for slots never configured). */
fun widgetKeys(context: Context, appWidgetId: Int, layoutType: Int): List<String> {
    val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
    return (1..widgetButtonCount(layoutType)).map { i ->
        val def = WIDGET_DEFAULT_KEYS.getOrElse(i - 1) { "power" }
        prefs.getString("widget_${appWidgetId}_key_$i", def) ?: def
    }
}

/** Asks the launcher to add a new widget of the given size. Returns false if unsupported. */
fun pinWidget(context: Context, layoutType: Int): Boolean {
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) return false
    val cls = WIDGET_PROVIDERS.firstOrNull { it.second == layoutType }?.first ?: return false
    return try {
        mgr.requestPinAppWidget(ComponentName(context, cls), null, null)
    } catch (_: Exception) {
        false
    }
}

/** Redraws every placed widget (call after the app theme or accent colour changes). */
fun refreshAllWidgets(context: Context) {
    val mgr = AppWidgetManager.getInstance(context)
    for (w in placedWidgets(context)) updateWidget(context, mgr, w.id, w.layoutType)
}

// One drawable per app theme (index = theme_idx) and per accent colour (index = accent).
// If you add a theme/accent in MainActivity, add matching widget_*_t<N> / widget_accent_p<N> drawables.
private val WIDGET_BG = intArrayOf(R.drawable.widget_bg_t0, R.drawable.widget_bg_t1, R.drawable.widget_bg_t2)
private val WIDGET_KEY = intArrayOf(R.drawable.widget_key_t0, R.drawable.widget_key_t1, R.drawable.widget_key_t2)
private val WIDGET_ACCENT = intArrayOf(
    R.drawable.widget_accent_p0, R.drawable.widget_accent_p1, R.drawable.widget_accent_p2,
    R.drawable.widget_accent_p3, R.drawable.widget_accent_p4, R.drawable.widget_accent_p5
)

private val BTN_IDS = intArrayOf(R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4, R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9)
private val IMG_IDS = intArrayOf(R.id.img_1, R.id.img_2, R.id.img_3, R.id.img_4, R.id.img_5, R.id.img_6, R.id.img_7, R.id.img_8, R.id.img_9)
private val TXT_IDS = intArrayOf(R.id.txt_1, R.id.txt_2, R.id.txt_3, R.id.txt_4, R.id.txt_5, R.id.txt_6, R.id.txt_7, R.id.txt_8, R.id.txt_9)

fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, layoutType: Int) {
    val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

    // Follow the app: same theme and accent colour the user picked in Settings.
    val themeIdx = context.getSharedPreferences("bt", Context.MODE_PRIVATE)
        .getInt("theme_idx", 0).coerceIn(0, minOf(THEMES.lastIndex, WIDGET_BG.lastIndex))
    val accentIdx = context.getSharedPreferences("bt_hid_prefs", Context.MODE_PRIVATE)
        .getInt("accent", 0).coerceIn(0, minOf(PAL.lastIndex, WIDGET_ACCENT.lastIndex))
    val theme = THEMES[themeIdx]

    val layoutId = when (layoutType) {
        1 -> R.layout.widget_1x1
        2 -> R.layout.widget_2x1
        3 -> R.layout.widget_3x1
        4 -> R.layout.widget_4x1
        22 -> R.layout.widget_2x2
        33 -> R.layout.widget_3x3
        else -> R.layout.widget_3x2
    }
    val views = RemoteViews(context.packageName, layoutId)
    val maxButtons = widgetButtonCount(layoutType)

    views.setInt(R.id.widget_root, "setBackgroundResource", WIDGET_BG[themeIdx])
    val keyIconColor = theme.textPrimary.toArgb()
    val keyLabelColor = theme.textDim.toArgb()

    for (i in 1..maxButtons) {
        val defaultKey = WIDGET_DEFAULT_KEYS.getOrElse(i - 1) { "power" }
        val keyId = prefs.getString("widget_${appWidgetId}_key_$i", defaultKey) ?: defaultKey
        val label = getWidgetButtonLabel(keyId)
        val accented = keyId in WIDGET_ACCENT_KEYS
        val iconColor = if (accented) Color.WHITE else keyIconColor
        val labelColor = if (accented) Color.WHITE else keyLabelColor

        val txtResId = TXT_IDS[i - 1]
        val imgResId = IMG_IDS[i - 1]
        val btnResId = BTN_IDS[i - 1]

        if (txtResId != 0) {
            views.setTextViewText(txtResId, label)
            views.setTextColor(txtResId, labelColor)
        }

        if (imgResId != 0) {
            val bitmap = WidgetIconDraw.createIconBitmap(keyId, iconColor, 96)
            views.setImageViewBitmap(imgResId, bitmap)
        }

        if (btnResId != 0) {
            views.setContentDescription(btnResId, label)
            views.setInt(
                btnResId, "setBackgroundResource",
                if (accented) WIDGET_ACCENT[accentIdx] else WIDGET_KEY[themeIdx]
            )
            val intent = Intent(context, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_WIDGET_KEY
                putExtra(WidgetActionReceiver.EXTRA_KEY_ID, keyId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, appWidgetId * 100 + i, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(btnResId, pendingIntent)
        }
    }

    appWidgetManager.updateAppWidget(appWidgetId, views)
}