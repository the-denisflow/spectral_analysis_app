package com.example.kotlin_app.util.core.perf

import android.os.Debug
import android.os.Process
import android.os.SystemClock
import com.example.kotlin_app.util.core.logging.Logger
import java.util.Locale

/**
 * Measures the app's performance and logs one line every [reportEvery]
 * through [logger].
 * CPU % = CPU time used by the app (all threads, all cores) / real time passed.
 * "% of one core": 55 % means as much work as one core busy 55 % of the time.
 */
class PerfStats(
    private val logger: Logger,
    private val reportEvery: Int = 100,
) {
    private var frames = 0
    private var fftNs = 0L
    private var peakNs = 0L

    private var lastWallMs = SystemClock.elapsedRealtime()
    private var lastCpuMs = Process.getElapsedCpuTime()
    private var lastGcCount = gcCount()

    fun addFft(ns: Long) {
        fftNs += ns
    }

    fun addPeak(ns: Long) {
        peakNs += ns
    }

    fun frameDone() {
        if (++frames < reportEvery) return

        val wallMs = SystemClock.elapsedRealtime()
        val cpuMs = Process.getElapsedCpuTime()
        val gc = gcCount()

        val cpuPercent = 100.0 * (cpuMs - lastCpuMs) / (wallMs - lastWallMs)

        logger.info(
            "$PREFIX frames=$frames | " +
                "fft avg=${fftNs / frames / 1000} µs | " +
                "peak avg=${peakNs / frames / 1000} µs | " +
                "app CPU=${String.format(Locale.US, "%.1f", cpuPercent)} % of one core | " +
                "GCs=${gc - lastGcCount}"
        )

        frames = 0
        fftNs = 0
        peakNs = 0
        lastWallMs = wallMs
        lastCpuMs = cpuMs
        lastGcCount = gc
    }

    private fun gcCount(): Long =
        Debug.getRuntimeStat("art.gc.gc-count")?.toLongOrNull() ?: 0

    companion object {
        const val PREFIX = "[Perf]"
    }
}
