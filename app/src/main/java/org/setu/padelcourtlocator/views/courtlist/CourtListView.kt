package org.setu.padelcourtlocator.views.courtlist

import org.setu.padelcourtlocator.R
import org.setu.padelcourtlocator.views.court.CourtView
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.setu.padelcourtlocator.models.PadelCourt
import androidx.appcompat.widget.SearchView

class CourtListView : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: PadelCourtAdapter
    private lateinit var emptyText: TextView
    private lateinit var countText: TextView
    private lateinit var presenter: CourtListPresenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_view_courts)

        // Handle system bars
        val root = findViewById<View>(R.id.viewCourtsRoot)

        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                left + bars.left,
                top + bars.top,
                right + bars.right,
                bottom + bars.bottom
            )

            insets
        }

        recyclerView = findViewById(R.id.courtsRecyclerView)
        emptyText = findViewById(R.id.emptyCourtsText)
        countText = findViewById(R.id.courtsCountText)

        presenter = CourtListPresenter(this)

        // Configure adapter with listener
        adapter = PadelCourtAdapter(
            courts = emptyList(),

            listener = object : OnCourtListener {

                override fun onCourtClick(court: PadelCourt) {
                    presenter.doSelectCourt(court)
                }

                override fun onCourtLongClick(
                    court: PadelCourt
                ): Boolean {
                    presenter.doRequestDelete(court)
                    return true
                }
            }
        )

        recyclerView.layoutManager =
            LinearLayoutManager(this)

        recyclerView.adapter = adapter

        val searchView =
            findViewById<SearchView>(R.id.searchCourtsView)

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(query: String?): Boolean {
                    presenter.doSearch(query.orEmpty())
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    presenter.doSearch(newText.orEmpty())
                    return true
                }
            }
        )


        findViewById<Button>(R.id.backToMenuButton)
            .setOnClickListener {
                presenter.doBack()
            }
    }

    override fun onResume() {
        super.onResume()

        if (::presenter.isInitialized) {
            presenter.doLoadCourts()
        }
    }

    fun showCourts(courts: List<PadelCourt>) {
        adapter.updateCourts(courts)
    }

    fun showCourtCount(message: String) {
        countText.text = message
    }

    fun showEmptyState(message: String?) {
        if (message != null) {
            emptyText.text = message
            emptyText.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    fun navigateToCourt(id: Long) {
        val intent = Intent(this, CourtView::class.java)
            .putExtra(CourtView.EXTRA_COURT_ID, id)

        startActivity(intent)
    }

    fun showDeleteConfirmation(court: PadelCourt) {
        AlertDialog.Builder(this)
            .setTitle("Delete Court")
            .setMessage("Are you sure you want to delete '${court.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                presenter.doDeleteCourt(court.id)
            }
            .setNegativeButton("Cancel") { _, _ ->
                presenter.doCancelDelete(court.id)
            }
            .show()
    }

    fun closeScreen() {
        finish()
    }
}
