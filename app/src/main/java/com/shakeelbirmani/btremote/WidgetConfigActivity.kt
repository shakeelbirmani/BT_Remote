package com.shakeelbirmani.btremote

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    val availableButtons = listOf(
        "power" to "Power",
        "home" to "Home",
        "back" to "Back",
        "menu" to "Menu",
        "pp" to "Play / Pause",
        "volup" to "Volume +",
        "voldown" to "Volume −",
        "mute" to "Mute",
        "chup" to "Channel +",
        "chdown" to "Channel −",
        "prev" to "Previous",
        "next" to "Next",
        "rw" to "Rewind",
        "ff" to "Fast Forward",
        "stop" to "Stop",
        "up" to "D-Pad Up",
        "down" to "D-Pad Down",
        "left" to "D-Pad Left",
        "right" to "D-Pad Right",
        "ok" to "OK",
        "search" to "Search",
        "enter" to "Enter",
        "delete" to "Delete"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val providerInfo = appWidgetManager.getAppWidgetInfo(appWidgetId)
        val providerClass = providerInfo?.provider?.className ?: ""

        val layoutType = intent.getIntExtra("layout_type", when {
            providerClass.contains("1x1") -> 1
            providerClass.contains("2x1") -> 2
            providerClass.contains("3x1") -> 3
            providerClass.contains("4x1") -> 4
            providerClass.contains("2x2") -> 22
            providerClass.contains("3x2") -> 32
            providerClass.contains("3x3") -> 33
            else -> 4
        })

        setContent {
            WidgetConfigScreen(
                layoutType = layoutType,
                onSave = { selections ->
                    saveWidgetConfig(layoutType, selections)
                }
            )
        }
    }

    private fun saveWidgetConfig(layoutType: Int, selections: List<String>) {
        val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        selections.forEachIndexed { idx, keyId ->
            editor.putString("widget_${appWidgetId}_key_${idx + 1}", keyId)
        }
        editor.apply()

        val appWidgetManager = AppWidgetManager.getInstance(this)
        updateWidget(this, appWidgetManager, appWidgetId, layoutType)

        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_OK, resultValue)
        finish()
    }

    @Composable
    fun WidgetConfigScreen(layoutType: Int, onSave: (List<String>) -> Unit) {
        val maxButtons = widgetButtonCount(layoutType)
        val cols = widgetColumns(layoutType)

        // Same theme + accent as the app, so the screen previews the widget faithfully.
        val themeIdx = getSharedPreferences("bt", Context.MODE_PRIVATE)
            .getInt("theme_idx", 0).coerceIn(0, THEMES.lastIndex)
        val accentIdx = getSharedPreferences("bt_hid_prefs", Context.MODE_PRIVATE)
            .getInt("accent", 0).coerceIn(0, PAL.lastIndex)
        val theme = THEMES[themeIdx]
        val accent = PAL[accentIdx]
        val accentBrush = Brush.linearGradient(accent)

        var activeSlot by remember { mutableIntStateOf(0) }
        val selections = remember {
            mutableStateListOf<String>().apply { addAll(widgetKeys(this@WidgetConfigActivity, appWidgetId, layoutType)) }
        }

        MaterialTheme {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(theme.bg)
                    .safeDrawingPadding()
                    .padding(20.dp)
            ) {
                Text(
                    "Widget buttons",
                    color = theme.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (maxButtons == 1) "${widgetSizeLabel(layoutType)} widget · pick its button"
                    else "${widgetSizeLabel(layoutType)} widget · tap a slot, then pick a button",
                    color = theme.textDim,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )

                // ---- live preview (same look as the real widget) ----
                val previewShape = RoundedCornerShape(28.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(previewShape)
                        .background(Brush.verticalGradient(listOf(theme.remoteTop, theme.remoteBottom)))
                        .border(1.dp, theme.border, previewShape)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (0 until maxButtons).chunked(cols).forEach { rowSlots ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowSlots.forEach { slot ->
                                val id = selections[slot]
                                val accented = id in WIDGET_ACCENT_KEYS
                                val selected = activeSlot == slot
                                val ring by animateColorAsState(
                                    if (selected) theme.textPrimary else Color.Transparent,
                                    tween(160), label = "ring$slot"
                                )
                                val fg = if (accented) Color.White else theme.textPrimary
                                val sub = if (accented) Color.White else theme.textDim
                                val icon = remember(id, fg) {
                                    WidgetIconDraw.createIconBitmap(id, fg.toArgb(), 96).asImageBitmap()
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(CircleShape)
                                        .background(if (accented) accentBrush else SolidColor(theme.key))
                                        .border(2.dp, ring, CircleShape)
                                        .clickable { activeSlot = slot }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Image(icon, null, Modifier.size(20.dp))
                                    Text(
                                        getWidgetButtonLabel(id),
                                        color = sub,
                                        fontSize = if (maxButtons > 6) 9.sp else 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    "Button for slot ${activeSlot + 1}",
                    color = theme.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
                )

                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableButtons) { (id, name) ->
                        val isSelected = selections[activeSlot] == id
                        val accented = id in WIDGET_ACCENT_KEYS
                        val fg = if (accented) Color.White else theme.textPrimary
                        val icon = remember(id, fg) {
                            WidgetIconDraw.createIconBitmap(id, fg.toArgb(), 96).asImageBitmap()
                        }
                        val rowBorder by animateColorAsState(
                            if (isSelected) accent[1] else theme.border, tween(160), label = "b$id"
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(theme.card)
                                .border(if (isSelected) 2.dp else 1.dp, rowBorder, RoundedCornerShape(50))
                                .clickable {
                                    selections[activeSlot] = id
                                    if (activeSlot < maxButtons - 1) activeSlot++
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (accented) accentBrush else SolidColor(theme.key)),
                                Alignment.Center
                            ) {
                                Image(icon, null, Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(name, color = theme.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            if (isSelected) {
                                Text("Selected", color = accent[1], fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(theme.key)
                            .clickable {
                                for (i in 0 until maxButtons) {
                                    selections[i] = WIDGET_DEFAULT_KEYS.getOrElse(i) { "power" }
                                }
                                activeSlot = 0
                            },
                        Alignment.Center
                    ) {
                        Text("Reset", color = theme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        Modifier
                            .weight(2f)
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(accentBrush)
                            .clickable { onSave(selections.toList()) },
                        Alignment.Center
                    ) {
                        Text("Save", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}