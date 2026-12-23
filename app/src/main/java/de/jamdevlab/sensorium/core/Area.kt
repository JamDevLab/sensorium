package de.jamdevlab.sensorium.core

import kotlin.math.abs
import kotlin.math.cos

class GeoPoint(val lat: Double, val lon: Double)

/** Metres east and north of the first point. Flat-earth projection, good for plots up to some kilometres. */
fun localMetres(points: List<GeoPoint>): List<Pair<Double, Double>> {
    val o = points.firstOrNull() ?: return emptyList()
    val metresPerDegree = rad(1.0) * 6_371_000
    return points.map { (turn(o.lon, it.lon) * metresPerDegree * cos(rad(o.lat))) to ((it.lat - o.lat) * metresPerDegree) }
}

/** Area in m² of the polygon through [points] in walking order (shoelace formula). Crossing lines give a wrong result. */
fun polygonArea(points: List<GeoPoint>): Double {
    val p = localMetres(points)
    return abs(p.indices.sumOf { i -> val a = p[i]; val b = p[(i + 1) % p.size]; a.first * b.second - b.first * a.second }) / 2
}

/** Length in metres of the closed outline. */
fun outline(points: List<GeoPoint>): Double =
    if (points.size < 2) 0.0 else points.indices.sumOf { i -> val a = points[i]; val b = points[(i + 1) % points.size]; distanceMeters(a.lat, a.lon, b.lat, b.lon) }
