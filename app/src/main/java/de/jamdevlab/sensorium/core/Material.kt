package de.jamdevlab.sensorium.core

import kotlin.math.PI
import kotlin.math.ceil

/** Whole pieces, with a margin so that rounding errors do not add one. */
fun pieces(v: Double): Long = ceil(v - 1e-9).toLong()

fun wallArea(length: Double, width: Double, height: Double): Double = 2 * (length + width) * height

/** Tiles of [a] x [b] cm with a [joint] in mm for an area in m². */
fun tiles(area: Double, a: Double, b: Double, joint: Double, wastePercent: Double): Long =
    pieces(area * (1 + wastePercent / 100) / ((a + joint / 10) * (b + joint / 10) / 10_000))

/** Volume in litres: a slab in m, m and cm, or a round hole with its diameter and depth in cm. */
fun slabLitres(length: Double, width: Double, thickness: Double): Double = length * width * thickness * 10
fun roundLitres(diameter: Double, depth: Double): Double = PI / 4 * diameter * diameter * depth / 1000

/** Nylon expansion plug: sizes in mm, [depth] is the least drilling depth. */
class Plug(val size: Int, val length: Int, val depth: Int, val screwFrom: Double, val screwTo: Double)

val PLUGS = listOf(
    Plug(4, 20, 25, 2.0, 3.0), Plug(5, 25, 35, 3.0, 4.0), Plug(6, 30, 40, 4.0, 5.0), Plug(8, 40, 55, 4.5, 6.0),
    Plug(10, 50, 70, 6.0, 8.0), Plug(12, 60, 80, 8.0, 10.0), Plug(14, 75, 90, 10.0, 12.0),
)

/** The screw goes through the part and the whole plug and sticks out by its own diameter. */
fun screwLength(plug: Plug, thickness: Double): Double = thickness + plug.length + plug.screwTo

/** Wood screw with pilot holes for soft and hard wood and the hole it slides through, in mm. */
class WoodScrew(val size: Double, val soft: Double, val hard: Double, val through: Double)

val WOOD_SCREWS = listOf(
    WoodScrew(3.0, 2.0, 2.0, 3.5), WoodScrew(3.5, 2.0, 2.5, 4.0), WoodScrew(4.0, 2.5, 3.0, 4.5), WoodScrew(4.5, 3.0, 3.0, 5.0),
    WoodScrew(5.0, 3.0, 3.5, 5.5), WoodScrew(6.0, 4.0, 4.0, 6.5), WoodScrew(8.0, 5.0, 6.0, 8.5), WoodScrew(10.0, 6.0, 7.0, 10.5),
)
