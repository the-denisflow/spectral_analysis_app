package com.example.kotlin_app.presentation.fft_spectrum.component

import android.graphics.Paint
import androidx.annotation.Px
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Every tunable number of the spectrum graph, in one place.
 * Change a value here and the grid, labels and curve all follow.
 */
private object SpectrumGraphConfig {
    // --- Vertical scale (dBFS: 0 dB = loudest storable level, everything else is negative) ---

    /** The graph shows 0 dB (top) down to -DB_RANGE dB (bottom). 16-bit audio has ~96 dB of range. */
    const val DB_RANGE = 100

    /** Distance between two horizontal grid lines, in dB. */
    const val DB_GRID_STEP = 20

    // --- Frequency axis ---

    /** Highest labeled frequency: ~the upper limit of human hearing. */
    const val MAX_LABELED_FREQUENCY_HZ = 20_000

    /** Distance between two vertical grid lines / frequency labels, in Hz. */
    const val FREQUENCY_GRID_STEP_HZ = 5_000

    const val HZ_PER_KHZ = 1_000

    // --- Layout ---

    /** Space below the plot reserved for the frequency labels. */
    val BOTTOM_LABEL_SPACE = 24.dp

    /** Space left of the plot reserved for the dB labels. */
    val LEFT_LABEL_SPACE = 40.dp

    /** Gap between a dB label and the y-axis. */
    val DB_LABEL_GAP = 4.dp

    /** Length of the small tick marks under the x-axis. */
    val TICK_LENGTH = 6.dp

    /** Distance from the bottom of the canvas to the frequency labels' baseline. */
    val FREQUENCY_LABEL_BOTTOM_OFFSET = 8.dp

    // --- Style ---

    val GRID_STROKE = 1.dp
    const val GRID_ALPHA = 0.5f
    const val SPECTRUM_STROKE_PX = 3f
    const val LABEL_TEXT_SIZE_PX = 16f

    /**
     * drawText() positions text by its baseline. Moving the baseline down by
     * textSize / 3 roughly centers the text vertically on a grid line.
     */
    const val BASELINE_CENTER_DIVISOR = 3f
}

@Composable
fun FftGraph(
    spectrumDb: FloatArray?,
    modifier: Modifier = Modifier,
    maxFrequencyHz: Double = 22_050.0,
) {

    Canvas(modifier) {
        val graphVerticalPadding = SpectrumGraphConfig.BOTTOM_LABEL_SPACE.toPx()
        val graphHeight = size.height - graphVerticalPadding

        // Left margin reserved for the dB labels. The plot area is everything to its right.
        val paddingStart = SpectrumGraphConfig.LEFT_LABEL_SPACE.toPx()
        val plotWidth = size.width - paddingStart

        /**
         * Converts a frequency (Hz) to its x pixel position inside the plot area.
         * 0 Hz → paddingStart (left axis), maxFrequencyHz → size.width (right edge).
         */
        fun xOf(hz: Double): Float = (paddingStart + (hz / maxFrequencyHz) * plotWidth).toFloat()

        drawGrid(
            graphHeight,
            paddingStart ,
            ::xOf
        )

        drawLine(
            Color.Red,
            Offset(x = paddingStart, y = graphHeight),
            Offset(x = size.width, y = graphHeight)
        )


        drawLine(
            Color.Red,
            Offset(x = paddingStart, y = 0f),
            Offset(x = paddingStart, y = graphHeight)
        )

        drawLine(
            Color.Gray,
            Offset(x = size.width, y = 0f),
            Offset(x = size.width, y = graphHeight)
        )

        if (spectrumDb == null) return@Canvas

        plotData(
            spectrumDb,
            maxFrequencyHz,
            graphHeight,
            ::xOf
        )
    }
}

/**
 * Draws the FFT spectrum as one continuous blue line.
 *
 * Each entry of [spectrumDb] is one FFT *bin*: the level (in dBFS) of a narrow band
 * of frequencies. The bins are spread evenly from 0 Hz to [maxFrequencyHz], so bin `k`
 * sits at frequency `k * binWidth`.
 *
 * @param spectrumDb level of each FFT bin in dBFS (0 = loudest, negative = quieter).
 * @param maxFrequencyHz frequency of the last bin: half the sample rate (Nyquist), e.g. 22 050 Hz at 44.1 kHz.
 * @param graphHeight height of the plot area in px (without the bottom label space).
 * @param xOf converts a frequency (Hz) to its x position in px inside the plot area.
 */
private fun DrawScope.plotData(
    spectrumDb: FloatArray,
    maxFrequencyHz: Double,
    graphHeight: Float,
    xOf: (Double) -> Float
) {
    val binWidth = maxFrequencyHz / spectrumDb.size

    val line = Path()
    for (k in spectrumDb.indices) {
        val x = xOf(k * binWidth)

        val y = (-spectrumDb[k] / SpectrumGraphConfig.DB_RANGE).coerceIn(0f, 1f) * graphHeight

        if (k == 0) line.moveTo(x, y) else line.lineTo(x, y)
    }
    drawPath(line, Color.Blue, style = Stroke(width = SpectrumGraphConfig.SPECTRUM_STROKE_PX))
}

/**
 * Draws the horizontal grid lines and their dB labels on the left side of the
 * graphs.
 *
 * The vertical scale is in dBFS (decibel relative to full scale): 0 dB is the loudest.
 *
 * @param graphHeight plot of the plot area in px.
 * @param paddingStart left margin in px reserved for the db label.
 * @param xOf converts a frequency into its position inside the plot area
 *
 */
private fun DrawScope.drawGrid(
    graphHeight: Float,
    paddingStart: Float,
    xOf: (Double) -> Float,
) {
    val labelPaint =
        Paint().apply {
            color = android.graphics.Color.GRAY
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            textSize = SpectrumGraphConfig.LABEL_TEXT_SIZE_PX
        }

    val dbLabelPaint =
        Paint().apply {
            color = android.graphics.Color.GRAY
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
            textSize = SpectrumGraphConfig.LABEL_TEXT_SIZE_PX
        }

    // Horizontal grid
    val gridColor = Color.Gray.copy(alpha = SpectrumGraphConfig.GRID_ALPHA)
    val gridStroke = SpectrumGraphConfig.GRID_STROKE.toPx()

    for (db in 0..SpectrumGraphConfig.DB_RANGE step SpectrumGraphConfig.DB_GRID_STEP) {
        // toFloat() matters: Int / Int would be integer division (20 / 100 = 0).
        val y = (db.toFloat() / SpectrumGraphConfig.DB_RANGE) * graphHeight

        drawLine(
            gridColor,
            Offset(x = paddingStart, y = y),
            Offset(x = size.width, y = y),
            strokeWidth = gridStroke
        )

        val text = if (db == 0) "0 dB" else "-$db dB"
        // Center the label on its line; keep the top label (0 dB) from being clipped.
        val baseline = maxOf(
            y + dbLabelPaint.textSize / SpectrumGraphConfig.BASELINE_CENTER_DIVISOR,
            dbLabelPaint.textSize
        )
        drawContext.canvas.nativeCanvas.drawText(
            text,
            paddingStart - SpectrumGraphConfig.DB_LABEL_GAP.toPx(),
            baseline,
            dbLabelPaint
        )
    }

    // Vertical Grid
    for (hz in 0..SpectrumGraphConfig.MAX_LABELED_FREQUENCY_HZ step SpectrumGraphConfig.FREQUENCY_GRID_STEP_HZ) {
        val x = xOf(hz.toDouble())
        drawLine(
            gridColor,
            Offset(x = x, y = 0f),
            Offset(x = x, y = graphHeight),
            strokeWidth = gridStroke
        )

        drawLine(
            Color.Gray,
            Offset(x = x, y = graphHeight),
            Offset(x = x, y = graphHeight + SpectrumGraphConfig.TICK_LENGTH.toPx())
        )

        val text = if (hz == 0) "0" else "${hz / SpectrumGraphConfig.HZ_PER_KHZ}K"
        drawContext.canvas.nativeCanvas.drawText(
            text,
            x,
            size.height - SpectrumGraphConfig.FREQUENCY_LABEL_BOTTOM_OFFSET.toPx(),
            labelPaint
        )
    }

}


@Preview(showBackground = true)
@Composable
fun SpectrumGraphPreview() {
    // Fake data: quiet everywhere (-80 dB), with one loud peak (-10 dB) around bin 46 (~1000 Hz).
    val fakeSpectrum = FloatArray(1024) { k -> if (k in 44..48) -10f else -80f }

    FftGraph(
        fakeSpectrum,
        modifier = Modifier.size(400.dp)
    )

}
