package org.setu.padelcourtlocator

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class MapListActivity : AppCompatActivity() {

    private lateinit var mapView: MapView

    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgCourt: ImageView

    private lateinit var editButton: Button

    private var selectedCourt: PadelCourt? = null

    // Refresh the map after returning from editing
    private val editLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            loadMarkers()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_map_list)

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgCourt = findViewById(R.id.mapImageView)

        // Back to main menu
        findViewById<Button>(R.id.backToMainButton)
            .setOnClickListener {
                finish()
            }

        // Edit selected court
        editButton = findViewById(R.id.editSelectedButton)
        editButton.isEnabled = false

        editButton.setOnClickListener {

            val court = selectedCourt
                ?: return@setOnClickListener

            val intent = Intent(
                this,
                AddCourtActivity::class.java
            ).putExtra(
                AddCourtActivity.EXTRA_COURT_ID,
                court.id
            )

            editLauncher.launch(intent)
        }

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        // Show map attribution
        mapView.overlays.add(CopyrightOverlay(this))

        loadMarkers()
    }

    private fun loadMarkers() {

        // Remember the selected court before refreshing
        val selectedId = selectedCourt?.id

        // Remove old markers to prevent duplicates
        mapView.overlays.removeAll { it is Marker }

        val courts = AppData.courts.findAll()

        // Only display courts with valid coordinates
        val locatedCourts = courts.mapNotNull { court ->

            val lat = court.latitude
            val lon = court.longitude

            if (lat != null && lon != null &&
                lat.isFinite() && lon.isFinite() &&
                lat in -90.0..90.0 &&
                lon in -180.0..180.0) {

                court to GeoPoint(lat, lon)

            } else {
                null
            }
        }

        // Handle empty court lists or missing locations
        if (locatedCourts.isEmpty()) {

            selectedCourt = null
            editButton.isEnabled = false

            if (courts.isEmpty()) {
                txtTitle.text = "No courts found"
                txtDescription.text =
                    "Add a court from the main menu."
            } else {
                txtTitle.text = "No court locations found"
                txtDescription.text =
                    "Edit a court and choose its location."
            }

            imgCourt.setImageResource(
                android.R.drawable.ic_menu_gallery
            )

            // Default location: Waterford
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(
                GeoPoint(52.245954, -7.139539)
            )

            mapView.invalidate()

            Timber.i("MapListActivity: No court locations")
            return
        }

        // Add a marker for each saved court location
        locatedCourts.forEach { (court, position) ->

            val marker = Marker(mapView).apply {
                this.position = position
                title = court.name
                snippet = court.address

                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            marker.setOnMarkerClickListener { _, _ ->

                selectedCourt = court
                editButton.isEnabled = true

                displayCourt(court)

                Timber.d(
                    "Selected court on map: %s",
                    court.name
                )

                true
            }

            mapView.overlays.add(marker)
        }

        // Automatically zoom to saved court locations
        when (locatedCourts.size) {

            1 -> {
                // Centre on the only court
                mapView.controller.setZoom(15.0)
                mapView.controller.setCenter(
                    locatedCourts.first().second
                )
            }

            else -> {
                // Include all court markers on screen
                val points = locatedCourts.map { it.second }

                val boundingBox =
                    BoundingBox.fromGeoPoints(points)

                // Wait until the map layout is complete
                mapView.post {
                    val padding =
                        (48 * resources.displayMetrics.density)
                            .toInt()

                    mapView.zoomToBoundingBox(
                        boundingBox,
                        false,
                        padding
                    )
                }
            }
        }

        // Restore the selection after editing
        val updated = locatedCourts.firstOrNull {
            it.first.id == selectedId
        }?.first

        if (updated != null) {
            selectedCourt = updated
            editButton.isEnabled = true
            displayCourt(updated)
        } else {
            selectedCourt = null
            editButton.isEnabled = false

            txtTitle.text = "Select a court"
            txtDescription.text =
                "Tap a map marker to view court details."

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