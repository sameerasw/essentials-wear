package com.sameerasw.essentials.presentation.yourandroid

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import com.sameerasw.essentials.services.CalendarDataListenerService
import com.sameerasw.essentials.services.CustomControl
import com.sameerasw.essentials.services.CustomControls
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.input.rotary.onPreRotaryScrollEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.components.EssentialsScreen
import com.sameerasw.essentials.presentation.components.EssentialsTitle
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.ThemeUtil

@Composable
fun YourAndroidScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
    val focusRequester = remember { FocusRequester() }
    val listState = rememberScalingLazyListState()
    val windowInfo = LocalWindowInfo.current
    
    // Reactive state for battery info
    val batteryLevelState = remember { mutableStateOf(prefs.getInt("phone_battery_level", -1)) }
    val isChargingState = remember { mutableStateOf(prefs.getBoolean("phone_is_charging", false)) }

    // Reactive state for flashlight info
    val flashlightOnState = remember { mutableStateOf(prefs.getBoolean("phone_flashlight_on", false)) }
    val flashlightLevelState = remember { mutableStateOf(prefs.getInt("phone_flashlight_level", 1)) }
    val flashlightMaxLevelState = remember { mutableStateOf(prefs.getInt("phone_flashlight_max_level", 1)) }
    val flashlightIntensitySupportedState = remember { mutableStateOf(prefs.getBoolean("phone_flashlight_intensity_supported", false)) }
    val ringerModeState = remember { mutableStateOf(prefs.getInt("phone_ringer_mode", 2)) }
    val deviceNameState = remember { mutableStateOf(prefs.getString("phone_device_name", "")) }
    val flashlightPulseEnabledState = remember { mutableStateOf(prefs.getBoolean("phone_flashlight_pulse_enabled", false)) }
    val aodStateState = remember { mutableStateOf(prefs.getInt("phone_aod_state", 0)) }
    val tapToWakeEnabledState = remember { mutableStateOf(prefs.getBoolean("phone_tap_to_wake_enabled", true)) }
    val defaultLayout = "LOCK,SOUND,FLASHLIGHT,FLASHLIGHT_PULSE,AOD,TAP_TO_WAKE"
    val watchControlsLayoutState = remember { mutableStateOf(prefs.getString("phone_watch_controls_layout", defaultLayout) ?: defaultLayout) }

    var customControls by remember { mutableStateOf(CustomControls.load(context)) }
    var controlStates by remember { mutableStateOf(CustomControls.loadStates(context)) }

    // Local brightness for smooth crown adjustment
    var localFlashlightLevel by remember { mutableStateOf(flashlightLevelState.value.toFloat()) }
    var lastUserAdjustmentTime by remember { mutableStateOf(0L) }

    fun sendMessage(path: String, data: ByteArray = byteArrayOf()) {
        val nodeClient = Wearable.getNodeClient(context)
        nodeClient.connectedNodes.addOnSuccessListener { nodes ->
            val messageClient = Wearable.getMessageClient(context)
            for (node in nodes) {
                messageClient.sendMessage(node.id, path, data)
            }
        }
    }

    // Sync local level when state changes from phone
    LaunchedEffect(flashlightLevelState.value) {
        if (System.currentTimeMillis() - lastUserAdjustmentTime > 1500) {
            localFlashlightLevel = flashlightLevelState.value.toFloat()
        }
    }

    LaunchedEffect(Unit) {
        CalendarDataListenerService.sendStatusUpdateToPhone(context)
    }

    // Observe preference changes
    DisposableEffect(Unit) {
        val listener =
            android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
                when (key) {
                    "phone_battery_level" -> batteryLevelState.value = p.getInt(key, -1)
                    "phone_is_charging" -> isChargingState.value = p.getBoolean(key, false)
                    "phone_flashlight_on" -> flashlightOnState.value = p.getBoolean(key, false)
                    "phone_flashlight_level" -> flashlightLevelState.value = p.getInt(key, 1)
                    "phone_flashlight_max_level" -> flashlightMaxLevelState.value = p.getInt(key, 1)
                    "phone_flashlight_intensity_supported" -> flashlightIntensitySupportedState.value = p.getBoolean(key, false)
                    "phone_ringer_mode" -> ringerModeState.value = p.getInt(key, 2)
                    "phone_device_name" -> deviceNameState.value = p.getString(key, "")
                    "phone_flashlight_pulse_enabled" -> flashlightPulseEnabledState.value = p.getBoolean(key, false)
                    "phone_aod_state" -> aodStateState.value = p.getInt(key, 0)
                    "phone_tap_to_wake_enabled" -> tapToWakeEnabledState.value = p.getBoolean(key, true)
                    CustomControls.STATES_PREF_KEY -> controlStates = CustomControls.loadStates(context)
                    CustomControls.PREF_KEY -> customControls = CustomControls.load(context)
                    "phone_watch_controls_layout" -> watchControlsLayoutState.value = p.getString(key, defaultLayout) ?: defaultLayout
                }
            }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    // Sync brightness to phone with debouncing
    LaunchedEffect(localFlashlightLevel) {
        if (flashlightOnState.value && flashlightIntensitySupportedState.value) {
            // Debounce to avoid spamming the wearable message layer
            delay(100)
            val roundedLevel = localFlashlightLevel.toInt().coerceIn(1, flashlightMaxLevelState.value)
            if (roundedLevel != flashlightLevelState.value) {
                sendMessage("/set_flashlight_intensity", roundedLevel.toString().toByteArray())
            }
        }
    }

    val batteryLevel = batteryLevelState.value
    val isCharging = isChargingState.value

    val themeColor = remember { ThemeUtil.getThemeColor(context) }
    val lightAccentColor = themeColor?.let {
        Color(ThemeUtil.getLightAccentColor(it))
    } ?: Color(0xFFB39DDB.toInt())

    val bubbleColors = ButtonDefaults.buttonColors(
        backgroundColor = lightAccentColor,
        contentColor = Color.Black
    )

    // Request sync from phone on entry
    LaunchedEffect(Unit) {
        val nodeClient = Wearable.getNodeClient(context)
        nodeClient.connectedNodes.addOnSuccessListener { nodes ->
            val messageClient = Wearable.getMessageClient(context)
            for (node in nodes) {
                messageClient.sendMessage(node.id, "/request_device_info_sync", byteArrayOf())
            }
        }
    }

    // Request focus for rotary events
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) focusRequester.requestFocus()
    }

    val activeKeys = remember(watchControlsLayoutState.value, customControls) {
        watchControlsLayoutState.value.split(",").filter {
            it.isNotBlank() && (!it.startsWith(CustomControls.KEY_PREFIX) || it in customControls)
        }
    }
    val rows = remember(activeKeys) {
        val result = mutableListOf<List<String>>()
        var index = 0
        var size = 3
        while (index < activeKeys.size) {
            result.add(activeKeys.subList(index, minOf(index + size, activeKeys.size)))
            index += size
            size = if (size == 3) 2 else 3
        }
        result
    }

    EssentialsScreen(
        state = listState,
        rotaryScrollableBehavior = null,
        modifier = Modifier
            .onPreRotaryScrollEvent {
                if (flashlightOnState.value && flashlightIntensitySupportedState.value) {
                    val delta = it.verticalScrollPixels
                    val maxLevel = flashlightMaxLevelState.value
                    // Adjust sensitivity (delta / 10f)
                    val newLevel = (localFlashlightLevel + delta / 10f).coerceIn(1f, maxLevel.toFloat())
                    if (newLevel.toInt() != localFlashlightLevel.toInt()) {
                        HapticUtil.performUIHaptic(view)
                    }
                    lastUserAdjustmentTime = System.currentTimeMillis()
                    localFlashlightLevel = newLevel
                    true
                } else {
                    false
                }
            }
            .rotaryScrollable(RotaryScrollableDefaults.behavior(listState), focusRequester)
    ) {
        val isDeviceFound = !deviceNameState.value.isNullOrBlank()

        item {
            EssentialsTitle(
                text = stringResource(R.string.feature_your_android),
                color = lightAccentColor
            )
        }

        for (rowItems in rows) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (key in rowItems) {
                        customControls[key]?.let { control ->
                            CustomControlButton(
                                control = control,
                                isOn = controlStates[control.id] == true,
                                accentColor = lightAccentColor,
                                enabled = isDeviceFound,
                                onClick = {
                                    HapticUtil.performUIHaptic(view)
                                    sendMessage(CustomControls.RUN_PATH, control.id.toByteArray())
                                }
                            )
                        }
                        when (key) {
                            "LOCK" -> {
                                // Lock Bubble
                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/lock_device")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .border(
                                            BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                            CircleShape
                                        ),
                                    colors = ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    ),
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.rounded_lock_24),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                            "FLASHLIGHT" -> {
                                // Flashlight Bubble
                                val flashlightOn = flashlightOnState.value
                                val flashlightLevel = localFlashlightLevel
                                val maxLevel = flashlightMaxLevelState.value
                                val intensitySupported = flashlightIntensitySupportedState.value
                                
                                val buttonColors = if (flashlightOn) {
                                    bubbleColors // Filled accent
                                } else {
                                    ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    )
                                }

                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/toggle_flashlight")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .then(
                                            if (!flashlightOn) Modifier.border(
                                                BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    colors = buttonColors,
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        // Inset black ring inside button
                                        if (flashlightOn && intensitySupported) {
                                            CircularProgressIndicator(
                                                progress = flashlightLevel / maxOf(1f, maxLevel.toFloat()),
                                                modifier = Modifier.size(52.dp),
                                                strokeWidth = 3.dp,
                                                indicatorColor = Color.Black.copy(alpha = 0.35f),
                                                trackColor = Color.Transparent
                                            )
                                        }
                                        
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                painter = painterResource(id = if (flashlightOn) R.drawable.round_flashlight_on_24 else R.drawable.rounded_flashlight_on_24),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            "SOUND" -> {
                                // Sound Mode Bubble
                                val ringerMode = ringerModeState.value
                                val isNormal = ringerMode == 2 // AudioManager.RINGER_MODE_NORMAL
                                
                                val soundModeColors = if (!isNormal) {
                                    bubbleColors // Filled for Vibrate/Silent
                                } else {
                                    ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    )
                                }

                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/toggle_sound_mode")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .then(
                                            if (isNormal) Modifier.border(
                                                BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    colors = soundModeColors,
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    val soundIcon = when (ringerMode) {
                                        1 -> R.drawable.rounded_mobile_vibrate_24
                                        0 -> R.drawable.rounded_volume_off_24
                                        else -> R.drawable.rounded_volume_up_24
                                    }
                                    Icon(
                                        painter = painterResource(id = soundIcon),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            "FLASHLIGHT_PULSE" -> {
                                // Flashlight Pulse Bubble
                                val pulseEnabled = flashlightPulseEnabledState.value
                                val pulseColors = if (pulseEnabled) {
                                    bubbleColors // Filled accent
                                } else {
                                    ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    )
                                }

                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/toggle_flashlight_pulse")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .then(
                                            if (!pulseEnabled) Modifier.border(
                                                BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    colors = pulseColors,
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.outline_backlight_high_24),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            "AOD" -> {
                                // AOD Bubble
                                val aodState = aodStateState.value
                                val aodEnabled = aodState == 1 || aodState == 2
                                val aodColors = if (aodEnabled) {
                                    bubbleColors // Filled accent
                                } else {
                                    ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    )
                                }

                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/toggle_aod")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .then(
                                            if (!aodEnabled) Modifier.border(
                                                BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    colors = aodColors,
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    val aodIcon = when (aodState) {
                                        2 -> R.drawable.outline_mobile_chat_24
                                        1 -> R.drawable.rounded_mobile_text_2_24
                                        else -> R.drawable.rounded_mobile_off_24
                                    }
                                    Icon(
                                        painter = painterResource(id = aodIcon),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            "TAP_TO_WAKE" -> {
                                // Tap to Wake Bubble
                                val tapToWakeEnabled = tapToWakeEnabledState.value
                                val tapToWakeColors = if (tapToWakeEnabled) {
                                    bubbleColors // Filled accent
                                } else {
                                    ButtonDefaults.buttonColors(
                                        backgroundColor = Color.Transparent,
                                        contentColor = Color.White
                                    )
                                }

                                Button(
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        sendMessage("/toggle_tap_to_wake")
                                    },
                                    modifier = Modifier
                                        .size(52.dp)
                                        .then(
                                            if (!tapToWakeEnabled) Modifier.border(
                                                BorderStroke(1.dp, lightAccentColor.copy(alpha = 0.5f)),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    colors = tapToWakeColors,
                                    shape = CircleShape,
                                    enabled = isDeviceFound
                                ) {
                                    Icon(
                                        painter = painterResource(id = if (tapToWakeEnabled) R.drawable.rounded_touch_app_24 else R.drawable.rounded_do_not_touch_24),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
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

@Composable
private fun CustomControlButton(
    control: CustomControl,
    isOn: Boolean,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val icon = remember(control.iconPath) { BitmapFactory.decodeFile(control.iconPath)?.asImageBitmap() }
    Button(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .then(
                if (isOn) Modifier else Modifier.border(BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)), CircleShape)
            ),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (isOn) accentColor else Color.Transparent,
            contentColor = if (isOn) Color.Black else Color.White
        ),
        shape = CircleShape,
        enabled = enabled
    ) {
        when {
            icon == null -> Icon(
                painter = painterResource(id = R.drawable.rounded_touch_app_24),
                contentDescription = control.label,
                modifier = Modifier.size(24.dp)
            )
            control.tinted -> Icon(
                bitmap = icon,
                contentDescription = control.label,
                modifier = Modifier.size(24.dp)
            )
            else -> Image(
                bitmap = icon,
                contentDescription = control.label,
                modifier = Modifier.size(32.dp).clip(CircleShape)
            )
        }
    }
}
