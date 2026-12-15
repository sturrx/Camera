package com.example.camera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.camera.core.CameraSelector
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.ui.theme.CameraTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CameraTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CameraPermission(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraPermission(modifier: Modifier = Modifier) {
    val cameraPermissionState = rememberPermissionState(
        android.Manifest.permission.CAMERA
    )
    val context = LocalContext.current
    var hasRequestedPermission by rememberSaveable {
        mutableStateOf(false)
    }
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when {
            cameraPermissionState.status.isGranted -> {
                Text("☑️ 權限已允許，可以使用相機！")
                CameraPreview()
            }
            cameraPermissionState.status.shouldShowRationale -> {
                Text("⚠️ 需要相機權限才能自拍及辨識。")
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        hasRequestedPermission = true
                        cameraPermissionState.launchPermissionRequest()
                    }
                ) {
                    Text("再次請求授權")
                }
            }
            else -> {
                if (!hasRequestedPermission) {
                    Button(
                        onClick = {
                            hasRequestedPermission = true
                            cameraPermissionState.launchPermissionRequest()
                        }
                    ) {
                        Text("請求相機權限")
                    }
                } else {
                    // C-2：點擊過請求但 shouldShowRationale 仍為 false -> 代表被「永久拒絕」
                    Text("❌ 相機權限已被永久關閉，請前往系統設定手動開啟。")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            // 開啟手機系統設定頁面
                            val intent = Intent().apply {
                                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                data = Uri.fromParts(
                                    "package",
                                    context.packageName,
                                    null
                                )
                            }
                            context.startActivity(intent)
                        }
                    ) {
                        Text("前往系統設定開啟")
                    }
                }
            }
        }
    }
}

@Composable
fun CameraPreview() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var msg by remember { mutableStateOf("") }
    val cameraController = remember(context,lifecycleOwner) {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
            setImageAnalysisAnalyzer(
                ContextCompat.getMainExecutor(context)
            ) { imageProxy ->
                msg = "解析度: ${imageProxy.width} x ${imageProxy.height}"
                msg += "；旋轉角度： ${imageProxy.imageInfo.rotationDegrees}"
                imageProxy.close()
            }
        }
    }
    DisposableEffect(lifecycleOwner, cameraController) {
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            cameraController.unbind()
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    controller = cameraController
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (msg.isNotEmpty()) {
            Text(
                text = msg,
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .padding(16.dp)
                    .background(Color(0x4a1D1B20))
                    .padding(12.dp)
            )
        }

    }
}