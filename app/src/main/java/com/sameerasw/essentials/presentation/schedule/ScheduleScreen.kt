package com.sameerasw.essentials.presentation.schedule

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.activity.ConfirmationActivity
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.dialog.Dialog
import com.google.android.gms.wearable.Wearable
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.components.EssentialsChip
import com.sameerasw.essentials.presentation.components.EssentialsScreen
import com.sameerasw.essentials.presentation.components.EssentialsTitle
import com.sameerasw.essentials.services.CalendarDataListenerService.CalendarEvent
import com.sameerasw.essentials.services.EventIcons
import com.sameerasw.essentials.services.HiddenEvents
import com.sameerasw.essentials.tile.MainTileService
import com.sameerasw.essentials.utils.ThemeUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

@Composable
fun ScheduleScreen() {
    val context = LocalContext.current
    var allEvents by remember {
        mutableStateOf(MainTileService.getAllEvents(context))
    }
    var hiddenEvents by remember { mutableStateOf(HiddenEvents.load(context)) }
    var selectedEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var showOptions by remember { mutableStateOf(false) }
    val themeColor = remember {
        ThemeUtil.getThemeColor(context)
    }

    androidx.compose.runtime.DisposableEffect(context) {
        val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "synced_calendar_events") {
                allEvents = MainTileService.getAllEvents(context)
            } else if (key == HiddenEvents.PREF_KEY) {
                hiddenEvents = HiddenEvents.load(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val groupedEvents = remember(allEvents) {
        val dateFormatter = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        allEvents.groupBy { dateFormatter.format(Date(it.begin)) }
    }

    val lightAccentColor = themeColor?.let {
        Color(ThemeUtil.getLightAccentColor(it))
    } ?: Color(0xFFB39DDB.toInt())

    val tonedThemeColor = themeColor?.let {
        Color(ThemeUtil.getTonedColor(it))
    } ?: Color.DarkGray

    EssentialsScreen {
        if (groupedEvents.isEmpty()) {
            item {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    textAlign = TextAlign.Center,
                    color = lightAccentColor,
                    text = stringResource(R.string.no_events)
                )
            }
        } else {
            item {
                EssentialsTitle(
                    text = stringResource(R.string.upcoming_agenda),
                    color = lightAccentColor
                )
            }

            groupedEvents.forEach { (date, eventsInDate) ->
                item {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.caption1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 4.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colors.onSurfaceVariant
                    )
                }

                items(eventsInDate) { event ->
                    val isHidden = HiddenEvents.keyOf(event) in hiddenEvents
                    EssentialsChip(
                        label = event.title ?: "No Title",
                        onClick = {
                            selectedEvent = event
                            showOptions = true
                        },
                        modifier = if (isHidden) Modifier.dashedOutline(tonedThemeColor) else Modifier,
                        trailing = {
                            EventIcon(
                                name = event.icon,
                                tint = (event.color?.let { Color(it) } ?: lightAccentColor).copy(alpha = if (isHidden) 0.5f else 1f)
                            )
                        },
                        secondaryLabel = if (event.allDay) "All day" else ThemeUtil.getTimeCountdown(
                            event.begin
                        ),
                        colors = if (isHidden) {
                            ChipDefaults.secondaryChipColors(
                                backgroundColor = Color.Transparent,
                                contentColor = Color.White.copy(alpha = 0.6f),
                                secondaryContentColor = Color.White.copy(alpha = 0.5f)
                            )
                        } else if (event.allDay) {
                            ChipDefaults.secondaryChipColors(
                                backgroundColor = Color.Transparent,
                                contentColor = Color.White,
                                secondaryContentColor = Color.White.copy(alpha = 0.7f)
                            )
                        } else {
                            ChipDefaults.secondaryChipColors(
                                backgroundColor = tonedThemeColor,
                                contentColor = Color.White,
                                secondaryContentColor = Color.White.copy(alpha = 0.7f)
                            )
                        },

                        border = ChipDefaults.chipBorder(
                            borderStroke = if (event.allDay && !isHidden) BorderStroke(
                                1.dp,
                                tonedThemeColor
                            ) else null
                        )
                    )
                }
            }
        }
    }

    Dialog(
        showDialog = showOptions,
        onDismissRequest = { showOptions = false }
    ) {
        selectedEvent?.let { event ->
            val isHidden = HiddenEvents.keyOf(event) in hiddenEvents
            val optionColors = ChipDefaults.secondaryChipColors(
                backgroundColor = tonedThemeColor,
                contentColor = Color.White
            )
            EssentialsScreen {
                item {
                    Text(
                        text = event.title.orEmpty(),
                        style = MaterialTheme.typography.title3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        textAlign = TextAlign.Center,
                        color = lightAccentColor
                    )
                }
                item {
                    EssentialsChip(
                        label = stringResource(R.string.event_view_on_phone),
                        icon = painterResource(R.drawable.rounded_mobile_24),
                        onClick = {
                            showOptions = false
                            viewOnPhone(context, event)
                        },
                        colors = optionColors,
                        border = ChipDefaults.chipBorder()
                    )
                }
                item {
                    EssentialsChip(
                        label = stringResource(if (isHidden) R.string.event_unhide else R.string.event_hide),
                        icon = painterResource(if (isHidden) R.drawable.rounded_visibility_24 else R.drawable.rounded_visibility_off_24),
                        onClick = {
                            showOptions = false
                            HiddenEvents.setHidden(context, event, !isHidden)
                        },
                        colors = optionColors,
                        border = ChipDefaults.chipBorder()
                    )
                }
            }
        }
    }
}

@Composable
private fun EventIcon(name: String?, tint: Color) {
    val context = LocalContext.current
    val bitmap = remember(name) { EventIcons.bitmap(context, name)?.asImageBitmap() }
    val modifier = Modifier.size(ChipDefaults.IconSize)
    if (bitmap != null) {
        Icon(bitmap = bitmap, contentDescription = null, modifier = modifier, tint = tint)
    } else {
        Icon(painter = painterResource(R.drawable.rounded_calendar_today_24), contentDescription = null, modifier = modifier, tint = tint)
    }
}

private fun Modifier.dashedOutline(color: Color): Modifier = drawBehind {
    val stroke = 1.5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(minOf(26.dp.toPx(), size.height / 2) - stroke / 2),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
    )
}

private fun viewOnPhone(context: Context, event: CalendarEvent) {
    fun showResult(sent: Boolean) {
        context.startActivity(
            Intent(context, ConfirmationActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(
                    ConfirmationActivity.EXTRA_ANIMATION_TYPE,
                    if (sent) ConfirmationActivity.OPEN_ON_PHONE_ANIMATION else ConfirmationActivity.FAILURE_ANIMATION
                )
        )
    }

    val data = JSONObject()
        .put("id", event.id)
        .put("begin", event.begin)
        .put("end", event.end)
        .toString()
        .toByteArray()
    Wearable.getNodeClient(context).connectedNodes
        .addOnSuccessListener { nodes ->
            nodes.forEach { Wearable.getMessageClient(context).sendMessage(it.id, "/open_event", data) }
            showResult(nodes.isNotEmpty())
        }
        .addOnFailureListener { showResult(false) }
}
