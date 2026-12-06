package org.setu.padelcourtlocator.views.maplist

import org.setu.padelcourtlocator.main.AppData
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class MapListPresenter(private val view: MapListView) {

    private var selectedCourt: PadelCourt? = null

    fun doLoadCourts() {
        val selectedId = selectedCourt?.id
        val courts = AppData.courts.findAll()

        val locatedCourts = courts.filter { court ->
            val lat = court.latitude
            val lon = court.longitude
            lat != null && lon != null &&
                lat.isFinite() && lon.isFinite() &&
                lat in -90.0..90.0 && lon in -180.0..180.0
        }

        view.showMarkers(locatedCourts)

        if (locatedCourts.isEmpty()) {
            selectedCourt = null
            view.setEditEnabled(false)

            if (courts.isEmpty()) {
                view.showEmptyState("No courts found", "Add a court from the main menu.")
            } else {
                view.showEmptyState(
                    "No court locations found",
                    "Edit a court and choose its location."
                )
            }

            // Default map centre: Waterford.
            view.centreMap(52.245954, -7.139539, 12.0)
            Timber.i("MapListView: No court locations")
            return
        }

        // The Presenter decides how many locations should be visible.
        if (locatedCourts.size == 1) {
            val court = locatedCourts.first()
            view.centreMap(requireNotNull(court.latitude), requireNotNull(court.longitude), 15.0)
        } else {
            view.zoomToCourts(locatedCourts)
        }

        // Restore the selection from the newly loaded data after editing.
        val updated = locatedCourts.firstOrNull { it.id == selectedId }
        selectedCourt = updated
        view.setEditEnabled(updated != null)

        if (updated != null) {
            view.showCourtDetails(updated)
        } else {
            view.showEmptyState("Select a court", "Tap a map marker to view court details.")
        }
    }

    fun doSelectCourt(court: PadelCourt) {
        selectedCourt = court
        view.setEditEnabled(true)
        view.showCourtDetails(court)
        Timber.d("Selected court on map: %s", court.name)
    }

    fun doEditSelectedCourt() {
        val court = selectedCourt ?: return
        view.navigateToCourt(court.id)
    }

    fun doRefreshCourts() {
        doLoadCourts()
    }

    fun doBack() {
        view.closeScreen()
    }
}
