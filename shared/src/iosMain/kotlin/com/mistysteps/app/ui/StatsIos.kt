package com.mistysteps.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.mistysteps.app.data.FogSettings
import com.mistysteps.app.data.PointStore
import com.mistysteps.app.data.SessionStore
import com.mistysteps.app.data.BackupHost
import com.mistysteps.app.maps.PackEntry
import com.mistysteps.app.maps.PackManager
import com.mistysteps.app.offline.CityIndex
import com.mistysteps.app.pin.Pin
import com.mistysteps.app.stats.LocalStatsSource
import com.mistysteps.app.stats.PillKey
import com.mistysteps.app.stats.PillRefresh
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.stringWithContentsOfFile
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** The country index shipped in the app bundle (`nl-index.json`), or null when it cannot be read. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun bundledCityIndex(): CityIndex? {
    val path = NSBundle.mainBundle.pathForResource("nl-index", "json") ?: return null
    val text = NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) ?: return null
    return runCatching { CityIndex.parse(text) }.getOrNull()
}

/** The stats page counted from the trails on this device. [hereLat]/[hereLon] are where you are now (or null). */
fun statsViewController(
    points: PointStore,
    sessions: SessionStore,
    hereLat: Double?,
    hereLon: Double?,
    pins: StateFlow<List<Pin>>,
    onOpenWalk: (Long) -> Unit,
    onClose: () -> Unit,
): UIViewController = ComposeUIViewController {
    MistyTheme {
        val source = remember { LocalStatsSource(points, sessions, lazy { bundledCityIndex() }) }
        StatsScreen(
            source = source,
            pins = pins,
            here = if (hereLat != null && hereLon != null) hereLat to hereLon else null,
            showBattery = false,
            onClose = onClose,
            onOpenWalk = onOpenWalk,
            onOpenPin = {},
        )
    }
}

/**
 * The "You" page: your character and the settings. The maps card opens the province picker through [onOpenPicker].
 */
fun youViewController(
    versionName: String,
    backup: BackupHost,
    packs: PackManager,
    provinces: List<PackEntry>?,
    onOpenPicker: () -> Unit,
    onOpenAbout: () -> Unit,
    onClose: () -> Unit,
): UIViewController = ComposeUIViewController {
    MistyTheme {
        val defaults = NSUserDefaults.standardUserDefaults
        var optedIn by remember { mutableStateOf(defaults.boolForKey("analytics_opt_in")) }
        YouScreen(
            slots = YouSlots(
                mapsCard = { YourMapsCard(provinces, packs, onOpenPicker) },
                backupCard = { onImported -> BackupCard(backup, onImported) },
                radiusCard = {
                    var radius by remember { mutableStateOf(FogSettings.clearRadiusM) }
                    ClearRadiusCard(radius) {
                        val whole = FogSettings.normalize(it)
                        radius = whole
                        FogSettings.clearRadiusM = whole
                        defaults.setDouble(whole, forKey = "clear_radius_m")
                    }
                },
                usageCard = {
                    UsageCountsCard(
                        optedIn = optedIn,
                        onOptedInChange = {
                            optedIn = it
                            defaults.setBool(it, forKey = "analytics_opt_in")
                        },
                        versionName = versionName,
                    )
                },
                onFeedback = {
                    val mail = "mailto:$FEEDBACK_EMAIL?subject=" + com.mistysteps.app.util.percentEncode("Misty Steps feedback")
                    NSURL.URLWithString(mail)?.let { UIApplication.sharedApplication.openURL(it) }
                },
            ),
            versionName = versionName,
            onClose = onClose,
            onOpenAbout = onOpenAbout,
        )
    }
}

/**
 * The pill at the top of the map on iPhone: counts off the main thread and hands the text back on it. When a count fails
 * nothing is sent, so the pill keeps its last text.
 */
class PillSource(points: PointStore, sessions: SessionStore) {
    private val source = LocalStatsSource(points, sessions, lazy { bundledCityIndex() })
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var running = false
    private var lastKey: PillKey? = null

    /**
     * Recounts only when [version] (the cleared ground) or your cell changed since the last count, and never two at once. Call it
     * on the main thread; [onResult] is called on it too.
     */
    fun refresh(version: Long, lat: Double?, lon: Double?, onResult: (PillContent) -> Unit) {
        val key = PillRefresh.key(version, lat, lon)
        if (running || key == lastKey) return
        running = true
        scope.launch {
            val content = try {
                pillContent(source.compute(lat, lon))
            } catch (e: Exception) {
                null
            }
            withContext(Dispatchers.Main) {
                running = false
                if (content != null) {
                    lastKey = key
                    onResult(content)
                }
            }
        }
    }
}
