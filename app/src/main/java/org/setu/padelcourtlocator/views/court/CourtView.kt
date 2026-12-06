package org.setu.padelcourtlocator.views.court

import org.setu.padelcourtlocator.R
import org.setu.padelcourtlocator.views.mappicker.MapPickerView
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import android.widget.ImageView
import android.view.View
import android.net.Uri
import android.content.Intent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class CourtView : AppCompatActivity() {

    companion object {
        const val EXTRA_COURT_ID = "court_id"
    }

    private lateinit var presenter: CourtPresenter

    private lateinit var nameInput: EditText
    private lateinit var addressInput: EditText
    private lateinit var websiteInput: EditText
    private lateinit var courtCountPicker: NumberPicker
    private lateinit var indoorInput: CheckBox
    private lateinit var imagePreview: ImageView
    private lateinit var latitudeInput: EditText
    private lateinit var longitudeInput: EditText

    private val imagePicker =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }

                presenter.doImageSelected(uri.toString())
            }
        }

    private val mapPicker =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val data = result.data
                    ?: return@registerForActivityResult

                if (data.hasExtra("latitude") &&
                    data.hasExtra("longitude")
                ) {
                    val latitude = data.getDoubleExtra("latitude", 0.0)
                    val longitude = data.getDoubleExtra("longitude", 0.0)
                    val zoom = data.getDoubleExtra("zoom", 18.0)

                    presenter.doLocationSelected(latitude, longitude, zoom)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_court)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.addCourtRoot)
        ) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                bars.left, bars.top,
                bars.right, bars.bottom
            )
            insets
        }

        // Initialise UI controls
        nameInput = findViewById(R.id.courtNameInput)
        addressInput = findViewById(R.id.courtAddressInput)
        websiteInput = findViewById(R.id.courtWebsiteInput)
        courtCountPicker = findViewById(R.id.courtCountPicker)
        courtCountPicker.minValue = 1
        courtCountPicker.maxValue = 10
        courtCountPicker.value = 1
        indoorInput = findViewById(R.id.indoorCheckBox)
        imagePreview = findViewById(R.id.courtImagePreview)
        latitudeInput = findViewById(R.id.courtLatitudeInput)
        longitudeInput = findViewById(R.id.courtLongitudeInput)

        // Initialise Presenter after the controls are ready
        presenter = CourtPresenter(this)

        if (intent.hasExtra(EXTRA_COURT_ID)) {
            val courtId = intent.getLongExtra(EXTRA_COURT_ID, -1L)
            presenter.doLoadCourt(courtId)
        }

        // Delegate user actions to the Presenter
        findViewById<Button>(R.id.imagePickButton)
            .setOnClickListener {
                presenter.doSelectImage()
            }

        findViewById<Button>(R.id.chooseLocationButton)
            .setOnClickListener {
                presenter.doSetLocation(
                    nameInput.text.toString(),
                    latitudeInput.text.toString(),
                    longitudeInput.text.toString()
                )
            }

        findViewById<Button>(R.id.saveCourtButton)
            .setOnClickListener {
                presenter.doAddOrSave(
                    nameInput.text.toString(),
                    addressInput.text.toString(),
                    websiteInput.text.toString(),
                    courtCountPicker.value,
                    indoorInput.isChecked,
                    latitudeInput.text.toString(),
                    longitudeInput.text.toString()
                )
            }

        findViewById<Button>(R.id.cancelCourtButton)
            .setOnClickListener {
                presenter.doCancel()
            }
    }

    fun showCourt(court: PadelCourt) {
        findViewById<TextView>(R.id.courtFormTitle)
            .text = "Edit Court"

        nameInput.setText(court.name)
        addressInput.setText(court.address)
        websiteInput.setText(court.website.orEmpty())
        courtCountPicker.value = court.courtCount
        indoorInput.isChecked = court.isIndoor
        latitudeInput.setText(court.latitude?.toString().orEmpty())
        longitudeInput.setText(court.longitude?.toString().orEmpty())
        showImage(court.imageUri)
    }

    fun showImage(imageUri: String?) {
        imagePreview.setImageDrawable(null)
        imagePreview.visibility = View.GONE

        if (!imageUri.isNullOrBlank()) {
            try {
                imagePreview.setImageURI(Uri.parse(imageUri))
                if (imagePreview.drawable != null) {
                    imagePreview.visibility = View.VISIBLE
                } else {
                    showMessage("Unable to display court image")
                }
            } catch (e: RuntimeException) {
                imagePreview.setImageDrawable(null)
                Timber.w(e, "Unable to display court image")
                showMessage("Unable to display court image")
            }
        }
    }

    fun showLocation(latitude: Double, longitude: Double) {
        latitudeInput.setText(latitude.toString())
        longitudeInput.setText(longitude.toString())
    }

    fun launchImagePicker() {
        imagePicker.launch(arrayOf("image/*"))
    }

    fun launchMapPicker(
        title: String,
        latitude: Double?,
        longitude: Double?,
        zoom: Double
    ) {
        val intent = Intent(this, MapPickerView::class.java)

        if (latitude != null && longitude != null) {
            intent.putExtra("latitude", latitude)
            intent.putExtra("longitude", longitude)
        }

        intent.putExtra("title", title)
        intent.putExtra("zoom", zoom)
        mapPicker.launch(intent)
    }

    fun showNameError(message: String) {
        nameInput.error = message
    }

    fun showAddressError(message: String) {
        addressInput.error = message
    }

    fun showLatitudeError(message: String) {
        latitudeInput.error = message
    }

    fun showLongitudeError(message: String) {
        longitudeInput.error = message
    }

    fun showMessage(message: String, long: Boolean = false) {
        Toast.makeText(
            this,
            message,
            if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        ).show()
    }

    fun closeScreen() {
        finish()
    }
}
