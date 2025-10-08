package com.example.murphiai.ui.theme.screen

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import com.example.murphiai.R
import com.example.murphiai.databinding.ActivityMapsBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import android.location.Geocoder
import java.util.Locale
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var placesClient: PlacesClient
    private lateinit var myLocationButton: FloatingActionButton

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            enableMyLocation()
        } else {
            // handle denial
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Places SDK
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, getString(R.string.your_api_key))
        }
        placesClient = Places.createClient(this)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)


        myLocationButton = findViewById(R.id.myLocationButton)
        myLocationButton.setOnClickListener {
            centerMapOnCurrentLocation()
        }

        setupAutocompleteTextViews()
    }

    private fun centerMapOnCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val currentLatLng = LatLng(location.latitude, location.longitude)
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f))
                }
            }
        }
    }

    private fun setupAutocompleteTextViews() {
        val fromView = binding.root.findViewById<AutoCompleteTextView>(R.id.from_location)
        val toView = binding.root.findViewById<AutoCompleteTextView>(R.id.to_location)

        // Adapter for suggestions
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line)
        fromView.setAdapter(adapter)
        toView.setAdapter(adapter)

        // When user types in "from"
        fromView.addTextChangedListener { editable ->
            val query = editable.toString()
            fetchPlacePredictions(query) { predictions ->
                val suggestionStrings = predictions.map { it.getFullText(null).toString() }
                adapter.clear()
                adapter.addAll(suggestionStrings)
                adapter.notifyDataSetChanged()
            }
        }

        // Similarly for "to"
        toView.addTextChangedListener { editable ->
            val query = editable.toString()
            fetchPlacePredictions(query) { predictions ->
                val suggestionStrings = predictions.map { it.getFullText(null).toString() }
                adapter.clear()
                adapter.addAll(suggestionStrings)
                adapter.notifyDataSetChanged()
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            enableMyLocation()
            moveMyLocationButton()

            // Add map click listener for marker and popup
            mMap.setOnMapClickListener { latLng ->
                mMap.clear()
                mMap.addMarker(MarkerOptions().position(latLng).title("Selected Location"))
                fetchAddressAndShowMarkerInfo(latLng)
            }
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun moveMyLocationButton() {
        // Find the location button view and reposition it
        val locationButton = (binding.root.findViewById<android.view.View>(Integer.parseInt("1"))?.parent as? android.view.View)?.findViewById<android.view.View>(Integer.parseInt("2"))

        locationButton?.let { button ->
            val layoutParams = button.layoutParams as? android.widget.RelativeLayout.LayoutParams
            layoutParams?.let { params ->
                // Align bottom and right with some margin
                params.addRule(android.widget.RelativeLayout.ALIGN_PARENT_TOP, 0) // Remove top align
                params.addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM, android.widget.RelativeLayout.TRUE)
                params.setMargins(0, 0, 30, 30)
                button.layoutParams = params
            }
        }
    }

    private fun enableMyLocation() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            mMap.isMyLocationEnabled = true

            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                if (location != null) {
                    val currentLatLng = LatLng(location.latitude, location.longitude)
                    mMap.addMarker(MarkerOptions().position(currentLatLng).title("You are here"))
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f))
                }
            }
            mMap.uiSettings.isMyLocationButtonEnabled = false
            centerMapOnCurrentLocation()
        }
    }

    private fun fetchPlacePredictions(
        query: String,
        onResults: (List<AutocompletePrediction>) -> Unit
    ) {
        if (query.isBlank()) {
            onResults(emptyList())
            return
        }

        val request = FindAutocompletePredictionsRequest.builder()
            .setQuery(query)
            // optionally set country, bounds, type filters etc.
            .build()

        placesClient.findAutocompletePredictions(request)
            .addOnSuccessListener { response ->
                onResults(response.autocompletePredictions)
            }
            .addOnFailureListener { exception ->
                Log.e("MapsActivity", "Autocomplete prediction fetch failed: ${exception.localizedMessage}")
                onResults(emptyList())
            }
    }

    private fun fetchAddressAndShowMarkerInfo(latLng: LatLng) {
        val geocoder = Geocoder(this, Locale.getDefault())

        try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            val address = if (addresses != null && addresses.isNotEmpty()) {
                addresses[0].getAddressLine(0) ?: "Unknown location"
            } else {
                "No address found"
            }

            // Clear old markers, add a new one with the address snippet, and show info window
            mMap.clear()
            val marker = mMap.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("Selected Location")
                    .snippet(address)
            )
            marker?.showInfoWindow()

        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback if geocoding fails:
            mMap.clear()
            val marker = mMap.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("Selected Location")
                    .snippet("Failed to get address")
            )
            marker?.showInfoWindow()
        }
    }


    private fun showLocationDetailsDialog(address: String, latLng: LatLng) {
        val message = "Address: $address\nLatitude: ${latLng.latitude}\nLongitude: ${latLng.longitude}"

        AlertDialog.Builder(this)
            .setTitle("Location Details")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}


