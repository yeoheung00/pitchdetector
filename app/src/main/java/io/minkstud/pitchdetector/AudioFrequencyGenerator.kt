package io.minkstud.pitchdetector

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioFrequencyGenerator {
    private val sampleRate = 44100 // CD 음질 표준 샘플링 레이트 (Hz)
    private var audioTrack: AudioTrack? = null
    private var playJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    // 실시간으로 변경 가능한 주파수 볼륨 설정값
    @Volatile var targetFrequency: Double = 440.0
    @Volatile var isPlaying: Boolean = false
        private set

    fun start(initialFrequency: Double) {
        if (isPlaying) return
        targetFrequency = initialFrequency
        isPlaying = true

        // 오디오 버퍼 사이즈 계산
        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        // 1. 순정 AudioTrack 오디오 스트림 개방
        audioTrack = AudioTrack(
            AudioManager.STREAM_MUSIC,
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBufferSize,
            AudioTrack.MODE_STREAM
        )

        audioTrack?.play()

        // 2. 백엔드 워커 스레드(코루틴)에서 실시간으로 Sine Wave 수학 파형 생성 후 주입
        playJob = scope.launch {
            val buffer = ShortArray(minBufferSize)
            var sampleIndex = 0.0

            val baseFrequency = targetFrequency // 들리는 소리의 음고 (예: 440Hz)

            while (isActive && isPlaying) {
                for (i in buffer.indices) {
                    val t = sampleIndex / sampleRate

                    // 1. 🔊 귀로 들리는 짱짱한 기본 소리 파형 생성 (기음 + 배음 합성)
                    var stringWave = 0.0
                    for (harmonics in 1..3) {
                        stringWave += (1.0 / harmonics) * Math.sin(2.0 * Math.PI * (baseFrequency * harmonics) * t)
                    }
                    // 클리핑 방지를 위해 기본 파형의 진폭을 0.0 ~ 1.0 범위로 1차 정형화
                    stringWave *= 0.5

                    // 2. 📐 [2초 주기 x축] 주기가 정확히 2초(f = 0.5Hz)인 라디안 계산
                    val x = 2.0 * Math.PI * 0.5 * t

                    // 3. 📊 [볼륨 퍼센트 그래프] 지적하신 대로 오프셋을 더하는 것이 아니라,
                    // y값이 정확히 0.0(무음, 0%) ~ 1.0(최대볼륨, 100%)을 매끄럽게 왕복하도록 가이드 수식 설계
                    val volumePercent = (Math.sin(x) * 0.2) + 1.0

                    // 4. 🎚️ [진폭 변조 실행] 기본 파형에 실시간 볼륨 퍼센트(절댓값 크기)를 다이렉트로 곱해줍니다!
                    // 중심축(0)은 고정된 채 위아래 진폭의 "크기(폭)"만 정확하게 출렁이게 됩니다.
                    val modulatedWave = stringWave * volumePercent

                    // 5. 최종 Short 정수 버퍼 변환 및 안전 마스터 볼륨(0.4) 주입
                    val finalSample = modulatedWave * Short.MAX_VALUE * 0.4
                    buffer[i] = finalSample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

                    sampleIndex++
                }
                audioTrack?.write(buffer, 0, buffer.size)
            }
        }
    }

    // 주파수 실시간 가변 튜닝 펑션
    fun updateFrequency(frequency: Double) {
        targetFrequency = frequency
    }

    fun stop() {
        isPlaying = false
        playJob?.cancel()
        playJob = null

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioTrack = null
    }
}