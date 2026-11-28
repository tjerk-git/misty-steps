package com.mistysteps.app.ui

import android.content.Context
import android.location.Location
import android.widget.FrameLayout
import com.mistysteps.app.data.FogStore
import com.mistysteps.app.debug.BatteryLog
import com.mistysteps.app.data.FogSettings
import com.mistysteps.app.fog.FogView
import com.mistysteps.app.fog.OpeningClearing
import com.mistysteps.app.fog.PreviewSpot
import com.mistysteps.app.map.LatLon
import com.mistysteps.app.map.LocateRules
import com.mistysteps.app.eraser.EraserController
import com.mistysteps.app.eraser.FogErasedStore
import com.mistysteps.app.eraser.onTouch
import com.mistysteps.app.map.LocationFeed
import com.mistysteps.app.map.MarkersView
import com.mistysteps.app.map.MistyMap
import com.mistysteps.app.map.OffscreenPointer
import com.mistysteps.app.map.PointerPlacement
import com.mistysteps.app.map.TrailLayer
import com.mistysteps.app.maps.MapsGraph
import com.mistysteps.app.pin.Pin
import com.mistysteps.app.pin.PinRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Owns the map screen's map: the MapLibre map (drawing the downloaded province packs), your trail on it, the mist and
 * your pins and character above it, and where you are. The map screen talks only to this class.
 *
 * Camera: when the app opens it starts a little zoomed out on your character and glides after it as you walk
 * ("following"). Dragging the map with one finger stops following; the location button picks it up again.
 */
class MapController(context: Context) {
    private val feed = LocationFeed(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** False while a pin is being placed: the crosshair must never glide to a rough network position. */
    @Volatile var allowApprox = true

    // The camera looks at a recent GPS fix, else at a fresh network position (rough, but there at once), else the old fix.
    private val map = MistyMap(context, MapsGraph.packs) {
        val now = System.currentTimeMillis()
        LocateRules.pickTarget(currentFix(now), if (allowApprox) approxFix(now) else null, now)?.let { LatLon(it.lat, it.lon) }
    }
    private val fog = FogView(context, map.projection)
    private val markers = MarkersView(context, map.projection) { feed.fix.value }
    private val trail = TrailLayer()

    /** The magic eraser: its touch handling sits on the map; the screen decides when it is active and what it may do. */
    val eraser = EraserController(map.projection, FogErasedStore, context.resources.displayMetrics.density, map::setOneFingerGestures, System::currentTimeMillis)

    /** The map with the mist and the markers stacked on it. */
    val mapView = FrameLayout(context).apply {
        addView(map.mapView)
        addView(fog)
        addView(markers)
    }

    private var onPinTap: ((Pin) -> Unit)? = null
    private var onClearedLongPress: ((Double, Double) -> Unit)? = null
    private var onFogLongPress: (() -> Unit)? = null

    private var resumed = false
    private var covered = false

    private val density = context.resources.displayMetrics.density
    private val _pointer = MutableStateFlow<PointerPlacement?>(null)

    /** Where the pointer to your character sits on the screen edge, or null while it is hidden (you are in view, following, or have no fix). */
    val pointer: StateFlow<PointerPlacement?> = _pointer

    private var previewVisible = false
    private var previewShownAt = 0L

    /**
     * The opening clearing: a soft hole in the mist around you as soon as the app has a position, so nothing feels dead
     * before you start wandering. Only drawn, never stored. Hidden on cleared ground and once the walk has its first spot.
     */
    private fun updatePreview() {
        val now = System.currentTimeMillis()
        val here = LocateRules.usablePosition(currentFix(now), if (allowApprox) approxFix(now) else null, now)
        val show = here != null && OpeningClearing.accurateEnough(here.accuracy) && OpeningClearing.visible(
            hasPosition = true,
            recording = FogStore.session != null,
            sessionHasSpots = FogStore.sessionHasSpots,
            clearedHere = PinRules.isCleared(FogStore.index, here.lat, here.lon),
        )
        if (!show || here == null) {
            previewVisible = false
            fog.setPreview(null)
            return
        }
        if (!previewVisible) {
            previewVisible = true
            previewShownAt = android.os.SystemClock.uptimeMillis()
        }
        fog.setPreview(PreviewSpot(here.lat, here.lon, FogSettings.startRadiusM, previewShownAt))
    }

    private fun updatePointer() {
        val projection = map.projection
        val at = feed.fix.value?.let { projection.toScreen(it.lat, it.lon) }
        _pointer.value = OffscreenPointer.place(
            hasFix = at != null,
            targetX = at?.x ?: 0f,
            targetY = at?.y ?: 0f,
            width = projection.width.toFloat(),
            height = projection.height.toFloat(),
            following = map.isFollowing,
            insets = OffscreenPointer.insetsFor(density),
            hysteresis = OffscreenPointer.hysteresisFor(density),
            wasShown = _pointer.value != null,
        )
    }

    init {
        map.onCameraMove = { fog.moved(); markers.moved(); updatePointer() }
        scope.launch { feed.fix.collect { updatePointer(); updatePreview() } }
        scope.launch { FogStore.version.collect { updatePreview() } }
        // The network fix has no flow, and the freshness of a fix runs out by itself: look again every second.
        scope.launch { while (isActive) { delay(1_000); if (resumed && !covered) updatePreview() } }
        mapView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updatePointer() }
        map.addStyleListener { trail.install(it) }
        trail.watch(scope)
        map.onTouch = { eraser.onTouch(it) }
        map.onTap = { x, y -> if (eraser.active) true else markers.pinAt(x, y)?.let { onPinTap?.invoke(it); true } ?: false }
        map.onLongPress = { x, y ->
          if (eraser.active) true else {
            val at = map.projection.fromScreen(x, y)
            if (PinRules.isCleared(FogStore.index, at.lat, at.lon)) onClearedLongPress?.invoke(at.lat, at.lon) else onFogLongPress?.invoke()
            true
          }
        }
        map.onCreate(null)
    }

    fun resume(hasPermission: Boolean) {
        resumed = true
        map.onStart()
        map.onResume()
        updateDrift()
        if (hasPermission) enableLocation()
    }

    fun pause() {
        resumed = false
        map.onPause()
        map.onStop()
        feed.stop()
        updateDrift()
    }

    /** True while another screen hides the map, so the mist needn't keep animating. */
    fun setCovered(value: Boolean) {
        covered = value
        updateDrift()
    }

    private fun updateDrift() {
        val visible = resumed && !covered
        if (visible) {
            fog.startDrifting()
            markers.startTicking()
        } else {
            fog.stopDrifting()
            markers.stopTicking()
        }
        BatteryLog.setMapVisible(visible)
    }

    fun enableLocation() = feed.start()

    /** Where you are, or null before the first fix. */
    fun myLocation(): LatLon? = feed.fix.value?.let { LatLon(it.lat, it.lon) }

    /**
     * The newest fix, whatever its age: [com.mistysteps.app.map.LocateRules] decides whether it is fresh. Its age comes
     * from the monotonic clock (`elapsedRealtimeNanos`), so a phone clock that is off cannot make an old fix look fresh
     * or a fresh one look old; `time` is rebased onto [now], the phone clock the rules compare against.
     */
    fun currentFix(now: Long): com.mistysteps.app.map.Fix? {
        val fix = feed.fix.value ?: return null
        val platform = feed.lastLocation ?: return fix
        val ageMs = (android.os.SystemClock.elapsedRealtimeNanos() - platform.elapsedRealtimeNanos) / 1_000_000
        return fix.copy(time = now - ageMs)
    }

    /** The newest network fix, aged the same way as [currentFix]; null when the phone gave none. */
    fun approxFix(now: Long): com.mistysteps.app.map.Fix? {
        val loc = feed.lastApprox ?: return null
        val ageMs = (android.os.SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos) / 1_000_000
        return com.mistysteps.app.map.Fix(
            loc.latitude, loc.longitude, null, null,
            if (loc.hasAccuracy()) loc.accuracy else null,
            now - ageMs,
        )
    }

    /** The newest platform fix, with its timestamps. */
    fun lastFix(): Location? = feed.lastLocation

    /** Returns false if there's no fix yet. */
    fun flyToMe(): Boolean = map.flyToMe()

    /** Looks at a place on the map; stops following you. */
    fun flyTo(lat: Double, lon: Double, zoom: Double = 16.0) = map.flyTo(lat, lon, zoom)

    /** The spot under the middle of the screen, where a pin goes in "place a pin" mode. */
    fun centerLatLon(): LatLon = map.projection.fromScreen(mapView.width / 2f, mapView.height / 2f)

    /** Redraws what sits above the map (the mist, pins) after the pins or the cleared ground changed. */
    fun refresh() {
        fog.moved()
        markers.moved()
    }

    /** What happens when you tap a pin, or long-press on cleared ground or in the fog. */
    fun setPinCallbacks(onTap: (Pin) -> Unit, onCleared: (Double, Double) -> Unit, onFog: () -> Unit) {
        onPinTap = onTap
        onClearedLongPress = onCleared
        onFogLongPress = onFog
    }

    fun destroy() {
        markers.stopTicking()
        fog.release()
        map.onDestroy()
        scope.cancel()
    }
}
