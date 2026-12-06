package org.setu.padelcourtlocator.views.courtlist

import org.setu.padelcourtlocator.main.AppData
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class CourtListPresenter(private val view: CourtListView) {

    private var searchQuery = ""

    fun doLoadCourts() {
        val allCourts = AppData.courts.findAll()
        val filteredCourts = allCourts.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true)
        }

        view.showCourts(filteredCourts)

        val countMessage = if (searchQuery.isBlank()) {
            "Saved courts: ${allCourts.size}"
        } else {
            "Courts matching $searchQuery : ${filteredCourts.size} of ${allCourts.size} saved courts"
        }
        view.showCourtCount(countMessage)

        val emptyMessage = when {
            filteredCourts.isNotEmpty() -> null
            allCourts.isEmpty() -> "No courts saved."
            else -> "No courts saved matching $searchQuery"
        }
        view.showEmptyState(emptyMessage)
    }

    fun doSearch(query: String) {
        searchQuery = query
        doLoadCourts()
    }

    fun doSelectCourt(court: PadelCourt) {
        Timber.d("Opening court editor: id=%d", court.id)
        view.navigateToCourt(court.id)
    }

    fun doRequestDelete(court: PadelCourt) {
        Timber.d("Delete confirmation requested: id=%d", court.id)
        view.showDeleteConfirmation(court)
    }

    fun doDeleteCourt(id: Long) {
        val deleted = AppData.courts.delete(id)

        if (deleted) {
            Timber.i("Court deleted: id=%d", id)
        } else {
            Timber.w("Court deletion failed: id=%d", id)
        }

        doLoadCourts()
    }

    fun doCancelDelete(id: Long) {
        Timber.d("Court deletion cancelled: id=%d", id)
    }

    fun doBack() {
        view.closeScreen()
    }
}
