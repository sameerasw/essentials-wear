package com.sameerasw.essentials.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Text
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.components.EssentialsChip
import com.sameerasw.essentials.presentation.components.EssentialsScreen
import com.sameerasw.essentials.presentation.components.EssentialsTitle
import com.sameerasw.essentials.presentation.theme.EssentialsTheme
import com.sameerasw.essentials.utils.ThemeUtil

class UpdateActivity : ComponentActivity() {
    private val canInstall = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateStore.restore(this)
        setContent {
            EssentialsTheme {
                UpdateScreen(canInstall.value)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        UpdateStore.isScreenVisible = true
        canInstall.value = packageManager.canRequestPackageInstalls()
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
    val state by UpdateStore.state.collectAsState()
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

    EssentialsScreen {
        item { EssentialsTitle(text = stringResource(R.string.update_title), color = accentColor) }

        item {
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
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        val canRetry = state == UpdateState.Installing || state is UpdateState.Failed || state == UpdateState.Ready
        if (!canInstall || canRetry) {
            item {
                EssentialsChip(
                    label = stringResource(if (canInstall) R.string.update_install else R.string.update_allow),
                    onClick = {
                        if (canInstall) AppInstaller.install(context) else openAppSettings(context)
                    },
                    icon = painterResource(R.drawable.rounded_mobile_24),
                    colors = ChipDefaults.secondaryChipColors(backgroundColor = chipColor, contentColor = Color.White),
                    border = ChipDefaults.chipBorder(borderStroke = null),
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
