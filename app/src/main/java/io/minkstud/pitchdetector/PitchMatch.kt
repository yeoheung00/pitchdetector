package io.minkstud.pitchdetector

import kotlin.math.log2
import kotlin.math.roundToInt

data class TargetNote(
    val name: String,       // 예: "A4", "C#5"
    val frequency: Float,   // 해당 음의 정밀 정해 주파수
    val centsDeviation: Float // 현재 피치와의 오차 (-50.0f ~ +50.0f)
)

object PitchMath {
    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    fun getTargetNote(pitch: Float): TargetNote? {
        if (pitch <= 20f || pitch > 20000f) return null

        // 1. 표준음 A4(440Hz) 기준 몇 반음 떨어져 있는지 계산 (로그 스케일 변환)
        val noteIdx = (12 * log2(pitch / 440.0f)).roundToInt()

        // 2. 가장 가까운 목표 음의 정밀 표준 주파수 역산
        val closestNoteFreq = 440.0f * Math.pow(2.0, noteIdx / 12.0).toFloat()

        // 3. 두 주파수 간의 정밀 센트(Cents) 차이 계산 (반음 1개 = 100센트)
        val centsDeviation = (1200 * log2(pitch / closestNoteFreq)).toFloat()

        // 4. 옥타브 및 음 이름 매핑 (A4가 69번째 미디 노트 번호 기준)
        val midiNumber = noteIdx + 69
        val noteNameIndex = (midiNumber % 12).let { if (it < 0) it + 12 else it }
        val octave = (midiNumber / 12) - 1

        val finalName = "${NOTE_NAMES[noteNameIndex]}$octave"

        // 상하 반음 크기인 -50 ~ +50 센트 영역으로 제한 안전장치
        val clampedCents = centsDeviation.coerceIn(-50f, 50f)

        return TargetNote(finalName, closestNoteFreq, clampedCents)
    }

    // 이름 기반으로 주변 반음 주파수 구하기용 (스케일 라벨링용)
    fun getNeighborFreq(baseFreq: Float, semitoneOffset: Int): Float {
        return (baseFreq * Math.pow(2.0, semitoneOffset / 12.0)).toFloat()
    }
}