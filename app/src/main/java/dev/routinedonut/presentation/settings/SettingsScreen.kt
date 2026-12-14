package dev.routinedonut.presentation.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.routinedonut.R
import dev.routinedonut.data.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.widget.refresh

internal val LocalPlannerSettings = staticCompositionLocalOf { PlannerSettings() }

@Composable
internal fun Options(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    select: (Int) -> Unit,
) {
    Row(
        modifier
            .selectableGroup()
            .background(ink.copy(alpha = .055f), RoundedCornerShape(15.dp))
            .padding(3.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = selected == i
            Box(
                Modifier.weight(1f)
                    .heightIn(min = 40.dp)
                    .background(
                        if (active) paper else androidx.compose.ui.graphics.Color.Transparent,
                        RoundedCornerShape(12.dp),
                    )
                    .selectable(active, role = Role.RadioButton) { select(i) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) accent else secondary,
                    fontWeight = if (active) semi else null,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun Section(title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(top = 24.dp, bottom = 6.dp),
        color = accent,
        fontWeight = semi,
        fontSize = 13.sp,
    )
}

@Composable
private fun SettingRow(label: Int, value: String = "", click: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (click != null) Modifier.clickable(onClick = click) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), fontSize = 16.sp)
        Text(value, color = secondary, fontSize = 14.sp)
        if (click != null)
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                Modifier.size(21.dp),
                tint = secondary,
            )
    }
}

@Composable
internal fun SettingsScreen(
    modifier: Modifier,
    change: ((PlannerSettings) -> PlannerSettings) -> Unit,
) {
    val context = LocalContext.current
    val prefs = LocalPlannerSettings.current
    val manager = context.getSystemService(NotificationManager::class.java)
    fun allowed() =
        manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(prefs.sound.channelId)?.importance !=
                NotificationManager.IMPORTANCE_NONE
    var granted by remember(prefs.sound) { mutableStateOf(allowed()) }
    LifecycleResumeEffect(prefs.sound) {
        granted = allowed()
        onPauseOrDispose {}
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted = allowed()
        }
    var dialog by remember { mutableIntStateOf(0) }
    val languages = listOf("", "ko", "en", "ja")
    val names =
        listOf(
            stringResource(R.string.system_language),
            stringResource(R.string.korean),
            stringResource(R.string.english),
            stringResource(R.string.japanese),
        )
    val selected =
        languages.indexOf(context.languageChoice(prefs).substringBefore('-')).coerceAtLeast(0)
    val intervals = listOf(5, 10, 15, 30)
    val times = intervals.map { stringResource(R.string.duration_minutes, it) }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp)
    ) {
        Text(
            stringResource(R.string.settings),
            Modifier.padding(top = 18.dp),
            fontWeight = semi,
            fontSize = 20.sp,
        )
        Section(R.string.display_section)
        Text(
            stringResource(R.string.time_format),
            Modifier.padding(vertical = 10.dp),
            fontSize = 16.sp,
        )
        Options(
            listOf(stringResource(R.string.full_day), stringResource(R.string.half_day)),
            if (prefs.twelve) 1 else 0,
            Modifier.fillMaxWidth(),
        ) { index ->
            change { it.copy(twelve = index == 1) }
        }
        SettingRow(R.string.language, names[selected]) { dialog = R.string.language }
        HorizontalDivider(color = ink.copy(alpha = .08f))
        Section(R.string.alert_section)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(
                prefs.notifications,
                role = Role.Switch,
            ) { on ->
                change { it.copy(notifications = on) }
                if (on && !granted && Build.VERSION.SDK_INT >= 33)
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.notification_channel),
                Modifier.weight(1f),
                fontSize = 16.sp,
            )
            Switch(
                prefs.notifications,
                null,
                colors =
                    SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = paper),
            )
        }
        if (prefs.notifications) {
            if (!granted)
                TextButton({
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) {
                    Text(stringResource(R.string.allow_alerts))
                }
            SoundOptions(prefs.sound) { sound -> change { it.copy(sound = sound) } }
            SettingRow(
                R.string.snooze_interval,
                stringResource(R.string.duration_minutes, prefs.snooze),
            ) {
                dialog = R.string.snooze_interval
            }
        }
        HorizontalDivider(color = ink.copy(alpha = .08f))
        Section(R.string.about_section)
        val version = remember {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }
        SettingRow(R.string.version, version)
        SettingRow(R.string.licenses) { dialog = R.string.licenses }
    }
    if (dialog != 0)
        AlertDialog(
            onDismissRequest = { dialog = 0 },
            containerColor = paper,
            title = {
                Text(
                    stringResource(dialog),
                    fontFamily = appFont,
                    fontWeight = semi,
                    fontSize = 18.sp,
                )
            },
            text = {
                if (dialog == R.string.licenses) {
                    val notices = remember {
                        fun read(id: Int) =
                            context.resources.openRawResource(id).bufferedReader().use {
                                it.readText()
                            }
                        "AndroidX · Kotlin · Coroutines · Hilt · Dagger\n" +
                            read(R.raw.apache_license) +
                            "\n\nPretendard\n" +
                            read(R.raw.pretendard_license)
                    }
                    Text(
                        notices,
                        Modifier.verticalScroll(rememberScrollState()),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                } else {
                    val language = dialog == R.string.language
                    Column(Modifier.selectableGroup()) {
                        (if (language) names else times).forEachIndexed { index, name ->
                            val active =
                                index ==
                                    (if (language) selected else intervals.indexOf(prefs.snooze))
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 50.dp).selectable(
                                    active,
                                    role = Role.RadioButton,
                                ) {
                                    dialog = 0
                                    if (!language) change { it.copy(snooze = intervals[index]) }
                                    else if (Build.VERSION.SDK_INT >= 33) {
                                        context.setPlatformLanguage(languages[index])
                                        refresh(context)
                                    } else change { it.copy(language = languages[index]) }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    Modifier.weight(1f),
                                    fontFamily = appFont,
                                    color = if (active) accent else ink,
                                )
                                if (active) Icon(Icons.Default.Check, null, tint = accent)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ dialog = 0 }) { Text(stringResource(R.string.close)) } },
        )
}

@Composable
private fun SoundOptions(selected: ReminderSound, select: (ReminderSound) -> Unit) {
    val context = LocalContext.current
    var preview by remember { mutableStateOf<MediaPlayer?>(null) }
    fun stopPreview() {
        preview?.release()
        preview = null
    }
    LifecycleResumeEffect(Unit) { onPauseOrDispose { stopPreview() } }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.reminder_sound), Modifier.weight(1f), fontSize = 16.sp)
        TextButton(
            onClick = {
                stopPreview()
                preview = MediaPlayer.create(context, R.raw.mongle)?.apply {
                    setOnCompletionListener { player ->
                        if (preview === player) stopPreview()
                    }
                    start()
                }
            }
        ) {
            Text(stringResource(R.string.mongle_preview), color = accent, fontSize = 14.sp)
        }
    }
    val sounds = ReminderSound.entries
    Options(
        sounds.map { sound ->
            stringResource(
                when (sound) {
                    ReminderSound.Mongle -> R.string.sound_mongle
                    ReminderSound.System -> R.string.sound_system
                    ReminderSound.Silent -> R.string.sound_silent
                }
            )
        },
        sounds.indexOf(selected),
        Modifier.fillMaxWidth(),
    ) { index ->
        stopPreview()
        select(sounds[index])
    }
}
