package org.setu.padelcourtlocator

class MainPresenter(private val view: MainView) {

    fun doRefreshCourtCount() {
        val count = AppData.courts.findAll().size
        view.showCourtCount(count)
    }

    fun doAddCourt() {
        view.navigateToAddCourt()
    }

    fun doViewCourts() {
        view.navigateToCourtList()
    }

    fun doViewMap() {
        view.navigateToMap()
    }
}
