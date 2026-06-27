package io.minkstud.pitchdetector

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun FrequencyGeneratorScreen(modifier: Modifier = Modifier) {
    // 오디오 생성기 인스턴스를 리렌더링 시 파괴되지 않게 킵 (React의 useRef 느낌)
    val generator = remember { AudioFrequencyGenerator() }

    var frequency by remember { mutableStateOf(440f) } // 기본값 A4 (440Hz)
    var isSoundOn by remember { mutableStateOf(false) }

    // 🚨 내비게이션 탭을 이동하여 이 화면을 벗어날 때 소리가 계속 나면 안 되므로
    // 컴포넌트가 언마운트(onDispose)될 때 강제로 사운드 트랙을 안전하게 파괴합니다.
    DisposableEffect(Unit) {
        onDispose {
            generator.stop()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "주파수 발생기",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(40.dp))

        // 실시간 주파수 수치 수식 출력 디스플레이
        Text(
            text = String.format("%.1f Hz", frequency),
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // 주파수 수치에 맞는 음명 추출 (기존에 정의해두신 함수 활용 가능)
        Text(
            text = PitchMath.getTargetNote(frequency)?.name ?: "none",
            fontSize = 24.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(40.dp))

        // 🎚️ 주파수 가변 제어 슬라이더 (가청 주파수 대역 중 100Hz ~ 1000Hz 범위 지정)
        Slider(
            value = frequency,
            onValueChange = { newValue ->
                frequency = newValue
                // 사용자가 슬라이더를 드래그하는 즉시 엔진의 주파수를 실시간 튜닝
                if (isSoundOn) {
                    generator.updateFrequency(newValue.toDouble())
                }
            },
            valueRange = 100f..1000f,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // 🔊 재생 / 정지 거대 메인 스위치 버튼
        Button(
            onClick = {
                if (isSoundOn) {
                    generator.stop()
                    isSoundOn = false
                } else {
                    generator.start(frequency.toDouble())
                    isSoundOn = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSoundOn) Color.Red else MaterialTheme.colorScheme.secondary
            )
        ) {
            Text(
                text = if (isSoundOn) "소리 정지 (STOP)" else "소리 출력 (PLAY)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}