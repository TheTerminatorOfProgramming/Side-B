package com.ttop.audiodeck.playback.equalizer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.media.audiofx.AudioEffect
import com.ttop.audiodeck.util.Preferences
import java.util.Locale

data class ExternalEqualizerApp(
    val packageName: String,
    val activityName: String? = null,
    val label: String,
    val supportsAudioEffectPanel: Boolean
)

sealed interface ExternalEqualizerLaunchResult {
    data class Launch(val intent: Intent) : ExternalEqualizerLaunchResult
    data object MissingAudioSession : ExternalEqualizerLaunchResult
    data object NotAvailable : ExternalEqualizerLaunchResult
}

object ExternalEqualizerResolver {

    val KNOWN_STANDALONE_EQUALIZER_PACKAGES: List<String> = listOf(
        "com.pittvandewitt.wavelet",
        "com.maxmpz.equalizer",
        "me.timschneeberger.rootlessjamesdsp",
        "james.dsp",
        "com.pittvandewitt.viperfx",
        "com.devdnua.equalizer.free",
        "com.devdnua.equalizer",
        "com.jazibkhan.equalizer",
        "com.wisescheme.reeq01",
        "com.wisescheme.reeq02",
        "com.phascinate.precisevolume",
        "com.samsung.android.soundassistant",
        "com.motorola.dolby.dolbyui",
        "com.dolby.daxappui",
        "com.dolby.daxappui2"
    )

    fun discoverExternalEqualizers(context: Context): List<ExternalEqualizerApp> {
        val pm = context.packageManager
        val selfPackage = context.packageName

        val panelIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
        val panelApps = queryIntentActivitiesCompat(pm, panelIntent)
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                if (!activityInfo.exported) return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                val rawLabel = runCatching { resolveInfo.loadLabel(pm).toString() }.getOrNull()
                    ?.trim()
                    .orEmpty()
                val fallbackAppLabel = loadApplicationLabel(pm, pkg)
                ExternalEqualizerApp(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = rawLabel.ifEmpty { fallbackAppLabel.ifEmpty { pkg } },
                    supportsAudioEffectPanel = true
                )
            }

        val knownStandaloneApps = KNOWN_STANDALONE_EQUALIZER_PACKAGES.mapNotNull { pkg ->
            if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
            val label = loadApplicationLabel(pm, pkg).ifEmpty { pkg }
            ExternalEqualizerApp(
                packageName = pkg,
                activityName = null,
                label = label,
                supportsAudioEffectPanel = false
            )
        }

        return deduplicateAndSortApps(
            panelApps = panelApps,
            standaloneApps = knownStandaloneApps,
            selfPackageName = selfPackage
        )
    }

    fun hasExternalEqualizer(context: Context): Boolean {
        val pm = context.packageManager
        val panelIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
        if (resolveActivityCompat(pm, panelIntent) != null) {
            return true
        }
        return discoverExternalEqualizers(context).isNotEmpty()
    }

    fun resolveLaunch(
        context: Context,
        audioSessionId: Int,
        selectedPackage: String = Preferences.externalEqualizerPackage
    ): ExternalEqualizerLaunchResult {
        val pm = context.packageManager
        val trimmedPackage = selectedPackage.trim()

        if (trimmedPackage.isNotEmpty() && !trimmedPackage.equals(context.packageName, ignoreCase = true)) {
            val selectedPanelIntent = createPanelIntent(context, audioSessionId).apply {
                setPackage(trimmedPackage)
            }
            val resolvedPanel = resolveActivityCompat(pm, selectedPanelIntent)
            if (resolvedPanel?.activityInfo != null) {
                if (audioSessionId == AudioEffect.ERROR_BAD_VALUE) {
                    return ExternalEqualizerLaunchResult.MissingAudioSession
                }
                selectedPanelIntent.component = ComponentName(
                    resolvedPanel.activityInfo.packageName,
                    resolvedPanel.activityInfo.name
                )
                return ExternalEqualizerLaunchResult.Launch(selectedPanelIntent)
            }

            val standaloneLaunchIntent = pm.getLaunchIntentForPackage(trimmedPackage)
            if (standaloneLaunchIntent != null) {
                standaloneLaunchIntent.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                standaloneLaunchIntent.putExtra(
                    AudioEffect.EXTRA_CONTENT_TYPE,
                    AudioEffect.CONTENT_TYPE_MUSIC
                )
                if (audioSessionId != AudioEffect.ERROR_BAD_VALUE) {
                    standaloneLaunchIntent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
                }
                return ExternalEqualizerLaunchResult.Launch(standaloneLaunchIntent)
            }
        }

        // Fall back to the default equalizer available on the device.
        val defaultPanelIntent = createPanelIntent(context, audioSessionId)
        if (resolveActivityCompat(pm, defaultPanelIntent) != null) {
            if (audioSessionId == AudioEffect.ERROR_BAD_VALUE) {
                return ExternalEqualizerLaunchResult.MissingAudioSession
            }
            return ExternalEqualizerLaunchResult.Launch(defaultPanelIntent)
        }

        val fallbackStandalone = discoverExternalEqualizers(context).firstOrNull()
        if (fallbackStandalone != null) {
            val launchIntent = pm.getLaunchIntentForPackage(fallbackStandalone.packageName)
            if (launchIntent != null) {
                launchIntent.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                launchIntent.putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                if (audioSessionId != AudioEffect.ERROR_BAD_VALUE) {
                    launchIntent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
                }
                return ExternalEqualizerLaunchResult.Launch(launchIntent)
            }
        }

        return ExternalEqualizerLaunchResult.NotAvailable
    }

    internal fun deduplicateAndSortApps(
        panelApps: List<ExternalEqualizerApp>,
        standaloneApps: List<ExternalEqualizerApp>,
        selfPackageName: String
    ): List<ExternalEqualizerApp> {
        val byPackage = LinkedHashMap<String, ExternalEqualizerApp>()
        for (app in panelApps) {
            val pkg = app.packageName.trim()
            if (pkg.isEmpty() || pkg.equals(selfPackageName, ignoreCase = true)) continue
            if (pkg !in byPackage) {
                byPackage[pkg] = app.copy(
                    packageName = pkg,
                    label = app.label.trim().ifEmpty { pkg }
                )
            }
        }
        for (app in standaloneApps) {
            val pkg = app.packageName.trim()
            if (pkg.isEmpty() || pkg.equals(selfPackageName, ignoreCase = true)) continue
            if (pkg !in byPackage) {
                byPackage[pkg] = app.copy(
                    packageName = pkg,
                    label = app.label.trim().ifEmpty { pkg }
                )
            }
        }
        return byPackage.values.sortedWith(
            compareBy<ExternalEqualizerApp> { it.label.lowercase(Locale.ROOT) }
                .thenBy { it.packageName.lowercase(Locale.ROOT) }
        )
    }

    internal fun selectTargetApp(
        availableApps: List<ExternalEqualizerApp>,
        selectedPackage: String
    ): ExternalEqualizerApp? {
        val trimmed = selectedPackage.trim()
        if (trimmed.isEmpty()) return null
        return availableApps.firstOrNull { it.packageName.equals(trimmed, ignoreCase = true) }
    }

    private fun createPanelIntent(context: Context, audioSessionId: Int): Intent {
        return Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            if (audioSessionId != AudioEffect.ERROR_BAD_VALUE) {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
            }
        }
    }

    private fun loadApplicationLabel(pm: PackageManager, packageName: String): String {
        return runCatching {
            val appInfo = pm.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(0)
            )
            pm.getApplicationLabel(appInfo).toString().trim()
        }.getOrDefault("")
    }

    private fun queryIntentActivitiesCompat(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return runCatching {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        }.getOrDefault(emptyList())
    }

    private fun resolveActivityCompat(pm: PackageManager, intent: Intent): ResolveInfo? {
        return runCatching {
            pm.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        }.getOrNull()
    }
}
