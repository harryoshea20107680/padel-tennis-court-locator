package org.setu.padelcourtlocator.views.home

import org.setu.padelcourtlocator.main.AppData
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
