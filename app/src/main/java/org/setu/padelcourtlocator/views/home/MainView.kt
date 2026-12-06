package org.setu.padelcourtlocator.views.home

import org.setu.padelcourtlocator.R
import org.setu.padelcourtlocator.views.court.CourtView
import org.setu.padelcourtlocator.views.courtlist.CourtListView
import org.setu.padelcourtlocator.views.maplist.MapListView
import android.app.AlertDialog
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.Toast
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

        findViewById<Button>(R.id.backupCourtsButton)
            .setOnClickListener { presenter.doRequestBackup() }

        findViewById<Button>(R.id.restoreCourtsButton)
            .setOnClickListener { presenter.doRequestRestore() }

        findViewById<ImageButton>(R.id.themeToggleButton)
            .setOnClickListener { presenter.doToggleTheme(isDarkTheme()) }
        showThemeToggle()
    }

    override fun onResume() {
        super.onResume()

        showThemeToggle()
        presenter.doResume()
    }

    override fun onPause() {
        presenter.doPause()
        super.onPause()
    }

    private fun isDarkTheme(): Boolean {
        return resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    }

    private fun showThemeToggle() {
        val dark = isDarkTheme()
        findViewById<ImageButton>(R.id.themeToggleButton).apply {
            setImageResource(if (dark) R.drawable.ic_theme_sun else R.drawable.ic_theme_moon)
            contentDescription = getString(
                if (dark) R.string.switch_to_light_mode else R.string.switch_to_dark_mode
            )
            tooltipText = contentDescription
        }
    }

    fun showCloudBusy(message: String?) {
        val busy = message != null
        listOf(R.id.addCourtButton, R.id.viewCourtsButton, R.id.viewMapButton,
            R.id.backupCourtsButton, R.id.restoreCourtsButton).forEach { id ->
            findViewById<Button>(id).isEnabled = !busy
        }
        findViewById<ImageButton>(R.id.themeToggleButton).isEnabled = !busy
        findViewById<ProgressBar>(R.id.cloudProgress).visibility =
            if (busy) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.cloudStatusText).apply {
            text = message.orEmpty()
            visibility = if (busy) View.VISIBLE else View.GONE
        }
    }

    fun showBackupConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Back up courts?")
            .setMessage("Upload your saved courts and images. This replaces any previous cloud backup, including when you have no saved courts.")
            .setPositiveButton("Back up") { _, _ -> presenter.doBackupCourts() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showRestoreConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Restore courts?")
            .setMessage("Replace all local courts and their image references with your cloud backup? Unsaved-to-cloud changes will be lost.")
            .setPositiveButton("Restore") { _, _ -> presenter.doRestoreCourts() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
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
