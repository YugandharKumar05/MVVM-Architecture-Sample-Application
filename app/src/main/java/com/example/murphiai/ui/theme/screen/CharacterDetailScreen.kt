//package com.example.murphiai.ui.theme.screen
//
//import android.Manifest
//import android.app.Activity
//import android.content.Context
//import android.content.IntentSender
//import android.content.pm.PackageManager
//import android.util.Log
//import androidx.activity.compose.rememberLauncherForActivityResult
//import androidx.activity.result.IntentSenderRequest
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.unit.dp
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import com.google.android.gms.common.api.ResolvableApiException
//import com.google.android.gms.location.*
//
//@Composable
//fun CharacterDetailScreen(characterId: Int) {
//    val context = LocalContext.current
//    val activity = context as? Activity
//
//    var coordinates by remember { mutableStateOf<String?>(null) }
//    var loading by remember { mutableStateOf(false) }
//
//    // Launcher to enable location settings if GPS is off
//    val resolutionLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.StartIntentSenderForResult()
//    ) { result ->
//        if (result.resultCode == Activity.RESULT_OK) {
//            getLastKnownLocation(context, onStart = { loading = true }) { lat, lon ->
//                coordinates = "Lat: $lat, Lon: $lon"
//                loading = false
//            }
//        } else {
//            loading = false
//        }
//    }
//
//    // Permission launcher
//    val permissionLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.RequestMultiplePermissions()
//    ) { permissions ->
//        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
//        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
//
//        if (fineGranted || coarseGranted) {
//            checkLocationSettingsAndFetch(
//                context,
//                resolutionLauncher,
//                onStart = { loading = true }
//            ) { lat, lon ->
//                coordinates = "Lat: $lat, Lon: $lon"
//                loading = false
//            }
//        } else {
//            loading = false
//        }
//    }
//
//    fun checkPermissionsAndFetchLocation() {
//        loading = true
//        val fineGranted = ContextCompat.checkSelfPermission(
//            context, Manifest.permission.ACCESS_FINE_LOCATION
//        ) == PackageManager.PERMISSION_GRANTED
//        val coarseGranted = ContextCompat.checkSelfPermission(
//            context, Manifest.permission.ACCESS_COARSE_LOCATION
//        ) == PackageManager.PERMISSION_GRANTED
//
//        if (fineGranted || coarseGranted) {
//            checkLocationSettingsAndFetch(
//                context,
//                resolutionLauncher,
//                onStart = { loading = true }
//            ) { lat, lon ->
//                coordinates = "Lat: $lat, Lon: $lon"
//                loading = false
//            }
//        } else {
//            permissionLauncher.launch(
//                arrayOf(
//                    Manifest.permission.ACCESS_FINE_LOCATION,
//                    Manifest.permission.ACCESS_COARSE_LOCATION
//                )
//            )
//        }
//    }
//
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .padding(16.dp),
//        contentAlignment = Alignment.Center
//    ) {
//        Column(horizontalAlignment = Alignment.CenterHorizontally) {
//            Text(
//                text = "Character ID: $characterId",
//                style = MaterialTheme.typography.headlineMedium
//            )
//
//            Spacer(modifier = Modifier.height(16.dp))
//
//            coordinates?.let {
//                Text("Current Location:\n$it")
//            }
//
//            Spacer(modifier = Modifier.height(24.dp))
//
//            if (loading) {
//                CircularProgressIndicator()
//            } else {
//                Button(onClick = {
//                    checkPermissionsAndFetchLocation()
//                }) {
//                    Text("Get Current Location")
//                }
//            }
//        }
//    }
//}
//
//fun checkLocationSettingsAndFetch(
//    context: Context,
//    resolutionLauncher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>,
//    onStart: () -> Unit = {},
//    onLocationReady: (Double, Double) -> Unit
//) {
//    onStart()
//
//    val locationRequest = LocationRequest.create()
//        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
//
//    val builder = LocationSettingsRequest.Builder()
//        .addLocationRequest(locationRequest)
//        .setAlwaysShow(true)
//
//    val client = LocationServices.getSettingsClient(context)
//    val task = client.checkLocationSettings(builder.build())
//
//    task.addOnSuccessListener {
//        getLastKnownLocation(context, onStart = {}, onLocationReady = onLocationReady)
//    }
//
//    task.addOnFailureListener { e ->
//        if (e is ResolvableApiException) {
//            try {
//                val intentSenderRequest = IntentSenderRequest.Builder(e.resolution).build()
//                resolutionLauncher.launch(intentSenderRequest)
//            } catch (sendEx: IntentSender.SendIntentException) {
//                sendEx.printStackTrace()
//            }
//        } else {
//            Log.e("Location", "Location settings check failed", e)
//        }
//    }
//}
//
//fun getLastKnownLocation(
//    context: Context,
//    onStart: () -> Unit = {},
//    onLocationReady: (Double, Double) -> Unit
//) {
//    onStart()
//
//    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
//
//    if (
//        ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
//        != PackageManager.PERMISSION_GRANTED
//    ) {
//        return
//    }
//
//    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
//        if (location != null) {
//            onLocationReady(location.latitude, location.longitude)
//        } else {
//            // No cached location, request a new update
//            val locationRequest = LocationRequest.create().apply {
//                priority = Priority.PRIORITY_HIGH_ACCURACY
//                interval = 0
//                numUpdates = 1 // We only want one update
//            }
//
//            fusedLocationClient.requestLocationUpdates(
//                locationRequest,
//                object : LocationCallback() {
//                    override fun onLocationResult(locationResult: LocationResult) {
//                        val freshLocation = locationResult.lastLocation
//                        if (freshLocation != null) {
//                            onLocationReady(freshLocation.latitude, freshLocation.longitude)
//                        } else {
//                            Log.w("Location", "Still unable to get location.")
//                        }
//                        fusedLocationClient.removeLocationUpdates(this)
//                    }
//                },
//                null
//            )
//        }
//    }
//}


/////////////////////////////////////////////////////////////////////

//package com.example.murphiai.ui.theme.screen
//
//import android.content.Intent
//import android.net.Uri
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.unit.dp
//
//@Composable
//fun CharacterDetailScreen(characterId: Int) {
//    val context = LocalContext.current
//
//    Column(
//        modifier = Modifier
//            .fillMaxSize()
//            .padding(16.dp),
//        verticalArrangement = Arrangement.Top,
//        horizontalAlignment = Alignment.CenterHorizontally
//    ) {
//        Text(
//            text = "Character ID: $characterId",
//            style = MaterialTheme.typography.headlineMedium
//        )
//
//        Spacer(modifier = Modifier.height(24.dp))
//
//        Button(onClick = {
//            // Create an intent to open Google Maps app
//            val gmmIntentUri = Uri.parse("geo:0,0?q=") // Just open maps with no location (you can customize)
//            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
//            mapIntent.setPackage("com.google.android.apps.maps")
//
//            // Verify the intent resolves and then start activity
//            if (mapIntent.resolveActivity(context.packageManager) != null) {
//                context.startActivity(mapIntent)
//            } else {
//                // Optionally, handle when Google Maps is not installed
//                // For example, open in browser:
//                val browserUri = Uri.parse("https://maps.google.com")
//                val browserIntent = Intent(Intent.ACTION_VIEW, browserUri)
//                context.startActivity(browserIntent)
//            }
//        }) {
//            Text("Maps")
//        }
//    }
//}

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.murphiai.ui.theme.screen.MapsActivity
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority

@Composable
fun CharacterDetailScreen(characterId: Int) {
    val context = LocalContext.current
    val activity = context as? Activity

    // Launcher for the dialog that enables location settings
    val resolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // Location is enabled now, navigate to MapsActivity
            context.startActivity(Intent(context, MapsActivity::class.java))
        }
        // else: user declined enabling location, do nothing or show message
    }

    fun checkLocationSettingsAndNavigate() {
        val locationRequest = LocationRequest.create().apply {
            priority = Priority.PRIORITY_HIGH_ACCURACY
        }

        val builder = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .setAlwaysShow(true)

        val client = LocationServices.getSettingsClient(context)
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener {
            // Location is already enabled, go to MapsActivity
            context.startActivity(Intent(context, MapsActivity::class.java))
        }

        task.addOnFailureListener { exception ->
            if (exception is ResolvableApiException && activity != null) {
                try {
                    val intentSenderRequest = IntentSenderRequest.Builder(exception.resolution).build()
                    resolutionLauncher.launch(intentSenderRequest)
                } catch (sendEx: Exception) {
                    sendEx.printStackTrace()
                }
            } else {
                // Location settings are not satisfied and cannot be resolved here.
                // Optionally, show a message or handle gracefully.
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Character ID: $characterId",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            checkLocationSettingsAndNavigate()
        }) {
            Text("Maps")
        }
    }
}
