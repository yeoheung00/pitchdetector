package io.minkstud.pitchdetector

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.minkstud.pitchdetector.ui.theme.PitchDetectorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PitchDetectorTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current

    // 1. 🚨 [핵심 크랙] 마이크 권한 허용 상태를 추적하는 상태 선언
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    // 2. 🚨 [핵심 크랙] 리액트의 권한 요청 콜백 함수 같은 허가 가이드 장치
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
    }

    // 앱이 처음 켜질 때 권한이 없다면 자동으로 허용 팝업을 띄웁니다.
    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // 화면 꺼짐 방지
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Mic, contentDescription = "Detect") },
                    selected = currentRoute == "detector" || currentRoute == null, // 초기 널 처리 대응
                    onClick = {
                        if (currentRoute != "detector") {
                            navController.navigate("detector") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.VolumeUp, contentDescription = "Generator") },
                    selected = currentRoute == "example",
                    onClick = {
                        if (currentRoute != "example") {
                            navController.navigate("example") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        // 3. ⚠️ [잠재적 버그 수정] 기존 Column을 Box로 바꾸어 화면 크기를 꽉 채우도록 정비
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 마이크 권한이 최종 획득되었을 때만 실제 화면을 띄워 마이크를 작동시킵니다.
            if (hasMicPermission) {
                NavHost(
                    navController = navController,
                    startDestination = "detector",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("detector") {
                        VerticalPitchSlider(modifier = Modifier.fillMaxSize())
                    }
                    composable("example") {
                        FrequencyGeneratorScreen(modifier = Modifier.fillMaxSize())
                    }
                }
            } else {
                // 권한 거부 시 안내 메시지 뷰어
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("마이크 권한이 필요합니다.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Text("권한 허용하기")
                    }
                }
            }
        }
    }
}