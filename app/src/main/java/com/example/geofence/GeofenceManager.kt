package com.example.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.Branch
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class GeofenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val geofencingClient = LocationServices.getGeofencingClient(appContext)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(appContext, GeofenceBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            appContext,
            2048,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun registerBranchGeofences(
        branches: List<Branch>,
        customerName: String,
        isArabic: Boolean
    ): Result<Int> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        val activeBranches = branches.filter { it.active }.take(20)
        if (activeBranches.isEmpty()) {
            return Result.success(0)
        }

        // Cache personalized proximity messages for receiver lookup
        val prefs = appContext.getSharedPreferences(
            GeofenceBroadcastReceiver.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().apply {
            activeBranches.forEach { branch ->
                val rawTemplate = if (isArabic) branch.proximityMessageAr else branch.proximityMessageEn
                val personalized = rawTemplate
                    .replace("[اسم العميل]", customerName)
                    .replace("[Customer]", customerName)
                putString(
                    "title_${branch.id}",
                    if (isArabic) "ركنة كافيه • ${branch.nameAr}" else "Roknah Cafe • ${branch.nameEn}"
                )
                putString("msg_${branch.id}", personalized)
            }
        }.apply()

        val geofences = activeBranches.map { branch ->
            Geofence.Builder()
                .setRequestId(branch.id)
                .setCircularRegion(
                    branch.latitude,
                    branch.longitude,
                    branch.radiusMeters.toFloat().coerceIn(100f, 5000f)
                )
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_DWELL)
                .setLoiteringDelay(15_000)
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        return suspendCancellableCoroutine { cont ->
            geofencingClient.addGeofences(request, geofencePendingIntent())
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(Result.success(geofences.size))
                }
                .addOnFailureListener { error ->
                    Log.w("GeofenceManager", "addGeofences fallback: ${error.message}")
                    if (cont.isActive) cont.resume(Result.failure(error))
                }
        }
    }

    fun unregisterAllGeofences() {
        geofencingClient.removeGeofences(geofencePendingIntent())
    }

    companion object {
        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
            val result = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, result)
            return result[0]
        }
    }
}
