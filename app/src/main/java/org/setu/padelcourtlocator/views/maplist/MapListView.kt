package org.setu.padelcourtlocator.views.maplist

import org.setu.padelcourtlocator.R
import org.setu.padelcourtlocator.views.court.CourtView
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

class MapListView : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var presenter: MapListPresenter
    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgCourt: ImageView
    private lateinit var editButton: Button

    // Refresh on return from the editor, including cancellation.
    private val editLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            presenter.doRefreshCourts()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_list)

        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgCourt = findViewById(R.id.mapImageView)
        editButton = findViewById(R.id.editSelectedButton)
        editButton.isEnabled = false

        // Configure OpenStreetMap and display attribution.
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.overlays.add(CopyrightOverlay(this))

        presenter = MapListPresenter(this)

        findViewById<Button>(R.id.backToMainButton)
            .setOnClickListener {
                presenter.doBack()
            }

        editButton.setOnClickListener {
            presenter.doEditSelectedCourt()
        }

        presenter.doLoadCourts()
    }

    fun showMarkers(courts: List<PadelCourt>) {
        // Remove old markers to prevent duplicates after editing.
        mapView.overlays.removeAll { it is Marker }

        courts.forEach { court ->
            val marker = Marker(mapView).apply {
                position = GeoPoint(requireNotNull(court.latitude), requireNotNull(court.longitude))
                title = court.name
                snippet = court.address
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }

            marker.setOnMarkerClickListener { _, _ ->
                presenter.doSelectCourt(court)
                true
            }

            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    fun centreMap(latitude: Double, longitude: Double, zoom: Double) {
        mapView.controller.setZoom(zoom)
        mapView.controller.setCenter(GeoPoint(latitude, longitude))
        mapView.invalidate()
    }

    fun zoomToCourts(courts: List<PadelCourt>) {
        val points = courts.map { court ->
            GeoPoint(requireNotNull(court.latitude), requireNotNull(court.longitude))
        }
        val boundingBox = BoundingBox.fromGeoPoints(points)

        // Wait until the map layout is complete.
        mapView.post {
            val padding = (48 * resources.displayMetrics.density).toInt()
            mapView.zoomToBoundingBox(boundingBox, false, padding)
        }
        mapView.invalidate()
    }

    fun showCourtDetails(court: PadelCourt) {
        txtTitle.text = court.name
        txtDescription.text = court.address

        val imageUri = court.imageUri
        if (!imageUri.isNullOrBlank()) {
            imgCourt.setImageURI(Uri.parse(imageUri))
        } else {
            imgCourt.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    fun showEmptyState(title: String, description: String) {
        txtTitle.text = title
        txtDescription.text = description
        imgCourt.setImageResource(android.R.drawable.ic_menu_gallery)
    }

    fun setEditEnabled(enabled: Boolean) {
        editButton.isEnabled = enabled
    }

    fun navigateToCourt(id: Long) {
        val intent = Intent(this, CourtView::class.java)
            .putExtra(CourtView.EXTRA_COURT_ID, id)
        editLauncher.launch(intent)
    }

    fun closeScreen() {
        finish()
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
