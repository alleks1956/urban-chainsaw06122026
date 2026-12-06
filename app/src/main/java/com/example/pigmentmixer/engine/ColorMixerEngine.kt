package com.example.pigmentmixer.engine

import kotlin.math.*

data class Pigment(
    val id: String,
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val strength: Double = 1.0
)

data class RecipeItem(
    val pigment: Pigment,
    val percentage: Double,
    val weightGrams: Double
)

data class MixResult(
    val recipe: List<RecipeItem>,
    val predictedRgb: Triple<Int, Int, Int>,
    val deltaE: Double
)

class ColorMixerEngine {

    fun calculateRecipe(
        pigments: List<Pigment>,
        targetRgb: Triple<Int, Int, Int>,
        totalWeightGrams: Double = 100.0
    ): MixResult {
        require(pigments.isNotEmpty()) { "Список пигментов не может быть пустым" }

        if (pigments.size == 1) {
            val p = pigments.first()
            val dE = calculateDeltaE(Triple(p.r, p.g, p.b), targetRgb)
            return MixResult(
                recipe = listOf(RecipeItem(p, 100.0, totalWeightGrams)),
                predictedRgb = Triple(p.r, p.g, p.b),
                deltaE = dE
            )
        }

        val pigmentsKS = pigments.map { rgbToKS(it.r, it.g, it.b) }
        val strengths = pigments.map { it.strength }
        val targetLab = rgbToLab(targetRgb.first, targetRgb.second, targetRgb.third)

        val objectiveFunction: (DoubleArray) -> Double = { weights ->
            val expWeights = weights.map { exp(it.coerceIn(-20.0, 20.0)) }
            val sumExp = expWeights.sum()
            val concentrations = expWeights.map { it / sumExp }

            val mixedRgb = mixColorsKS(pigmentsKS, strengths, concentrations)
            val mixedLab = rgbToLab(mixedRgb.first, mixedRgb.second, mixedRgb.third)

            val sparsityPenalty = concentrations.count { it > 0.01 } * 0.05
            deltaE2000(mixedLab, targetLab) + sparsityPenalty
        }

        val bestRawWeights = nelderMead(
            dimension = pigments.size,
            maxIterations = 1500,
            func = objectiveFunction
        )

        val expWeights = bestRawWeights.map { exp(it.coerceIn(-20.0, 20.0)) }
        val sumExp = expWeights.sum()
        var concentrations = expWeights.map { it / sumExp }.toDoubleArray()

        concentrations = concentrations.map { if (it < 0.005) 0.0 else it }.toDoubleArray()
        val cleanSum = concentrations.sum()
        if (cleanSum > 0) {
            for (i in concentrations.indices) {
                concentrations[i] /= cleanSum
            }
        }

        val finalRgb = mixColorsKS(pigmentsKS, strengths, concentrations.toList())
        val finalDeltaE = calculateDeltaE(finalRgb, targetRgb)

        val recipeItems = pigments.mapIndexedNotNull { index, pigment ->
            val share = concentrations[index]
            if (share > 0.0001) {
                RecipeItem(
                    pigment = pigment,
                    percentage = (share * 10000).roundToInt() / 100.0,
                    weightGrams = (share * totalWeightGrams * 100).roundToInt() / 100.0
                )
            } else null
        }.sortedByDescending { it.percentage }

        return MixResult(
            recipe = recipeItems,
            predictedRgb = finalRgb,
            deltaE = (finalDeltaE * 100).roundToInt() / 100.0
        )
    }

    private val comboIterations = 100
    private val searchIterations = 150
    private val finalIterations = 400

    /**
     * Подбор базовых пигментов из каталога (кандидатов) под целевой цвет.
     * 1) Из каталога берётся рабочий пул: ближайшие к цели цвета и нейтральные (белые, серые, чёрные).
     * 2) Жадно выбирается порядок добавления пигментов; для каждого размера набора (1..maxPigments)
     *    набор уточняется заменой по одному пигменту.
     * 3) Концентрации финального набора подгоняются точнее.
     * Возвращает варианты от простого к точному; вариант с большим числом пигментов
     * показывается, только если он заметно точнее предыдущего.
     */
    fun suggestFromCatalog(
        candidates: List<Pigment>,
        targetRgb: Triple<Int, Int, Int>,
        maxPigments: Int,
        totalWeightGrams: Double = 100.0
    ): List<MixResult> {
        if (candidates.isEmpty()) return emptyList()

        val targetLab = rgbToLab(targetRgb.first, targetRgb.second, targetRgb.third)
        val ks = candidates.map { rgbToKS(it.r, it.g, it.b) }
        val labs = candidates.map { rgbToLab(it.r, it.g, it.b) }
        val maxK = maxPigments.coerceIn(1, 5).coerceAtMost(candidates.size)

        // рабочий пул кандидатов
        val byDistance = candidates.indices.sortedBy { deltaE2000(labs[it], targetLab) }
        val pool = linkedSetOf<Int>()
        pool.addAll(byDistance.take(40))
        pool.addAll(
            byDistance.filter { sqrt(labs[it][1] * labs[it][1] + labs[it][2] * labs[it][2]) < 8.0 }
                .take(30)
        )
        val poolList = pool.toList()

        // жадный порядок добавления пигментов
        val greedy = mutableListOf<Int>()
        for (step in 0 until maxK) {
            var bestIdx = -1
            var bestErr = Double.MAX_VALUE
            for (c in poolList) {
                if (c in greedy) continue
                val err = solveSubset((greedy + c).map { ks[it] }, targetLab, searchIterations).second
                if (err < bestErr) {
                    bestErr = err
                    bestIdx = c
                }
            }
            if (bestIdx < 0) break
            greedy.add(bestIdx)
        }

        val results = mutableListOf<MixResult>()
        val seenSets = mutableSetOf<Set<String>>()
        var bestDeltaE = Double.MAX_VALUE

        for (k in 1..greedy.size) {
            // для небольшого пула и малых наборов перебираем все сочетания (несколько лучших),
            // иначе жадно + замены
            val subsets: List<List<Int>> = if (k <= 3 && poolList.size <= 40) {
                bestCombinations(ks, poolList, k, targetLab, if (k >= 2) 3 else 1)
            } else {
                listOf(refineSubset(ks, greedy.take(k).toMutableList(), poolList, targetLab))
            }

            var firstDeltaE: Double? = null
            for (chosen in subsets) {
                if (chosen.isEmpty()) continue

                val solved = solveSubset(chosen.map { ks[it] }, targetLab, finalIterations)
                val pruned = pruneSubset(ks, chosen, solved.first, solved.second, targetLab)
                val finalIdx = pruned.first
                val conc = pruned.second

                val usedKey = finalIdx.map { candidates[it].id }.toSet()
                if (!seenSets.add(usedKey)) continue

                val finalRgb = mixColorsKS(
                    finalIdx.map { ks[it] },
                    List(finalIdx.size) { 1.0 },
                    conc.toList()
                )
                val dE = calculateDeltaE(finalRgb, targetRgb)

                val first = firstDeltaE
                if (first == null) {
                    // лучший вариант этого размера: берём, только если заметно точнее меньших наборов
                    if (results.isNotEmpty() && dE > bestDeltaE - 0.3) break
                    firstDeltaE = dE
                    bestDeltaE = minOf(bestDeltaE, dE)
                } else if (dE > first + 1.5) {
                    // альтернативы показываем, только если они близки по точности
                    continue
                }

                val items = finalIdx.indices.map { i ->
                    RecipeItem(
                        pigment = candidates[finalIdx[i]],
                        percentage = (conc[i] * 10000).roundToInt() / 100.0,
                        weightGrams = (conc[i] * totalWeightGrams * 100).roundToInt() / 100.0
                    )
                }.sortedByDescending { it.percentage }

                results.add(
                    MixResult(
                        recipe = items,
                        predictedRgb = finalRgb,
                        deltaE = (dE * 100).roundToInt() / 100.0
                    )
                )
            }
        }
        return results
    }

    /** Полный перебор всех сочетаний из k пигментов пула; возвращает topN лучших (лучшее первым). */
    private fun bestCombinations(
        ks: List<DoubleArray>,
        pool: List<Int>,
        k: Int,
        targetLab: DoubleArray,
        topN: Int
    ): List<List<Int>> {
        if (k > pool.size) return emptyList()
        val best = mutableListOf<Pair<Double, List<Int>>>()
        val current = IntArray(k)

        fun recurse(start: Int, depth: Int) {
            if (depth == k) {
                val idx = current.toList()
                val err = solveSubset(idx.map { ks[it] }, targetLab, comboIterations).second
                if (best.size < topN || err < best.last().first) {
                    best.add(Pair(err, idx))
                    best.sortBy { it.first }
                    if (best.size > topN) best.removeAt(best.size - 1)
                }
                return
            }
            for (i in start until pool.size) {
                current[depth] = pool[i]
                recurse(i + 1, depth + 1)
            }
        }

        recurse(0, 0)
        return best.map { it.second }
    }

    /**
     * Убирает пигменты с очень малой долей (менее 2%), если от этого точность почти не падает
     * (ухудшение ΔE не более 0,3). Крошечные доли сильных пигментов в светлых тонах сохраняются.
     */
    private fun pruneSubset(
        ks: List<DoubleArray>,
        chosen: List<Int>,
        conc0: DoubleArray,
        err0: Double,
        targetLab: DoubleArray
    ): Pair<List<Int>, DoubleArray> {
        var idx = chosen
        var conc = conc0
        var err = err0
        while (idx.size > 1) {
            val smallest = conc.indices.minByOrNull { conc[it] } ?: break
            if (conc[smallest] >= 0.02) break
            val reducedIdx = idx.filterIndexed { i, _ -> i != smallest }
            val reduced = solveSubset(reducedIdx.map { ks[it] }, targetLab, finalIterations)
            if (reduced.second <= err + 0.3) {
                idx = reducedIdx
                conc = reduced.first
                err = reduced.second
            } else {
                break
            }
        }
        return Pair(idx, conc)
    }

    /** Уточнение набора: замена по одному пигменту на лучший из пула. */
    private fun refineSubset(
        ks: List<DoubleArray>,
        chosen: MutableList<Int>,
        pool: List<Int>,
        targetLab: DoubleArray
    ): List<Int> {
        if (chosen.size < 2) return chosen

        var currentErr = solveSubset(chosen.map { ks[it] }, targetLab, searchIterations).second
        if (currentErr < 0.3) return chosen

        repeat(2) {
            var improved = false
            for (pos in chosen.indices) {
                for (c in pool) {
                    if (c in chosen) continue
                    val trial = chosen.toMutableList().also { it[pos] = c }
                    val err = solveSubset(trial.map { ks[it] }, targetLab, searchIterations).second
                    if (err < currentErr - 1e-6) {
                        chosen[pos] = c
                        currentErr = err
                        improved = true
                    }
                }
            }
            if (!improved) return chosen
        }
        return chosen
    }

    /** Лучшие концентрации для заданного набора и ошибка (ΔE2000). */
    private fun solveSubset(
        subsetKS: List<DoubleArray>,
        targetLab: DoubleArray,
        iterations: Int
    ): Pair<DoubleArray, Double> {
        val m = subsetKS.size
        val ones = List(m) { 1.0 }

        fun errorFor(conc: List<Double>): Double {
            val rgb = mixColorsKS(subsetKS, ones, conc)
            return deltaE2000(rgbToLab(rgb.first, rgb.second, rgb.third), targetLab)
        }

        if (m == 1) return Pair(doubleArrayOf(1.0), errorFor(listOf(1.0)))

        fun toConc(w: DoubleArray): List<Double> {
            val e = w.map { exp(it.coerceIn(-20.0, 20.0)) }
            val total = e.sum()
            return e.map { it / total }
        }

        val best = nelderMead(
            dimension = m,
            maxIterations = iterations,
            func = { w -> errorFor(toConc(w)) }
        )
        val conc = toConc(best)
        return Pair(conc.toDoubleArray(), errorFor(conc))
    }

    private fun mixColorsKS(
        pigmentsKS: List<DoubleArray>,
        strengths: List<Double>,
        concentrations: List<Double>
    ): Triple<Int, Int, Int> {
        var totalStrength = 0.0
        for (i in concentrations.indices) {
            totalStrength += concentrations[i] * strengths[i]
        }
        if (totalStrength <= 0.0) return Triple(255, 255, 255)

        val mixedKS = DoubleArray(3) { 0.0 }
        for (i in pigmentsKS.indices) {
            val effectiveShare = (concentrations[i] * strengths[i]) / totalStrength
            mixedKS[0] += effectiveShare * pigmentsKS[i][0]
            mixedKS[1] += effectiveShare * pigmentsKS[i][1]
            mixedKS[2] += effectiveShare * pigmentsKS[i][2]
        }

        return ksToRgb(mixedKS)
    }

    private fun rgbToKS(r: Int, g: Int, b: Int): DoubleArray {
        val linearRgb = doubleArrayOf(
            srgbToLinear(r / 255.0),
            srgbToLinear(g / 255.0),
            srgbToLinear(b / 255.0)
        )
        return DoubleArray(3) { channel ->
            val reflectance = linearRgb[channel].coerceIn(0.005, 0.995)
            (1.0 - reflectance).pow(2) / (2.0 * reflectance)
        }
    }

    private fun ksToRgb(ks: DoubleArray): Triple<Int, Int, Int> {
        val rgb = IntArray(3) { channel ->
            val valKS = ks[channel].coerceAtLeast(0.0)
            val reflectance = 1.0 + valKS - sqrt(valKS * valKS + 2.0 * valKS)
            val srgb = linearToSrgb(reflectance.coerceIn(0.0, 1.0))
            (srgb * 255.0).roundToInt().coerceIn(0, 255)
        }
        return Triple(rgb[0], rgb[1], rgb[2])
    }

    private fun srgbToLinear(c: Double): Double {
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun linearToSrgb(c: Double): Double {
        return if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
    }

    fun calculateDeltaE(rgb1: Triple<Int, Int, Int>, rgb2: Triple<Int, Int, Int>): Double {
        val lab1 = rgbToLab(rgb1.first, rgb1.second, rgb1.third)
        val lab2 = rgbToLab(rgb2.first, rgb2.second, rgb2.third)
        return deltaE2000(lab1, lab2)
    }

    /** Цветовое различие CIEDE2000 (формула Шарма, Ву, Дали). */
    private fun deltaE2000(lab1: DoubleArray, lab2: DoubleArray): Double {
        val l1 = lab1[0]; val a1 = lab1[1]; val b1 = lab1[2]
        val l2 = lab2[0]; val a2 = lab2[1]; val b2 = lab2[2]

        fun rad(deg: Double) = deg * PI / 180.0
        val pow25 = 25.0.pow(7)

        val avgL = (l1 + l2) / 2.0
        val c1 = sqrt(a1 * a1 + b1 * b1)
        val c2 = sqrt(a2 * a2 + b2 * b2)
        val avgC = (c1 + c2) / 2.0
        val avgC7 = avgC.pow(7)
        val g = 0.5 * (1.0 - sqrt(avgC7 / (avgC7 + pow25)))

        val a1p = (1.0 + g) * a1
        val a2p = (1.0 + g) * a2
        val c1p = sqrt(a1p * a1p + b1 * b1)
        val c2p = sqrt(a2p * a2p + b2 * b2)
        val avgCp = (c1p + c2p) / 2.0

        fun hueDeg(b: Double, ap: Double): Double {
            if (b == 0.0 && ap == 0.0) return 0.0
            val h = atan2(b, ap) * 180.0 / PI
            return if (h < 0.0) h + 360.0 else h
        }
        val h1p = hueDeg(b1, a1p)
        val h2p = hueDeg(b2, a2p)

        val dL = l2 - l1
        val dC = c2p - c1p
        val noHue = c1p * c2p == 0.0

        var dh = 0.0
        if (!noHue) {
            dh = h2p - h1p
            if (dh > 180.0) dh -= 360.0 else if (dh < -180.0) dh += 360.0
        }
        val dH = 2.0 * sqrt(c1p * c2p) * sin(rad(dh / 2.0))

        val avgH = when {
            noHue -> h1p + h2p
            abs(h1p - h2p) <= 180.0 -> (h1p + h2p) / 2.0
            h1p + h2p < 360.0 -> (h1p + h2p + 360.0) / 2.0
            else -> (h1p + h2p - 360.0) / 2.0
        }

        val t = 1.0 -
            0.17 * cos(rad(avgH - 30.0)) +
            0.24 * cos(rad(2.0 * avgH)) +
            0.32 * cos(rad(3.0 * avgH + 6.0)) -
            0.20 * cos(rad(4.0 * avgH - 63.0))

        val dTheta = 30.0 * exp(-((avgH - 275.0) / 25.0).pow(2))
        val avgCp7 = avgCp.pow(7)
        val rc = 2.0 * sqrt(avgCp7 / (avgCp7 + pow25))
        val sl = 1.0 + 0.015 * (avgL - 50.0).pow(2) / sqrt(20.0 + (avgL - 50.0).pow(2))
        val sc = 1.0 + 0.045 * avgCp
        val sh = 1.0 + 0.015 * avgCp * t
        val rt = -sin(rad(2.0 * dTheta)) * rc

        val termL = dL / sl
        val termC = dC / sc
        val termH = dH / sh
        return sqrt(termL * termL + termC * termC + termH * termH + rt * termC * termH)
    }

    private fun deltaE76(lab1: DoubleArray, lab2: DoubleArray): Double {
        val dL = lab1[0] - lab2[0]
        val da = lab1[1] - lab2[1]
        val db = lab1[2] - lab2[2]
        return sqrt(dL * dL + da * da + db * db)
    }

    private fun rgbToLab(r: Int, g: Int, b: Int): DoubleArray {
        val lr = srgbToLinear(r / 255.0)
        val lg = srgbToLinear(g / 255.0)
        val lb = srgbToLinear(b / 255.0)

        var x = lr * 0.4124564 + lg * 0.3575761 + lb * 0.1804375
        var y = lr * 0.2126729 + lg * 0.7151522 + lb * 0.0721750
        var z = lr * 0.0193339 + lg * 0.1191920 + lb * 0.9503041

        x /= 0.95047
        y /= 1.00000
        z /= 1.08883

        fun f(t: Double): Double {
            return if (t > 0.008856) t.pow(1.0 / 3.0) else (7.787 * t) + (16.0 / 116.0)
        }

        val fx = f(x)
        val fy = f(y)
        val fz = f(z)

        val l = (116.0 * fy) - 16.0
        val a = 500.0 * (fx - fy)
        val bVal = 200.0 * (fy - fz)

        return doubleArrayOf(l, a, bVal)
    }

    private fun nelderMead(
        dimension: Int,
        maxIterations: Int,
        func: (DoubleArray) -> Double
    ): DoubleArray {
        val alpha = 1.0
        val gamma = 2.0
        val rho = 0.5
        val sigma = 0.5

        val simplex = Array(dimension + 1) { i ->
            DoubleArray(dimension) { j -> if (i == j + 1) 1.5 else 0.0 }
        }
        val values = DoubleArray(dimension + 1) { i -> func(simplex[i]) }

        for (iter in 0 until maxIterations) {
            val indices = values.indices.sortedBy { values[it] }
            val sortedSimplex = indices.map { simplex[it] }.toTypedArray()
            val sortedValues = indices.map { values[it] }.toDoubleArray()
            for (i in simplex.indices) {
                simplex[i] = sortedSimplex[i]
                values[i] = sortedValues[i]
            }

            if (values[0] < 0.05) break

            val centroid = DoubleArray(dimension) { j ->
                (0 until dimension).sumOf { i -> simplex[i][j] } / dimension
            }

            val reflected = DoubleArray(dimension) { j ->
                centroid[j] + alpha * (centroid[j] - simplex[dimension][j])
            }
            val reflectedValue = func(reflected)

            if (reflectedValue < values[0]) {
                val expanded = DoubleArray(dimension) { j ->
                    centroid[j] + gamma * (reflected[j] - centroid[j])
                }
                val expandedValue = func(expanded)
                if (expandedValue < reflectedValue) {
                    simplex[dimension] = expanded
                    values[dimension] = expandedValue
                } else {
                    simplex[dimension] = reflected
                    values[dimension] = reflectedValue
                }
            } else if (reflectedValue < values[dimension - 1]) {
                simplex[dimension] = reflected
                values[dimension] = reflectedValue
            } else {
                val contracted = DoubleArray(dimension) { j ->
                    centroid[j] + rho * (simplex[dimension][j] - centroid[j])
                }
                val contractedValue = func(contracted)
                if (contractedValue < values[dimension]) {
                    simplex[dimension] = contracted
                    values[dimension] = contractedValue
                } else {
                    for (i in 1..dimension) {
                        for (j in 0 until dimension) {
                            simplex[i][j] = simplex[0][j] + sigma * (simplex[i][j] - simplex[0][j])
                        }
                        values[i] = func(simplex[i])
                    }
                }
            }
        }
        val bestIndex = values.indices.minByOrNull { values[it] } ?: 0
        return simplex[bestIndex]
    }
}
