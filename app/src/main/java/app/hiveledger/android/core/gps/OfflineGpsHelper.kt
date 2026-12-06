package app.hiveledger.android.core.gps

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

data class GpsFix(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double?,
    val accuracyMeters: Float,
    val capturedAt: Long
)

sealed class GpsCaptureState {
    data object Idle : GpsCaptureState()
    data class Acquiring(val bestFix: GpsFix? = null, val secondsElapsed: Int = 0) : GpsCaptureState()
    data class Locked(val fix: GpsFix) : GpsCaptureState()
    data class Error(val message: String, val fallbackFix: GpsFix? = null) : GpsCaptureState()
}

class OfflineGpsHelper(private val context: Context) {

    /**
     * Captures raw GNSS coordinates using native Android LocationManager (zero Google Play Services,
     * zero network dependency). Automatically locks once accuracy < 10m or terminates at 30 seconds.
     */
    @SuppressLint("MissingPermission")
    fun captureGpsFix(timeoutSeconds: Int = 30, targetAccuracyMeters: Float = 10f): Flow<GpsCaptureState> = callbackFlow {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            trySend(GpsCaptureState.Error("Location service unavailable on this device."))
            close()
            return@callbackFlow
        }

        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val networkEnabled = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

        if (!gpsEnabled && !networkEnabled) {
            trySend(GpsCaptureState.Error("GPS is turned off. Enable Location in device settings or enter coordinates manually."))
            close()
            return@callbackFlow
        }

        var bestFix: GpsFix? = null

        // Check recent last-known location as immediate seed while waiting for fresh satellite fix
        val lastGps = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        val lastNet = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        val freshestLast = listOfNotNull(lastGps, lastNet)
            .filter { System.currentTimeMillis() - it.time < 10 * 60 * 1000L }
            .minByOrNull { it.accuracy }
        if (freshestLast != null) {
            bestFix = freshestLast.toGpsFix()
        }

        trySend(GpsCaptureState.Acquiring(bestFix = bestFix, secondsElapsed = 0))

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val candidate = location.toGpsFix()
                val currentBest = bestFix
                if (currentBest == null || candidate.accuracyMeters <= currentBest.accuracyMeters) {
                    bestFix = candidate
                }
                if (candidate.accuracyMeters <= targetAccuracyMeters) {
                    trySend(GpsCaptureState.Locked(candidate))
                    close()
                } else {
                    trySend(GpsCaptureState.Acquiring(bestFix = bestFix))
                }
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            if (gpsEnabled) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
            if (networkEnabled) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1500L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        } catch (se: SecurityException) {
            trySend(GpsCaptureState.Error("Location permission denied."))
            close()
            return@callbackFlow
        } catch (e: Exception) {
            trySend(GpsCaptureState.Error("Could not start GPS: ${e.localizedMessage}"))
            close()
            return@callbackFlow
        }

        val timerJob = launch {
            for (sec in 1..timeoutSeconds) {
                delay(1000L)
                trySend(GpsCaptureState.Acquiring(bestFix = bestFix, secondsElapsed = sec))
            }
            val finalFix = bestFix
            if (finalFix != null) {
                trySend(GpsCaptureState.Locked(finalFix))
            } else {
                trySend(GpsCaptureState.Error("No satellite fix within ${timeoutSeconds}s. Move to open sky or enter coordinates manually."))
            }
            close()
        }

        awaitClose {
            timerJob.cancel()
            runCatching { lm.removeUpdates(listener) }
        }
    }

    private fun Location.toGpsFix(): GpsFix = GpsFix(
        latitude = latitude,
        longitude = longitude,
        altitudeMeters = if (hasAltitude()) altitude else null,
        accuracyMeters = if (hasAccuracy()) accuracy else 50f,
        capturedAt = System.currentTimeMillis()
    )
}
