package com.ai.rex.ui

import android.Manifest
import android.app.Activity
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.ai.common.base.BaseComposeAct
import com.ai.common.tool.isPermissionGranted
import com.ai.common.tool.requestPermission
import com.ai.common.ui.CommonConfirmDialog
import com.ai.rex.utils.FaceAnalyzer
import com.ai.rex.vm.RppgUiState
import com.ai.rex.vm.RppgViewModel
import java.util.concurrent.Executors

class RPPGAct : BaseComposeAct() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel: RppgViewModel by viewModels()

        setContent {
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    window.statusBarColor = Color(0xFF16213E).toArgb()
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                }
            }
            MaterialTheme(colorScheme = darkColorScheme()) {
                Scaffold(
                    topBar = { RppgTopBar() }
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        RppgScreen(viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RppgTopBar() {
    CenterAlignedTopAppBar(
        title = {
            Text("rPPG 健康检测", color = Color.White)
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color(0xFF16213E)
        )
    )
}

@Composable
fun RppgScreen(viewModel: RppgViewModel) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf((context as? FragmentActivity)?.isPermissionGranted(Manifest.permission.CAMERA) == true)
    }
    val uiState by viewModel.uiState.collectAsState()
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        MeasurementConfirmDialog(
            onCancel = { showConfirmDialog = false },
            onConfirm = {
                showConfirmDialog = false
                viewModel.toggleMeasurement()
            }
        )
    }

    if (!hasPermission) {
        PermissionRequestScreen(
            onRequestPermission = {
                (context as? FragmentActivity)?.requestPermission(Manifest.permission.CAMERA) { granted, _, _ ->
                    if (granted) {
                        hasPermission = true
                    }
                }
            }
        )
        return
    }

    MainContent(
        uiState = uiState,
        viewModel = viewModel,
        onStartClick = {
            if (uiState.isRunning) {
                viewModel.toggleMeasurement()
            } else {
                showConfirmDialog = true
            }
        }
    )
}

@Composable
fun MeasurementConfirmDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    CommonConfirmDialog(
        text = "使用提示\n\n1. 确保光线充足且稳定\n2. 保持面部正对摄像头，距离50-80cm\n3. 检测期间请保持静止，避免说话\n4. 完整检测需要约30秒",
        cancelText = "取消",
        confirmText = "开始检测",
        onCancel = onCancel,
        onConfirm = onConfirm,
        onDismiss = onCancel
    )
}

@Composable
fun PermissionRequestScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("需要摄像头权限")
        Button(onClick = onRequestPermission) {
            Text("授权")
        }
    }
}

@Composable
fun MainContent(
    uiState: RppgUiState,
    viewModel: RppgViewModel,
    onStartClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16213E)) // 深色背景
            .padding(16.dp)
    ) {
        CameraPreviewSection(
            viewModel = viewModel,
            faceDetected = uiState.faceDetected
        )

        Spacer(modifier = Modifier.height(20.dp))

        ControlButtons(
            isRunning = uiState.isRunning,
            onStartClick = onStartClick
        )

        Spacer(modifier = Modifier.height(20.dp))

        MeasurementResults(uiState = uiState)

        Spacer(modifier = Modifier.height(20.dp))

        MeasurementProgress(
            isRunning = uiState.isRunning,
            progress = uiState.progress
        )

        Spacer(modifier = Modifier.height(10.dp))

        WaveformSection(signalData = uiState.signalData)
    }
}

@Composable
fun CameraPreviewSection(viewModel: RppgViewModel, faceDetected: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .background(Color.Black, RoundedCornerShape(16.dp))
            .padding(2.dp)
    ) {
        CameraPreview(viewModel)

        // 人脸状态提示
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .background(
                    if (faceDetected) Color(0xCC00C853) else Color(0xCCFF5252),
                    RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (faceDetected) "✓ 人脸已检测" else "未检测到人脸",
                color = Color.White,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ControlButtons(isRunning: Boolean, onStartClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onStartClick,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                contentColor = Color.White,
                containerColor = if (isRunning) Color(0xFFFF5252) else Color(0xFF00C853)
            )
        ) {
            Text(if (isRunning) "停止" else "开始检测")
        }
    }
}

@Composable
fun MeasurementResults(uiState: RppgUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 心率
        ResultCard(
            title = "心率",
            value = uiState.heartRate,
            unit = "BPM",
            icon = "❤️",
            color = Color(0xFFFF5252),
            modifier = Modifier.weight(1f)
        )
        // 呼吸率
        ResultCard(
            title = "呼吸",
            value = uiState.respirationRate,
            unit = "RPM",
            icon = "🌬️",
            color = Color(0xFF448AFF),
            modifier = Modifier.weight(1f)
        )
        // HRV
        ResultCard(
            title = "HRV",
            value = uiState.hrv,
            unit = "ms",
            icon = "📈",
            color = Color(0xFFFFAB40),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun MeasurementProgress(isRunning: Boolean, progress: Float) {
    if (isRunning) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("测量进度", color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF00E676),
                    trackColor = Color(0xFF333333)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun WaveformSection(signalData: List<Float>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30)),
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        WaveformChart(data = signalData)
    }
}

@Composable
fun ResultCard(
    title: String,
    value: String,
    unit: String,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30)), modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value, fontSize = 24.sp, color = color, fontWeight = FontWeight.Bold
            )
            Text(unit, color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
fun CameraPreview(viewModel: RppgViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build().also {
                        it.setAnalyzer(
                            Executors.newSingleThreadExecutor(),
                            FaceAnalyzer(context = ctx, onRgbExtracted = { r, g, b ->
                                viewModel.addRgbSample(r, g, b)
                            }, onFaceDetected = { detected ->
                                viewModel.onFaceDetected(detected)
                            })
                        )
                    }

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner, cameraSelector, preview, imageAnalyzer
                    )
                } catch (exc: Exception) {
                    exc.printStackTrace()
                }

            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }, modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun WaveformChart(data: List<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        val width = size.width
        val height = size.height
        val step = width / (data.size - 1).coerceAtLeast(1)

        val min = data.minOrNull() ?: 0f
        val max = data.maxOrNull() ?: 1f
        val range = max - min

        val path = Path()

        data.forEachIndexed { index, value ->
            val x = index * step
            val normalizedY = if (range == 0f) 0.5f else (value - min) / range
            val y = height - (normalizedY * height)

            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path, color = Color(0xFFFF5252), style = Stroke(width = 3.dp.toPx())
        )
    }
}