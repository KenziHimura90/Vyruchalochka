package com.kenzi.vyruchalochka.calc

import kotlin.math.sqrt

enum class Laying(val title: String) {
    OPEN("Открыто / в лотке"),
    TWO_1C("2 одножильных в трубе"),
    THREE_1C("3 одножильных в трубе"),
    FOUR_1C("4 одножильных в трубе"),
    ONE_2C("Один двухжильный в трубе"),
    ONE_3C("Один трёхжильный в трубе")
}

object CopperTable {
    // ПУЭ, табл. 1.3.4 (медь, ПВХ): открыто, 2x1ж, 3x1ж, 4x1ж, 1x2ж, 1x3ж
    val rows: List<Pair<Double, IntArray>> = listOf(
        1.0 to intArrayOf(17, 16, 15, 14, 15, 14),
        1.5 to intArrayOf(23, 19, 17, 16, 18, 15),
        2.5 to intArrayOf(30, 27, 25, 25, 25, 21),
        4.0 to intArrayOf(41, 38, 35, 30, 32, 27),
        6.0 to intArrayOf(50, 46, 42, 40, 40, 34),
        10.0 to intArrayOf(80, 70, 60, 50, 55, 50),
        16.0 to intArrayOf(100, 85, 80, 75, 80, 70),
        25.0 to intArrayOf(140, 115, 100, 90, 100, 85),
        35.0 to intArrayOf(170, 135, 125, 115, 125, 100),
        50.0 to intArrayOf(215, 185, 170, 150, 160, 135)
    )
}

data class WiringResult(
    val currentA: Double, val sectionMm2: Double?, val breakerA: Int?,
    val dropPercent: Double?, val warning: String?
)

object WiringCalc {
    private val breakers = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63)
    private const val RHO_CU = 0.0225

    fun current(pW: Double, threePhase: Boolean, cosPhi: Double = 0.95): Double =
        if (threePhase) pW / (sqrt(3.0) * 380 * cosPhi) else pW / (220 * cosPhi)

    fun calc(pW: Double, threePhase: Boolean, laying: Laying,
             lengthM: Double, maxDropPct: Double = 5.0): WiringResult {
        val i = current(pW, threePhase)
        val u = if (threePhase) 380.0 else 220.0
        for ((s, cur) in CopperTable.rows) {
            val iDop = cur[laying.ordinal]
            if (iDop < i) continue
            val br = breakers.lastOrNull { it >= i && it <= iDop } ?: continue
            val du = if (threePhase) sqrt(3.0) * i * lengthM * RHO_CU / s
                     else 2 * i * lengthM * RHO_CU / s
            val pct = du / u * 100
            if (pct <= maxDropPct) return WiringResult(i, s, br, pct, null)
        }
        return WiringResult(i, null, null, null, "Нагрузка слишком велика или линия слишком длинная: нужен проект")
    }
}
