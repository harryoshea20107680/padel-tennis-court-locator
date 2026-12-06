package org.setu.padelcourtlocator.models

// A location independent of the map rendering library.
data class CourtLocation(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double
)
