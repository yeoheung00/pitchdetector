package io.minkstud.pitchdetector

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VerticalPitchSlider(
    modifier: Modifier = Modifier
) {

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
    // 주파수를 파싱하여 타겟 음계 획득
    val targetNote = remember(currentPitch) { PitchMath.getTargetNote(currentPitch) }

    // 센트 오차 애니메이션 처리 (화면 널뛰기 방지용 뷰어 평활화)
    val animatedCents by animateFloatAsState(
        targetValue = targetNote?.centsDeviation ?: 0f,
        animationSpec = tween(durationMillis = 100),
        label = "CentsAnimation"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (targetNote != null) {
            // 1. 움직이는 눈금판 레이어 (Canvas 사용)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerHeight = size.height / 2f
                val width = size.width

                // 센트 오차당 픽셀 이동 거리 정의 (여기서는 1센트당 4픽셀 이동)
                // 현재 피치가 표준음보다 높으면(+), 음계 판은 '아래쪽'으로 밀려 내려가야 바늘이 상대적으로 위를 가리키게 됨
                val pixelOffsetPerCent = 4f
                val currentYOffset = animatedCents * pixelOffsetPerCent

                // 현재 주파수 기준 위/아래 반음들의 주파수 라벨 위치 계산용
                val centerFreq = targetNote.frequency
                val upperFreq = PitchMath.getNeighborFreq(centerFreq, 1)
                val lowerFreq = PitchMath.getNeighborFreq(centerFreq, -1)

                // --- 눈금 및 텍스트 드로잉 공식 (정확히 반음 차이까지만 매핑) ---

                // [중앙 타겟 음계 선]
                val mainLineY = centerHeight + currentYOffset
                drawLine(Color.Gray, Offset(50f, mainLineY), Offset(width - 50f, mainLineY), strokeWidth = 3f)

                // [윗음 반음 샵 윗선 (+50센트 경계)]
                val upperLineY = centerHeight + currentYOffset - (50f * pixelOffsetPerCent)
                drawLine(Color.DarkGray, Offset(100f, upperLineY), Offset(width - 100f, upperLineY), strokeWidth = 2f)

                // [아래음 반음 플랫 아랫선 (-50센트 경계)]
                val lowerLineY = centerHeight + currentYOffset + (50f * pixelOffsetPerCent)
                drawLine(Color.DarkGray, Offset(100f, lowerLineY), Offset(width - 100f, lowerLineY), strokeWidth = 2f)

                // 미세 보조 눈금 그리기 (10센트 단위 정밀 묘사)
                for (i in -5..5) {
                    if (i == 0) continue
                    val tickY = centerHeight + currentYOffset - (i * 10f * pixelOffsetPerCent)
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.5f),
                        start = Offset(width / 3f, tickY),
                        end = Offset((width / 3f) * 2f, tickY),
                        strokeWidth = 1.5f
                    )
                }
            }

            // 2. 고정 배치될 주석 라벨 배치 (가독성을 위해 캔버스 위에 컴포즈 텍스트 오버레이)
            // 현재 타겟 노드가 움직이는 좌표를 추적하여 동적 텍스트 마킹
            Box(modifier = Modifier.fillMaxSize()) {
                // 이 영역은 정밀 계산 수식 매칭을 위해 좌표 가이드를 입힐 수 있습니다.
            }

            // 3. 실시간 튜닝 정보 노출 디스플레이 (상단부)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = targetNote.name, fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE5A93C))
                Text(text = String.format("%.2f Hz", currentPitch), fontSize = 18.sp, color = Color.Gray)
                Text(
                    text = String.format("%+.1f cents", targetNote.centsDeviation),
                    fontSize = 16.sp,
                    color = if (targetNote.centsDeviation.coerceIn(-5f, 5f) == targetNote.centsDeviation) Color.Green else Color.Red
                )
            }

        } else {
            // 소리가 입력되지 않는 대기 상태 UI
            Text(
                text = "소리를 내어주세요...",
                color = Color.Gray,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 4. ⭐ [정중앙 고정 바늘 인디케이터] 판이 움직여도 얘는 꿈쩍도 안 합니다.
        Canvas(modifier = Modifier.fillMaxWidth().height(40.dp).align(Alignment.Center)) {
            val width = size.width
            val centerY = size.height / 2f

            // 완벽하게 정밀 타격에 성공하면 초록 바늘, 튕겨나가면 황금색 바늘
            val needleColor = if (animatedCents >= -3f && animatedCents <= 3f) Color.Green else Color.Red

            // 왼쪽 조준점 삼각형 화살표
            drawCircle(color = needleColor, radius = 6f, center = Offset(30f, centerY))
            drawLine(color = needleColor, start = Offset(30f, centerY), end = Offset(width - 30f, centerY), strokeWidth = 5f)
            drawCircle(color = needleColor, radius = 6f, center = Offset(width - 30f, centerY))
        }
    }
}