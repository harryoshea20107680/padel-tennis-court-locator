package org.setu.padelcourtlocator

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class MapListActivity : AppCompatActivity() {

    private lateinit var mapView: MapView

    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgCourt: ImageView

    private var selectedCourt: PadelCourt? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set the osmdroid user agent
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_map_list)

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgCourt = findViewById(R.id.mapImageView)

        // Editing will be implemented in a later step
        findViewById<Button>(R.id.editSelectedButton)
            .isEnabled = false

        // Return to main menu
        findViewById<Button>(R.id.backToMainButton)
            .setOnClickListener {
                finish()
            }

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        // Display OpenStreetMap attribution
        mapView.overlays.add(CopyrightOverlay(this))

        // Load saved court markers
        loadMarkers()
    }

    private fun loadMarkers() {

        val courts = AppData.courts.findAll()

        var firstPoint: GeoPoint? = null

        courts.forEach { court ->

            val lat = court.latitude
            val lon = court.longitude

            // Skip courts without valid coordinates
            if (lat == null || lon == null ||
                !lat.isFinite() || !lon.isFinite() ||
                lat !in -90.0..90.0 ||
                lon !in -180.0..180.0) {
                return@forEach
            }

            val position = GeoPoint(lat, lon)

            // Remember first valid court location
            if (firstPoint == null) {
                firstPoint = position
            }

            val marker = Marker(mapView).apply {
                this.position = position
                title = court.name
                snippet = court.address

                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            // Handle marker selection
            marker.setOnMarkerClickListener { _, _ ->

                selectedCourt = court

                // Update selected court information
                displayCourt(court)

                Timber.d(
                    "Selected court on map: %s",
                    court.name
                )

                true
            }

            mapView.overlays.add(marker)
        }

        // Centre on first court or default to Waterford
        mapView.controller.setZoom(12.0)

        if (firstPoint != null) {
            mapView.controller.setCenter(firstPoint)
        } else {
            mapView.controller.setCenter(
                GeoPoint(52.245954, -7.139539)
            )

            txtTitle.text = "No court locations found"
            txtDescription.text =
                "Add a court with a location to see it on the map."

            imgCourt.setImageResource(
                android.R.drawable.ic_menu_gallery
            )
        }

        mapView.invalidate()
    }

    private fun displayCourt(court: PadelCourt) {

        txtTitle.text = court.name

        txtDescription.text = court.address

        val imageUri = court.imageUri

        if (!imageUri.isNullOrBlank()) {
            imgCourt.setImageURI(Uri.parse(imageUri))
        } else {
            imgCourt.setImageResource(
                android.R.drawable.ic_menu_gallery
            )
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        mapView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }
}
