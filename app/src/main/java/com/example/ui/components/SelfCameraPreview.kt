package com.example.ui.components

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.HearthGold
import com.example.ui.theme.PolarCardElevated
import com.example.ui.theme.PolarCardSurface
import com.example.ui.theme.SnowWhite

private const val TAG = "SelfCameraPreview"

@Composable
fun SelfCameraPreview(
    hasCameraPermission: Boolean,
    isCameraEnabled: Boolean,
    useFrontCamera: Boolean,
    kidLabel: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraUnavailable by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(PolarCardElevated, PolarCardSurface)
                )
            )
            .border(
                width = 1.5.dp,
                color = HearthGold.copy(alpha = 0.65f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (hasCameraPermission && isCameraEnabled && !cameraUnavailable) {
            val previewView = remember(context) {
                PreviewView(context).apply {
                    // COMPATIBLE uses TextureView so rounded corners and overlay badges clip cleanly.
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            LaunchedEffect(useFrontCamera, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener(
                    {
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preferredSelector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            val fallbackSelector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            } else {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            }

                            val selector = when {
                                cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                                cameraProvider.hasCamera(fallbackSelector) -> fallbackSelector
                                else -> null
                            }

                            if (selector == null) {
                                cameraUnavailable = true
                                return@addListener
                            }

                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview
                            )
                            cameraUnavailable = false
                        } catch (e: Exception) {
                            Log.w(TAG, "CameraX bind failed; showing friendly fallback", e)
                            cameraUnavailable = true
                        }
                    },
                    ContextCompat.getMainExecutor(context)
                )
            }

            DisposableEffect(lifecycleOwner) {
                onDispose {
                    try {
                        val future = ProcessCameraProvider.getInstance(context)
                        if (future.isDone) {
                            future.get().unbindAll()
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (!isCameraEnabled) Icons.Rounded.VideocamOff else Icons.Rounded.Face,
                    contentDescription = if (!isCameraEnabled) "Camera off" else "Kid self view",
                    tint = HearthGold,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = when {
                        !isCameraEnabled -> "ক্যামেরা বন্ধ"
                        !hasCameraPermission -> "ক্যামেরা অনুমতি নেই"
                        else -> "সোনামণি"
                    },
                    fontFamily = BengaliFontFamily,
                    fontSize = 11.sp,
                    color = SnowWhite.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // Bottom kid badge inside PiP
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp, start = 6.dp, end = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = kidLabel.ifBlank { "তুমি" },
                fontFamily = BengaliFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = SnowWhite,
                maxLines = 1
            )
        }
    }
}
