package org.setu.padelcourtlocator.views.mappicker

import org.setu.padelcourtlocator.main.AppData
import org.setu.padelcourtlocator.models.CourtLocation

class MapPickerPresenter(private val view: MapPickerView) {

    private var selectedLocation: CourtLocation? = null
    private var selectedTitle = "Selected court location"

    fun doInitialise(
        title: String?,
        latitude: Double?,
        longitude: Double?,
        zoom: Double?
    ) {
        selectedTitle = title?.takeIf { it.isNotBlank() }
            ?: "Selected court location"

        // Start at the saved location or SETU.
        val validLocation = latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

        val initialZoom = zoom
            ?.takeIf { it.isFinite() && it in 3.0..20.0 }
            ?: 18.0

        val start = if (validLocation) {
            CourtLocation(requireNotNull(latitude), requireNotNull(longitude), initialZoom)
        } else {
            CourtLocation(52.245954, -7.139539, initialZoom)
        }

        selectedLocation = start
        view.centreMap(start)
        view.showSelectedLocation(start, selectedTitle)
        doLoadCourts()
    }

    fun doLoadCourts() {
        val locatedCourts = AppData.courts.findAll().filter { court ->
            val lat = court.latitude
            val lon = court.longitude
            lat != null && lon != null &&
                lat.isFinite() && lon.isFinite() &&
                lat in -90.0..90.0 && lon in -180.0..180.0
        }
        view.showExistingMarkers(locatedCourts)
    }

    fun doSelectLocation(latitude: Double, longitude: Double) {
        val current = selectedLocation ?: return
        val updated = current.copy(latitude = latitude, longitude = longitude)
        selectedLocation = updated
        view.showSelectedLocation(updated, selectedTitle)
    }

    fun doConfirmLocation(zoom: Double) {
        val location = selectedLocation ?: return
        val result = location.copy(zoom = zoom)
        selectedLocation = result
        view.returnSelectedLocation(result)
    }
}
