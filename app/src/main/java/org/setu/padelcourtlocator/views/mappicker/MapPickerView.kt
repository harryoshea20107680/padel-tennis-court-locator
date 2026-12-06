package org.setu.padelcourtlocator.views.mappicker

import org.setu.padelcourtlocator.R
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.setu.padelcourtlocator.models.CourtLocation
import org.setu.padelcourtlocator.models.PadelCourt

class MapPickerView : AppCompatActivity() {

    private lateinit var map: MapView
    private lateinit var presenter: MapPickerPresenter
    private var marker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)

        presenter = MapPickerPresenter(this)

        presenter.doInitialise(
            intent.getStringExtra("title"),
            intent.getDoubleExtra("latitude", Double.NaN),
            intent.getDoubleExtra("longitude", Double.NaN),
            intent.getDoubleExtra("zoom", Double.NaN)
        )

        val receiver = object : MapEventsReceiver {

            override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                presenter.doSelectLocation(point.latitude, point.longitude)
                return true
            }

            override fun longPressHelper(point: GeoPoint): Boolean {
                presenter.doSelectLocation(point.latitude, point.longitude)
                return true
            }
        }

        map.overlays.add(MapEventsOverlay(receiver))

        findViewById<Button>(R.id.confirmLocationButton)
            .setOnClickListener {
                presenter.doConfirmLocation(map.zoomLevelDouble)
            }
    }

    fun centreMap(location: CourtLocation) {
        map.controller.setZoom(location.zoom)
        map.controller.setCenter(GeoPoint(location.latitude, location.longitude))
    }

    fun showSelectedLocation(location: CourtLocation, title: String) {
        val point = GeoPoint(location.latitude, location.longitude)

        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = androidx.core.content.ContextCompat.getDrawable(
                    this@MapPickerView,
                    android.R.drawable.ic_menu_mylocation
                )
            }
            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = title
        marker?.snippet = "GPS: ${point.latitude}, ${point.longitude}"
        map.invalidate()
    }

    fun showExistingMarkers(courts: List<PadelCourt>) {
        courts.forEach { court ->
            // The Presenter only supplies courts with valid coordinates.
            val lat = requireNotNull(court.latitude)
            val lon = requireNotNull(court.longitude)

            val existingMarker = Marker(map).apply {
                position = GeoPoint(lat, lon)
                title = court.name
                snippet = court.address
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(existingMarker)
        }
        map.invalidate()
    }

    fun returnSelectedLocation(location: CourtLocation) {
        val result = Intent()
            .putExtra("latitude", location.latitude)
            .putExtra("longitude", location.longitude)
            .putExtra("zoom", location.zoom)

        setResult(RESULT_OK, result)
        finish()
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        map.onPause()
        super.onPause()
    }
}
