package org.setu.padelcourtlocator.views.home

import org.setu.padelcourtlocator.R
import org.setu.padelcourtlocator.views.court.CourtView
import org.setu.padelcourtlocator.views.courtlist.CourtListView
import org.setu.padelcourtlocator.views.maplist.MapListView
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import timber.log.Timber


class MainView : AppCompatActivity() {

    private lateinit var presenter: MainPresenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Timber.d("MainView created")

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val padding = (24 * resources.displayMetrics.density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            view.setPadding(
                bars.left + padding,
                bars.top + padding,
                bars.right + padding,
                bars.bottom + padding
            )
            insets
        }

        presenter = MainPresenter(this)

        findViewById<Button>(R.id.addCourtButton)
            .setOnClickListener {
                presenter.doAddCourt()
            }

        findViewById<Button>(R.id.viewCourtsButton)
            .setOnClickListener {
                presenter.doViewCourts()
            }

        findViewById<Button>(R.id.viewMapButton)
            .setOnClickListener {
                presenter.doViewMap()
            }

    }

    override fun onResume() {
        super.onResume()

        presenter.doRefreshCourtCount()
    }

    fun showCourtCount(count: Int) {
        findViewById<TextView>(R.id.courtCountText).text =
            "Courts added: $count"
    }
    fun navigateToAddCourt() {
        startActivity(Intent(this, CourtView::class.java))
    }

    fun navigateToCourtList() {
        startActivity(Intent(this, CourtListView::class.java))
    }

    fun navigateToMap() {
        startActivity(Intent(this, MapListView::class.java))
    }
}
