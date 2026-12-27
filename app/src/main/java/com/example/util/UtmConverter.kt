package com.example.util

import kotlin.math.*

data class LatLngCoord(val latitude: Double, val longitude: Double)
data class UtmCoord(val zone: Int, val easting: Double, val northing: Double, val isNorth: Boolean = true)

/**
 * Accurate WGS84 UTM <-> Lat/Lng converter working completely offline.
 */
object UtmConverter {
    private const val A = 6378137.0 // WGS84 semi-major axis
    private const val F = 1.0 / 298.257223563
    private const val K0 = 0.9996
    private val E2 = F * (2 - F)
    private val EP2 = E2 / (1 - E2)

    fun utmToLatLng(zone: Int, easting: Double, northing: Double, isNorth: Boolean = true): LatLngCoord? {
        if (zone !in 1..60 || easting <= 0 || northing < 0) return null
        val x = easting - 500000.0
        val y = if (isNorth) northing else northing - 10000000.0

        val lonOrigin = (zone - 1) * 6 - 180 + 3 // degrees
        val m = y / K0
        val e1 = (1 - sqrt(1 - E2)) / (1 + sqrt(1 - E2))

        val mu = m / (A * (1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * E2 * E2 * E2 / 256))

        val phi1 = mu +
            (3 * e1 / 2 - 27 * e1.pow(3) / 32) * sin(2 * mu) +
            (21 * e1 * e1 / 16 - 55 * e1.pow(4) / 32) * sin(4 * mu) +
            (151 * e1.pow(3) / 96) * sin(6 * mu) +
            (1097 * e1.pow(4) / 512) * sin(8 * mu)

        val sinPhi1 = sin(phi1)
        val cosPhi1 = cos(phi1)
        val tanPhi1 = tan(phi1)

        val n1 = A / sqrt(1 - E2 * sinPhi1 * sinPhi1)
        val t1 = tanPhi1 * tanPhi1
        val c1 = EP2 * cosPhi1 * cosPhi1
        val r1 = A * (1 - E2) / (1 - E2 * sinPhi1 * sinPhi1).pow(1.5)
        val d = x / (n1 * K0)

        val latRad = phi1 - (n1 * tanPhi1 / r1) * (
            d * d / 2 -
                (5 + 3 * t1 + 10 * c1 - 4 * c1 * c1 - 9 * EP2) * d.pow(4) / 24 +
                (61 + 90 * t1 + 298 * c1 + 45 * t1 * t1 - 252 * EP2 - 3 * c1 * c1) * d.pow(6) / 720
            )

        val lonRad = (
            d -
                (1 + 2 * t1 + c1) * d.pow(3) / 6 +
                (5 - 2 * c1 + 28 * t1 - 3 * c1 * c1 + 8 * EP2 + 24 * t1 * t1) * d.pow(5) / 120
            ) / cosPhi1

        val lat = Math.toDegrees(latRad)
        val lon = lonOrigin + Math.toDegrees(lonRad)
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return LatLngCoord(lat, lon)
    }

    fun latLngToUtm(latitude: Double, longitude: Double): UtmCoord? {
        if (latitude !in -80.0..84.0 || longitude !in -180.0..180.0) return null
        val zone = ((longitude + 180.0) / 6.0).toInt() + 1
        val latRad = Math.toRadians(latitude)
        val lonRad = Math.toRadians(longitude)
        val lonOriginRad = Math.toRadians(((zone - 1) * 6 - 180 + 3).toDouble())

        val n = A / sqrt(1 - E2 * sin(latRad).pow(2))
        val t = tan(latRad).pow(2)
        val c = EP2 * cos(latRad).pow(2)
        val aCoeff = cos(latRad) * (lonRad - lonOriginRad)

        val m = A * (
            (1 - E2 / 4 - 3 * E2.pow(2) / 64 - 5 * E2.pow(3) / 256) * latRad -
                (3 * E2 / 8 + 3 * E2.pow(2) / 32 + 45 * E2.pow(3) / 1024) * sin(2 * latRad) +
                (15 * E2.pow(2) / 256 + 45 * E2.pow(3) / 1024) * sin(4 * latRad) -
                (35 * E2.pow(3) / 3072) * sin(6 * latRad)
            )

        val easting = K0 * n * (
            aCoeff + (1 - t + c) * aCoeff.pow(3) / 6 +
                (5 - 18 * t + t * t + 72 * c - 58 * EP2) * aCoeff.pow(5) / 120
            ) + 500000.0

        var northing = K0 * (
            m + n * tan(latRad) * (
                aCoeff.pow(2) / 2 +
                    (5 - t + 9 * c + 4 * c * c) * aCoeff.pow(4) / 24 +
                    (61 - 58 * t + t * t + 600 * c - 330 * EP2) * aCoeff.pow(6) / 720
                )
            )
        val isNorth = latitude >= 0
        if (!isNorth) northing += 10000000.0
        return UtmCoord(zone, easting, northing, isNorth)
    }
}
