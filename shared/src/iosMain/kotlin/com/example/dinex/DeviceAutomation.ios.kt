@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.dinex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.cinterop.useContents
import platform.AVFAudio.AVAudioApplication
import platform.AVFAudio.AVAudioApplicationRecordPermissionDenied
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryRecord
import platform.AVFAudio.AVAudioSessionModeMeasurement
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.CoreLocation.CLGeocoder
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.CLPlacemark
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyNearestTenMeters
import platform.Foundation.NSError
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.timeIntervalSinceDate
import platform.Foundation.timeIntervalSinceNow
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.NSObject
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

@Composable
actual fun rememberDeviceAutomation(): DeviceAutomation {
    val automation = remember { IosDeviceAutomation() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(automation, lifecycleOwner) {
        DinexLocationProvider.current = { automation.currentLocation() }
        // El GPS solo se sigue mientras Dinex está en pantalla, igual que en Android.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> automation.startFollowingLocation()
                Lifecycle.Event.ON_PAUSE -> automation.stopFollowingLocation()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        automation.startFollowingLocation()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            automation.stopFollowingLocation()
            DinexLocationProvider.current = null
            automation.stopVoice()
        }
    }
    return automation
}

/** Voz (Speech de Apple) y ubicación (Core Location) para iPhone. Las alertas del banco no existen en iOS. */
private class IosDeviceAutomation : DeviceAutomation {
    private val voice = IosVoice()
    private val location = IosLocation()

    override val voiceAvailable: Boolean get() = voice.available
    override val microphoneAvailable: Boolean
        get() = AVAudioApplication.sharedInstance.recordPermission == AVAudioApplicationRecordPermissionGranted
    // Apple no deja que una app lea las notificaciones de otras apps.
    override val notificationReaderAvailable: Boolean = false
    override val notificationReaderSupported: Boolean = false
    override val supportsLocation: Boolean = true
    override val locationAvailable: Boolean get() = location.available

    override fun startVoice(onResult: (String) -> Unit, onError: (String) -> Unit) = voice.start(onResult, onError)
    override fun stopVoice() = voice.stop()
    override fun requestMicrophonePermission() {
        AVAudioApplication.requestRecordPermissionWithCompletionHandler { _ -> }
    }

    override fun openNotificationSettings() = Unit
    override fun openAppDetailsSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    override fun requestLocationPermission() = location.requestPermission()
    override fun setLocationEnabled(enabled: Boolean) {
        location.switchOn = enabled
        when {
            !enabled -> location.stop(forget = true)
            location.permissionGranted -> location.start()
            location.permissionUndecided -> location.requestPermission()
            // Si antes se negó, iOS ya no vuelve a preguntar: se abren los ajustes de Dinex.
            else -> openAppDetailsSettings()
        }
    }

    override fun drainNotifications(): List<CapturedTransaction> = emptyList()
    override fun currentLocationLabel(): String? =
        if (!location.available) null else location.label().ifBlank { "Ubicación GPS disponible" }
    override fun currentLocation(): DinexLocation? = location.current()
    override fun clearAccountData() = location.stop(forget = true)

    fun startFollowingLocation() { if (location.available) location.start() }
    fun stopFollowingLocation() = location.stop(forget = false)
}

/** Ubicación mientras se usa la app, con el nombre de la calle para el mapa de gastos. */
private class IosLocation {
    private val manager = CLLocationManager()
    private val delegate = LocationDelegate(this)
    private val geocoder = CLGeocoder()
    private val preferences = NSUserDefaults.standardUserDefaults
    private var following = false
    private var latest: CLLocation? = null
    private var placeLabel: Pair<CLLocation, String>? = null
    private var geocoding: CLLocation? = null

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyNearestTenMeters
        manager.distanceFilter = 5.0
    }

    /** Interruptor de Dinex: se puede apagar sin quitar el permiso de iOS. */
    var switchOn: Boolean
        get() = preferences.objectForKey(LOCATION_KEY) == null || preferences.boolForKey(LOCATION_KEY)
        set(value) = preferences.setBool(value, forKey = LOCATION_KEY)

    val permissionGranted: Boolean
        get() = manager.authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
            manager.authorizationStatus == kCLAuthorizationStatusAuthorizedAlways
    val permissionUndecided: Boolean get() = manager.authorizationStatus == kCLAuthorizationStatusNotDetermined
    val available: Boolean get() = permissionGranted && switchOn

    fun requestPermission() = manager.requestWhenInUseAuthorization()

    fun start() {
        if (!available || following) return
        following = true
        manager.startUpdatingLocation()
    }

    fun stop(forget: Boolean) {
        if (following) manager.stopUpdatingLocation()
        following = false
        if (forget) { latest = null; placeLabel = null }
    }

    fun permissionChanged() {
        if (available) start() else stop(forget = false)
        // Avisa a la pantalla para que el interruptor muestre el estado nuevo.
        DinexNotificationPermission.refresh()
    }

    fun received(location: CLLocation) {
        val previous = latest
        val newer = previous == null || location.timestamp.timeIntervalSinceDate(previous.timestamp) > 120.0
        if (newer || location.horizontalAccuracy <= previous!!.horizontalAccuracy) latest = location
        latest?.let(::resolveLabel)
    }

    /** Última posición de los últimos 30 minutos; nunca guarda una ciudad vieja. */
    private fun fresh(): CLLocation? {
        if (!available) return null
        val best = latest ?: manager.location ?: return null
        return best.takeIf { -it.timestamp.timeIntervalSinceNow < 30 * 60 && it.horizontalAccuracy >= 0 }
    }

    fun current(): DinexLocation? {
        val location = fresh() ?: return null
        return location.coordinate.useContents { DinexLocation(latitude, longitude, labelFor(location)) }
    }

    fun label(): String = fresh()?.let(::labelFor).orEmpty()

    private fun labelFor(location: CLLocation): String {
        val known = placeLabel
        if (known != null && known.first.distanceFromLocation(location) <= SAME_PLACE_METERS) return known.second
        resolveLabel(location)
        return ""
    }

    /** El nombre de la calle se busca aparte; guardar un gasto nunca espera por él. */
    private fun resolveLabel(location: CLLocation) {
        val known = placeLabel
        if (known != null && known.first.distanceFromLocation(location) <= SAME_PLACE_METERS) return
        val pending = geocoding
        if (pending != null && pending.distanceFromLocation(location) <= SAME_PLACE_METERS) return
        geocoding = location
        geocoder.reverseGeocodeLocation(location, preferredLocale = NSLocale(localeIdentifier = "es_PE")) { places, _ ->
            onMain {
                geocoding = null
                val place = places?.firstOrNull() as? CLPlacemark ?: return@onMain
                val street = place.thoroughfare?.let { listOfNotNull(it, place.subThoroughfare).joinToString(" ") }
                val text = listOfNotNull(street, place.subLocality, place.locality)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")
                    .ifBlank { place.name.orEmpty() }
                if (text.isNotBlank()) placeLabel = location to text
            }
        }
    }

    private companion object {
        const val LOCATION_KEY = "dinex_location_on"
        const val SAME_PLACE_METERS = 30.0
    }
}

private class LocationDelegate(private val owner: IosLocation) : NSObject(), CLLocationManagerDelegateProtocol {
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = owner.permissionChanged()

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        (didUpdateLocations.lastOrNull() as? CLLocation)?.let(owner::received)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) = Unit
}

internal fun onMain(block: () -> Unit) = dispatch_async(dispatch_get_main_queue(), block)

internal fun afterMillis(millis: Long, block: () -> Unit) =
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW, millis * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue(), block)
