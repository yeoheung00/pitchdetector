package io.minkstud.pitchdetector

import android.util.Log
import be.tarsos.dsp.AudioDispatcher
import be.tarsos.dsp.io.android.AudioDispatcherFactory
import be.tarsos.dsp.pitch.PitchDetectionHandler
import be.tarsos.dsp.pitch.PitchProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

class AudioPitchAnalyzer(private val onPitchDetected: (Float) -> Unit, private val onRmsUpdated: (Float) -> Unit) {
    private var dispatcher: AudioDispatcher? = null

    suspend fun startListening() = withContext(Dispatchers.IO) {
        val sampleRate = 44100
        val bufferSize = 4096
        val overlap = 2048
        val amplitudeThreshold = 0.015f

        try {
            dispatcher = AudioDispatcherFactory.fromDefaultMicrophone(sampleRate, bufferSize, overlap)

            val pdh = PitchDetectionHandler { pitchDetectionResult, audioEvent ->
                val pitch = pitchDetectionResult.pitch
                val buffer = audioEvent.floatBuffer
                val rms = calculateRMS(buffer)
                onRmsUpdated(rms)
                if (pitch != -1f && rms >= amplitudeThreshold) {
                    onPitchDetected(pitch)
                }
            }

            val pitchProcessor = PitchProcessor(
                PitchProcessor.PitchEstimationAlgorithm.YIN,
                sampleRate.toFloat(),
                bufferSize,
                pdh
            )

            dispatcher?.addAudioProcessor(pitchProcessor)

            dispatcher?.run()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun calculateRMS(buffer: FloatArray): Float{
        var sum = 0.0f
        for (sample in buffer) sum += sample * sample
        val numSamples = buffer.size
        return if (numSamples > 0) sqrt(sum / numSamples) else 0.0f
    }

    fun stopListening() {
        dispatcher?.stop()
        dispatcher = null
    }
}