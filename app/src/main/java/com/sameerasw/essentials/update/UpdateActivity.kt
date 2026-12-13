package com.sameerasw.essentials.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.components.EssentialsTimeText
import com.sameerasw.essentials.presentation.theme.EssentialsTheme
import com.sameerasw.essentials.presentation.theme.GoogleSansFlexRoundedWide
import com.sameerasw.essentials.services.CalendarDataListenerService
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.utils.ThemeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val PROGRESS_POLL_MS = 250L
private const val ARC_START_ANGLE = 0f
private const val ARC_END_ANGLE = 180f

class UpdateActivity : ComponentActivity() {
    private val canInstall = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        UpdateStore.restore(this)
        val openedAt = UpdateStore.dismissals.value
        lifecycleScope.launch {
            UpdateStore.dismissals.first { it != openedAt }
            finish()
        }
        setContent {
            EssentialsTheme {
                UpdateScreen(canInstall.value)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        UpdateStore.isScreenVisible = true
        val wasAllowed = canInstall.value
        canInstall.value = packageManager.canRequestPackageInstalls()
        if (canInstall.value != wasAllowed) CalendarDataListenerService.sendStatusUpdateToPhone(this)
        UpdateNotification.dismiss(this)
    }

    override fun onPause() {
        UpdateStore.isScreenVisible = false
        super.onPause()
    }
}

@Composable
private fun UpdateScreen(canInstall: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val state by UpdateStore.state.collectAsState()
    var progress by remember { mutableFloatStateOf(0f) }
    val themeColor = ThemeUtil.getThemeColor(context)
    val chipColor = themeColor?.let { Color(ThemeUtil.getTonedColor(it)) } ?: Color.DarkGray
    val accentColor = themeColor?.let { Color(ThemeUtil.getLightAccentColor(it)) } ?: Color(0xFFB39DDB)

    LaunchedEffect(state, canInstall) {
        if (state == UpdateState.Ready) {
            if (!canInstall) {
                UpdateStore.notifyPhone(context, "needs_permission")
            } else if (UpdateStore.autoInstall) {
                UpdateStore.autoInstall = false
                AppInstaller.install(context)
            }
        }
    }

    LaunchedEffect(state) {
        while (state == UpdateState.Receiving) {
            progress = UpdateStore.receivedFraction(context)
            delay(PROGRESS_POLL_MS)
        }
        if (state == UpdateState.Ready || state == UpdateState.Installing) progress = 1f
    }

    val animatedProgress by animateFloatAsState(targetValue = progress, label = "update_progress")
    val isBusy = state == UpdateState.Receiving || state == UpdateState.Installing
    val canRetry = state == UpdateState.Ready || state == UpdateState.Installing || state is UpdateState.Failed

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        EssentialsTimeText()

        if (isBusy && canInstall) {
            CircularProgressIndicator(
                progress = animatedProgress,
                startAngle = ARC_START_ANGLE,
                endAngle = ARC_END_ANGLE,
                modifier = Modifier.fillMaxSize().padding(4.dp).graphicsLayer { scaleX = -1f },
                indicatorColor = accentColor,
                trackColor = accentColor.copy(alpha = 0.2f),
                strokeWidth = 8.dp,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.rounded_mobile_24),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(28.dp),
            )

            if (state == UpdateState.Receiving && canInstall) {
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.display1.copy(fontFamily = GoogleSansFlexRoundedWide),
                )
            }

            Text(
                text =
                    stringResource(
                        when {
                            !canInstall -> R.string.update_needs_permission
                            state == UpdateState.Receiving -> R.string.update_receiving
                            state == UpdateState.Ready -> R.string.update_ready
                            state == UpdateState.Installing -> R.string.update_installing
                            state is UpdateState.Failed -> R.string.update_failed
                            else -> R.string.update_waiting
                        },
                    ),
                style = MaterialTheme.typography.body2,
                textAlign = TextAlign.Center,
            )

            if (!canInstall || (canRetry && state != UpdateState.Installing)) {
                CompactChip(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        if (canInstall) AppInstaller.install(context) else openAppSettings(context)
                    },
                    label = {
                        Text(stringResource(if (canInstall) R.string.update_install else R.string.update_allow))
                    },
                    colors = ChipDefaults.primaryChipColors(backgroundColor = chipColor, contentColor = Color.White),
                )
            }
        }
    }
}

fun openAppSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
