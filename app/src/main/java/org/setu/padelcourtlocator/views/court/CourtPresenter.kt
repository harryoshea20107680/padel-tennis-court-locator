package org.setu.padelcourtlocator.views.court

import org.setu.padelcourtlocator.main.AppData
import org.setu.padelcourtlocator.models.PadelCourt
import timber.log.Timber

class CourtPresenter(private val view: CourtView) {

    private var editingCourt: PadelCourt? = null
    private var selectedImageUri: String? = null
    private var selectedZoom: Double = 18.0

    fun doLoadCourt(id: Long) {
        val court = AppData.courts.findOne(id)

        if (court == null) {
            Timber.w("Court not found: id=%d", id)
            view.showMessage("Court not found")
            view.closeScreen()
            return
        }

        editingCourt = court
        selectedImageUri = court.imageUri
        selectedZoom = court.zoom
            .takeIf { it.isFinite() && it in 3.0..20.0 }
            ?: 18.0

        view.showCourt(court)
        Timber.d("Loaded court for editing: id=%d", id)
    }

    fun doSelectImage() {
        view.launchImagePicker()
    }

    fun doImageSelected(imageUri: String) {
        selectedImageUri = imageUri
        view.showImage(imageUri)
    }

    fun doSetLocation(
        name: String,
        latitudeText: String,
        longitudeText: String
    ) {
        val latitude = latitudeText.toDoubleOrNull()
        val longitude = longitudeText.toDoubleOrNull()

        if (latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
        ) {
            view.launchMapPicker(name.trim(), latitude, longitude, selectedZoom)
        } else {
            view.launchMapPicker(name.trim(), null, null, selectedZoom)
        }
    }

    fun doLocationSelected(
        latitude: Double,
        longitude: Double,
        zoom: Double
    ) {
        selectedZoom = zoom
            .takeIf { it.isFinite() && it in 3.0..20.0 }
            ?: 18.0

        view.showLocation(latitude, longitude)
    }

    fun doAddOrSave(
        nameInput: String,
        addressInput: String,
        websiteInput: String,
        courtCount: Int,
        isIndoor: Boolean,
        latitudeInput: String,
        longitudeInput: String
    ) {
        val name = nameInput.trim()
        val address = addressInput.trim()
        val website = websiteInput.trim()
        val latitudeText = latitudeInput.trim()
        val longitudeText = longitudeInput.trim()
        val latitude = latitudeText.toDoubleOrNull()
        val longitude = longitudeText.toDoubleOrNull()

        if (latitudeText.isNotEmpty() &&
            (latitude == null || !latitude.isFinite() ||
                    latitude !in -90.0..90.0)
        ) {
            view.showLatitudeError("Enter a valid latitude")
            return
        }

        if (longitudeText.isNotEmpty() &&
            (longitude == null || !longitude.isFinite() ||
                    longitude !in -180.0..180.0)
        ) {
            view.showLongitudeError("Enter a valid longitude")
            return
        }

        if (latitude == null && longitude != null) {
            view.showLatitudeError("Latitude is required")
            return
        }

        if (longitude == null && latitude != null) {
            view.showLongitudeError("Longitude is required")
            return
        }

        if (name.isBlank()) {
            view.showNameError("Court name is required")
            return
        }

        if (address.isBlank()) {
            view.showAddressError("Address is required")
            return
        }

        val existing = editingCourt

        try {
            if (existing == null) {
                val newCourt = PadelCourt(
                    name = name,
                    address = address,
                    website = website.ifBlank { null },
                    courtCount = courtCount,
                    isIndoor = isIndoor,
                    imageUri = selectedImageUri,
                    latitude = latitude,
                    longitude = longitude,
                    zoom = selectedZoom
                )

                val saved = AppData.courts.create(newCourt)
                Timber.i("Court created: id=%d", saved.id)
                view.showMessage("Court added successfully")
            } else {
                val updatedCourt = existing.copy(
                    name = name,
                    address = address,
                    website = website.ifBlank { null },
                    courtCount = courtCount,
                    isIndoor = isIndoor,
                    imageUri = selectedImageUri,
                    latitude = latitude,
                    longitude = longitude,
                    zoom = selectedZoom
                )

                val updated = AppData.courts.update(updatedCourt)

                if (!updated) {
                    view.showMessage("Unable to update court")
                    return
                }

                Timber.i("Court updated: id=%d", existing.id)
                view.showMessage("Court updated successfully")
            }

            view.closeScreen()
        } catch (e: IllegalArgumentException) {
            view.showMessage(
                e.message ?: "Please check the entered values.",
                long = true
            )
        }
    }

    fun doCancel() {
        view.closeScreen()
    }
}
