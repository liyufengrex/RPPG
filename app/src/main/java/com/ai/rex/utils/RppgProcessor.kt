package com.ai.rex.utils

import android.util.Log
import kotlin.math.*

data class RppgResult(
    val heartRate: Double?,
    val respirationRate: Double?,
    val hrv: Double?, // SDNN (Standard Deviation of NN intervals)
    val snr: Double?, // Signal-to-Noise Ratio as quality metric
    val bvpSignal: List<Double>
)

class RppgProcessor(private val fps: Int = 30) {
    private val bufferSize = fps * 30 // 30 seconds
    private val minBufferSize = fps * 5 // 5 seconds

    private val rgbBuffer = ArrayDeque<FloatArray>()

    fun addSample(r: Float, g: Float, b: Float) {
        rgbBuffer.add(floatArrayOf(r, g, b))
        if (rgbBuffer.size > bufferSize) {
            rgbBuffer.removeFirst()
        }
    }

    fun clear() {
        rgbBuffer.clear()
    }

    fun getProgress(): Float {
        return (rgbBuffer.size.toFloat() / bufferSize.toFloat()).coerceAtMost(1.0f)
    }

    fun process(): RppgResult? {
        if (rgbBuffer.size < minBufferSize) return null

        try {
            val size = rgbBuffer.size
            val r = DoubleArray(size)
            val g = DoubleArray(size)
            val b = DoubleArray(size)

            rgbBuffer.forEachIndexed { index, rgb ->
                r[index] = rgb[0].toDouble()
                g[index] = rgb[1].toDouble()
                b[index] = rgb[2].toDouble()
            }

            // Normalize
            val meanR = r.average()
            val meanG = g.average()
            val meanB = b.average()

            val rNorm = r.map { it / meanR }
            val gNorm = g.map { it / meanG }
            val bNorm = b.map { it / meanB }

            // POS Algorithm
            val bvp = posAlgorithm(rNorm, gNorm, bNorm)

            // 1. Heart Rate & HRV Path (0.7 - 4.0 Hz)
            val hrSignal = bandpassFilter(bvp, 0.7, 4.0, fps.toDouble())
            val (hr, rrIntervals) = calculateHeartRateAndRR(hrSignal)
            
            // Calculate HRV (SDNN) if we have enough RR intervals
            val hrv = if (rrIntervals.size >= 5) calculateStd(rrIntervals.toDoubleArray()) * 1000 else null // ms

            // 2. Respiration Rate Path (0.15 - 0.5 Hz => 9 - 30 breaths/min)
            val respSignal = bandpassFilter(bvp, 0.15, 0.5, fps.toDouble())
            val respRate = calculateRespirationRate(respSignal)

            return RppgResult(
                heartRate = hr,
                respirationRate = respRate,
                hrv = hrv,
                snr = 0.0,
                bvpSignal = hrSignal.takeLast(300) // Show HR signal on chart
            )

        } catch (e: Exception) {
            Log.e("RppgProcessor", "Error processing signal", e)
            return null
        }
    }

    private fun posAlgorithm(r: List<Double>, g: List<Double>, b: List<Double>): List<Double> {
        val n = r.size
        val bvp = DoubleArray(n)

        val s1 = DoubleArray(n)
        val s2 = DoubleArray(n)

        for (i in 0 until n) {
            s1[i] = g[i] - b[i]
            s2[i] = g[i] + b[i] - 2 * r[i]
        }

        val stdS1 = calculateStd(s1)
        val stdS2 = calculateStd(s2)
        val alpha = stdS1 / (stdS2 + 1e-8)

        for (i in 0 until n) {
            bvp[i] = s1[i] + alpha * s2[i]
        }

        return bvp.toList()
    }

    private fun bandpassFilter(
        signal: List<Double>, lowFreq: Double, highFreq: Double, fs: Double
    ): List<Double> {
        // Simple moving average based filter
        // High pass = Signal - LowPass(Signal)

        val lowPassWindow = (fs / highFreq).toInt() // Removes high freq noise
        val smoothed = movingAverage(signal, lowPassWindow)

        val trendWindow = (fs / lowFreq).toInt() // Removes low freq drift
        val trend = movingAverage(smoothed, trendWindow)

        return smoothed.zip(trend) { s, t -> s - t }
    }

    private fun movingAverage(signal: List<Double>, windowSize: Int): List<Double> {
        val result = DoubleArray(signal.size)
        val halfWindow = windowSize / 2

        for (i in signal.indices) {
            var sum = 0.0
            var count = 0
            val start = max(0, i - halfWindow)
            val end = min(signal.size - 1, i + halfWindow)

            for (j in start..end) {
                sum += signal[j]
                count++
            }
            result[i] = sum / count
        }
        return result.toList()
    }

    private fun calculateHeartRateAndRR(signal: List<Double>): Pair<Double?, List<Double>> {
        // Find peaks
        val minDistance = (fps * 0.4).toInt() // 0.4s (max 150 bpm)
        val peaks = findPeaks(signal, minDistance)

        if (peaks.size < 2) return Pair(null, emptyList())

        val rrIntervals = mutableListOf<Double>()
        for (i in 1 until peaks.size) {
            rrIntervals.add((peaks[i] - peaks[i - 1]) / fps.toDouble())
        }

        val validRR = rrIntervals.filter { it in 0.4..1.5 } // 40-150 bpm
        if (validRR.isEmpty()) return Pair(null, emptyList())

        val meanRR = validRR.average()
        return Pair(60.0 / meanRR, validRR)
    }

    private fun calculateRespirationRate(signal: List<Double>): Double? {
        // Find peaks for respiration
        // Breathing is slower, so min distance is larger
        val minDistance = (fps * 1.5).toInt() // 1.5s (max 40 breaths/min)
        val peaks = findPeaks(signal, minDistance)

        if (peaks.size < 2) return null

        val intervals = mutableListOf<Double>()
        for (i in 1 until peaks.size) {
            intervals.add((peaks[i] - peaks[i - 1]) / fps.toDouble())
        }

        val validIntervals = intervals.filter { it in 2.0..10.0 } // 6-30 breaths/min
        if (validIntervals.isEmpty()) return null

        val meanInterval = validIntervals.average()
        return 60.0 / meanInterval
    }

    private fun findPeaks(signal: List<Double>, minDistance: Int): List<Int> {
        val peaks = mutableListOf<Int>()
        for (i in 1 until signal.size - 1) {
            if (signal[i] > signal[i - 1] && signal[i] > signal[i + 1]) {
                if (peaks.isEmpty() || i - peaks.last() >= minDistance) {
                    peaks.add(i)
                } else if (signal[i] > signal[peaks.last()]) {
                    peaks[peaks.lastIndex] = i // Update peak to higher one in local window
                }
            }
        }
        return peaks
    }

    private fun calculateStd(arr: DoubleArray): Double {
        if (arr.isEmpty()) return 0.0
        val mean = arr.average()
        val sum = arr.fold(0.0) { acc, v -> acc + (v - mean).pow(2) }
        return sqrt(sum / arr.size)
    }
}
