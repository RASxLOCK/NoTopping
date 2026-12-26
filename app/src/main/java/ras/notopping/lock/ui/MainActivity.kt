package ras.notopping.lock.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ras.notopping.lock.App
import ras.notopping.lock.R
import ras.notopping.lock.ScrollTopConfig
import io.github.libxposed.service.XposedService
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.icon.basic.Close
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

private val SuccessContainerLight = Color(0xFFDDF7E7)
private val SuccessContainerDark = Color(0xFF173D29)
private val SuccessTitleLight = Color(0xFF0B9B58)
private val SuccessTitleDark = Color(0xFF6FE39F)
private val SuccessCheckLight = Color(0xFF18B86A)
private val SuccessCheckDark = Color(0xFF4ADE80)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MiuixTheme(colors = colors) {
                SettingsScreen()
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    var currentService by remember { mutableStateOf(App.service) }

    DisposableEffect(Unit) {
        val listener = object : App.ServiceListener {
            override fun onServiceChanged(service: XposedService?) {
                currentService = service
            }
        }
        App.addServiceListener(listener)
        onDispose { App.removeServiceListener(listener) }
    }

    val hostVersion = remember(currentService) {
        currentService?.let { service -> readHostLabel(service) }
    }

    val prefs = remember(currentService) {
        currentService?.let { service ->
            runCatching {
                service.getRemotePreferences(ScrollTopConfig.PREF_NAME)
            }.getOrNull()
        }
    }

    var mode by remember(prefs) {
        mutableStateOf(
            prefs?.let { remotePrefs ->
                runCatching {
                    ScrollTopConfig.normalizeMode(
                        remotePrefs.getInt(
                            ScrollTopConfig.KEY_MODE,
                            ScrollTopConfig.DEFAULT_MODE,
                        ),
                    )
                }.getOrDefault(ScrollTopConfig.DEFAULT_MODE)
            } ?: ScrollTopConfig.DEFAULT_MODE,
        )
    }

    fun updateMode(newMode: Int) {
        val remotePrefs = prefs ?: return
        if (mode == newMode) return

        val previous = mode
        hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
        mode = newMode
        runCatching {
            remotePrefs.edit().putInt(ScrollTopConfig.KEY_MODE, newMode).apply()
        }.onFailure {
            mode = previous
            Toast.makeText(context, context.getString(R.string.write_failed), Toast.LENGTH_SHORT).show()
        }
    }

    val connected = currentService != null
    val editable = prefs != null
    val selectedColors = BasicComponentColors(
        color = MiuixTheme.colorScheme.primary,
        disabledColor = MiuixTheme.colorScheme.disabledPrimary,
    )

    Scaffold(
        topBar = {
            TopAppBar(title = stringResource(R.string.app_name))
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                StatusCard(
                    connected = connected,
                    editable = editable,
                    hostVersion = hostVersion,
                )
            }

            item {
                SmallTitle(text = stringResource(R.string.section_options))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    val blockAllSelected = mode == ScrollTopConfig.MODE_BLOCK_ALL
                    RadioButtonPreference(
                        title = stringResource(R.string.option_block_all_title),
                        summary = stringResource(R.string.option_block_all_summary),
                        selected = blockAllSelected,
                        titleColor = if (blockAllSelected) {
                            selectedColors
                        } else {
                            BasicComponentDefaults.titleColor()
                        },
                        summaryColor = if (blockAllSelected) {
                            selectedColors
                        } else {
                            BasicComponentDefaults.summaryColor()
                        },
                        radioButtonLocation = RadioButtonLocation.End,
                        onClick = { updateMode(ScrollTopConfig.MODE_BLOCK_ALL) },
                        enabled = editable,
                    )
                    val doubleTapSelected = mode == ScrollTopConfig.MODE_DOUBLE_TAP
                    RadioButtonPreference(
                        title = stringResource(R.string.option_double_tap_title),
                        summary = stringResource(R.string.option_double_tap_summary),
                        selected = doubleTapSelected,
                        titleColor = if (doubleTapSelected) {
                            selectedColors
                        } else {
                            BasicComponentDefaults.titleColor()
                        },
                        summaryColor = if (doubleTapSelected) {
                            selectedColors
                        } else {
                            BasicComponentDefaults.summaryColor()
                        },
                        radioButtonLocation = RadioButtonLocation.End,
                        onClick = { updateMode(ScrollTopConfig.MODE_DOUBLE_TAP) },
                        enabled = editable,
                    )
                }
            }

            item {
                SmallTitle(text = stringResource(R.string.section_notes))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.notes_text),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item {
                AuthorFooter()
            }
        }
    }
}

@Composable
private fun StatusCard(
    connected: Boolean,
    editable: Boolean,
    hostVersion: String?,
) {
    val ready = connected && editable
    val dark = isSystemInDarkTheme()
    val title = stringResource(
        if (ready) R.string.status_activated else R.string.status_inactive,
    )
    val summary = when {
        !connected -> stringResource(R.string.status_hint_not_connected)
        !editable -> stringResource(R.string.status_hint_no_prefs)
        else -> hostVersion ?: stringResource(R.string.status_host_fallback)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.defaultColors(
            color = when {
                ready -> if (dark) SuccessContainerDark else SuccessContainerLight
                else -> MiuixTheme.colorScheme.errorContainer
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                start = 18.dp,
                end = 10.dp,
                top = 14.dp,
                bottom = 14.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.headline2,
                    color = if (ready) {
                        if (dark) SuccessTitleDark else SuccessTitleLight
                    } else {
                        MiuixTheme.colorScheme.error
                    },
                )
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.body2,
                    color = if (ready) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.onErrorContainer
                    },
                )
            }
            Icon(
                imageVector = if (ready) {
                    MiuixIcons.Basic.Check
                } else {
                    MiuixIcons.Basic.Close
                },
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(54.dp),
                tint = if (ready) {
                    if (dark) SuccessCheckDark else SuccessCheckLight
                } else {
                    MiuixTheme.colorScheme.error
                },
            )
        }
    }
}

private fun readHostLabel(service: XposedService): String? {
    val frameworkName = runCatching { service.getFrameworkName() }.getOrNull()?.trim().orEmpty()
    val frameworkVersion = runCatching { service.getFrameworkVersion() }.getOrNull()?.trim().orEmpty()
    if (frameworkVersion.isEmpty()) {
        return frameworkName.ifEmpty { null }
    }

    val versionCode = runCatching { service.getFrameworkVersionCode() }.getOrDefault(0L)
    val versionWithCode = if (versionCode > 0L && !frameworkVersion.contains(versionCode.toString())) {
        "$frameworkVersion ($versionCode)"
    } else {
        frameworkVersion
    }
    return if (frameworkName.isEmpty()) versionWithCode else "$frameworkName $versionWithCode"
}

@Composable
private fun AuthorFooter() {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
            .clickable { uriHandler.openUri("https://github.com/RASxLOCK") },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = "GitHub",
            modifier = Modifier.size(18.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "@RASxLOCK",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
