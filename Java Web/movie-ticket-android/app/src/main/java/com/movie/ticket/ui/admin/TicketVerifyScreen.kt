package com.movie.ticket.ui.admin

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.TicketVerifyResult
import com.movie.ticket.ui.components.DividerLine
import com.movie.ticket.ui.components.InfoRow
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import java.util.concurrent.Executors

/**
 * 管理员扫码验票：CameraX 预览 + ML Kit 二维码识别，支持手动输码与核销结果展示。
 */
@Composable
fun TicketVerifyScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "扫码验票", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminVerifyViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminVerifyViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> cameraGranted = granted }

    LaunchedEffect(Unit) {
        if (!cameraGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 核销中或已有结果时暂停识别，避免重复提交
    val scanPaused = state.verifying || state.result != null || state.error != null

    ScreenScaffold(
        title = "扫码验票",
        subtitle = "扫码或输入票号完成核销",
        onBack = onBack,
        actions = {
            if (scanPaused) {
                TextButton(onClick = viewModel::reset) {
                    Text("继续扫码", fontSize = 12.sp, color = CinemaColors.Info)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SurfaceCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cameraGranted) {
                            QrScanner(
                                paused = scanPaused,
                                modifier = Modifier.fillMaxSize(),
                                onCode = { code -> viewModel.verify(code) }
                            )
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .border(2.dp, CinemaColors.Info.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            )
                            if (state.verifying) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = CinemaColors.Info, strokeWidth = 3.dp)
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("需要相机权限才能扫码", fontSize = 13.sp, color = CinemaColors.TextSecondary)
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
                                ) {
                                    Text("授予相机权限", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Text(
                        text = "将观众电子票二维码放入取景框，识别后自动核销；识别失败可在下方手动输入票号。",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            item {
                SurfaceCard {
                    Text(
                        text = "手动输入核销码",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.code,
                            onValueChange = viewModel::onCodeChange,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("票号或二维码内容", fontSize = 12.sp, color = CinemaColors.TextDim) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 13.sp,
                                color = CinemaColors.TextPrimary
                            )
                        )
                        Button(
                            onClick = { viewModel.verify(state.code) },
                            enabled = state.code.isNotBlank() && !state.verifying,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
                        ) {
                            Text("核销", fontSize = 13.sp)
                        }
                    }
                    Text(
                        text = "支持电子票号（如 TK 开头）或二维码内容 MOVIETICKET|票号|座位",
                        fontSize = 9.sp,
                        color = CinemaColors.TextDim,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            state.result?.let { result ->
                item { VerifySuccessCard(result) }
            }

            if (!state.error.isNullOrBlank()) {
                item {
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = CinemaColors.Danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "核销失败",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.Danger
                            )
                        }
                        Text(
                            text = state.error.orEmpty(),
                            fontSize = 12.sp,
                            color = CinemaColors.TextSecondary,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Button(
                            onClick = viewModel::reset,
                            modifier = Modifier.padding(top = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.SurfaceAlt)
                        ) {
                            Text("继续扫码", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (state.history.isNotEmpty()) {
                item { SectionTitle("本次核销记录", "共 ${state.history.size} 张") }
                item {
                    SurfaceCard {
                        state.history.forEachIndexed { index, item ->
                            if (index > 0) DividerLine(Modifier.padding(vertical = 6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = CinemaColors.Success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.movieName ?: "影片"} · ${item.seatCode ?: "-"}",
                                        fontSize = 12.sp,
                                        color = CinemaColors.TextPrimary
                                    )
                                    Text(
                                        text = "${item.ticketNo ?: "-"} · ${item.checkTime.dateTimeText()}",
                                        fontSize = 10.sp,
                                        color = CinemaColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifySuccessCard(result: TicketVerifyResult) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = CinemaColors.Success,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "核销成功",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.Success
            )
        }
        DividerLine(Modifier.padding(vertical = 8.dp))
        InfoRow("票号", result.ticketNo ?: "-")
        InfoRow("影片", result.movieName ?: "-")
        InfoRow("影院", "${result.cinemaName ?: "-"} · ${result.hallName ?: "-"}")
        InfoRow("开场", result.startTime.dateTimeText())
        InfoRow("座位", result.seatCode ?: "-", valueColor = CinemaColors.PriceLight)
        InfoRow("观众", result.username ?: "-")
        InfoRow("核销时间", result.checkTime.dateTimeText(), valueColor = CinemaColors.Success)
    }
}

/**
 * CameraX 预览 + ML Kit 二维码识别。
 * paused 为 true 时仅关闭帧、不识别，避免结果页重复触发核销。
 */
@Composable
private fun QrScanner(
    paused: Boolean,
    modifier: Modifier = Modifier,
    onCode: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pausedState = rememberUpdatedState(paused)
    val onCodeState = rememberUpdatedState(onCode)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128)
                .build()
        )
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null

        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                provider = cameraProvider
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analysisExecutor) { proxy ->
                    if (pausedState.value) {
                        proxy.close()
                    } else {
                        decodeBarcode(proxy, scanner) { raw -> onCodeState.value(raw) }
                    }
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { provider?.unbindAll() }
            analysisExecutor.shutdown()
            scanner.close()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun decodeBarcode(
    proxy: ImageProxy,
    scanner: BarcodeScanner,
    onCode: (String) -> Unit
) {
    val mediaImage = proxy.image
    if (mediaImage == null) {
        proxy.close()
        return
    }
    val input = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
    scanner.process(input)
        .addOnSuccessListener { barcodes ->
            barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let(onCode)
        }
        .addOnCompleteListener { proxy.close() }
}
