
package com.example.googlemapsapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.annotations.MTCustomAnnotationViewClassic
import com.maptiler.maptilersdk.map.LngLat
import com.maptiler.maptilersdk.map.MTMapOptions
import com.maptiler.maptilersdk.map.MTMapViewClassic
import com.maptiler.maptilersdk.map.MTMapViewController
import com.maptiler.maptilersdk.map.MTMapViewDelegate
import com.maptiler.maptilersdk.map.options.MTCameraOptions
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.types.MTPoint

class MainActivity : AppCompatActivity() {

    private lateinit var mapView: MTMapViewClassic
    private lateinit var mapController: MTMapViewController

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private var mapIsReady = false
    private var currentLocation: LngLat? = null
    private var locationMarker: MTCustomAnnotationViewClassic? = null

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasLocationPermission()) {
                getCurrentLocation()
            } else {
                Toast.makeText(
                    this,
                    "Разрешение на геолокацию не предоставлено",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MTConfig.apiKey = BuildConfig.MAPTILER_API_KEY

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        mapController = MTMapViewController(this)
        mapView = findViewById(R.id.classicMapView)

        mapController.delegate = object : MTMapViewDelegate {

            override fun onMapViewInitialized() {
                runOnUiThread {
                    mapIsReady = true
                    showCurrentLocationOnMap()
                }
            }

            override fun onEventTriggered(
                event: com.maptiler.maptilersdk.events.MTEvent,
                data: com.maptiler.maptilersdk.map.types.MTData?
            ) {
            }
        }

        mapView.initialize(
            referenceStyle = MTMapReferenceStyle.STREETS,
            options = MTMapOptions(),
            controller = mapController
        )

        checkLocationPermission()
    }

    private fun checkLocationPermission() {
        if (hasLocationPermission()) {
            getCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    @SuppressLint("MissingPermission")
    private fun getCurrentLocation() {
        if (!hasLocationPermission()) return

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            CancellationTokenSource().token
        ).addOnSuccessListener { location ->

            if (location != null) {
                currentLocation = LngLat(
                    location.longitude,
                    location.latitude
                )

                showCurrentLocationOnMap()
            } else {
                fusedLocationClient.lastLocation.addOnSuccessListener { lastLocation ->
                    if (lastLocation != null) {
                        currentLocation = LngLat(
                            lastLocation.longitude,
                            lastLocation.latitude
                        )

                        showCurrentLocationOnMap()
                    } else {
                        Toast.makeText(
                            this,
                            "Не удалось определить местоположение",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun showCurrentLocationOnMap() {
        val location = currentLocation ?: return

        if (!mapIsReady) return

        mapController.easeTo(
            MTCameraOptions(
                center = location,
                zoom = 16.0
            )
        )

        locationMarker?.remove()

        val markerSize = dpToPx(28)

        val marker = MTCustomAnnotationViewClassic(
            context = this,
            widthPx = markerSize,
            heightPx = markerSize,
            initialCoordinates = location,
            initialOffset = MTPoint(0.0, 0.0)
        )

        val dot = FrameLayout(this)

        val dotBackground = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.rgb(25, 118, 210))
            setStroke(dpToPx(3), Color.WHITE)
        }

        dot.background = dotBackground

        marker.addView(
            dot,
            FrameLayout.LayoutParams(
                markerSize,
                markerSize,
                Gravity.CENTER
            )
        )

        marker.addTo(mapView, mapController)
        locationMarker = marker
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
