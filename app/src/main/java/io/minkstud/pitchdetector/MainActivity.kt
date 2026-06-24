package io.minkstud.pitchdetector // ⚠️ 본인의 패키지명으로 꼭 유지하세요!

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.minkstud.pitchdetector.ui.theme.PitchDetectorTheme
import kotlinx.coroutines.launch

// ... 상단 패키지 및 임포트 생략 ...
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MainScreen()
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    var currentPitch by remember { mutableStateOf(0.0f) }
    var currentRms by remember { mutableStateOf(0.0f) }

    // 방법2 규격을 적용한 오디오 애널라이저 인스턴스 킵
    val analyzer = remember {
        AudioPitchAnalyzer(
            onPitchDetected = { pitch -> currentPitch = pitch },
            onRmsUpdated = { rms -> currentRms = rms }
        )
    }

    // 생명주기에 맞춰 코루틴 수거 및 마이크 구동 스위치 조작
    LaunchedEffect(Unit) {
        analyzer.startListening()
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 여기에 방금 새로 생성한 커스텀 세로형 튜너 장착!
            VerticalPitchSlider(
                currentPitch = currentPitch,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun hzToNoteName(hz: Float): String {
    if (hz <= 0f) return "대기 중..."
    // 수식: d = 12 * log2(Hz / 440) + 69
    val midi = (12 * (Math.log((hz / 440.0)) / Math.log(2.0)) + 69).toLong()
    val noteNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    if (midi < 0) return "분석 불가"

    val noteIndex = (midi % 12).toInt()
    val octave = (midi / 12) - 1

    return "${noteNames[noteIndex]}$octave"
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainScreenPreview() {
    PitchDetectorTheme {
        MainScreen()
    }
}