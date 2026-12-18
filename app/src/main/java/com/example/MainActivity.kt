package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.CallPhase
import com.example.ui.SantaCallViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParentSettingsSheet
import com.example.ui.screens.VideoCallScreen
import com.example.ui.theme.PolarMidnight
import com.example.ui.theme.SantaCallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SantaCallTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PolarMidnight
                ) {
                    SantaCallApp()
                }
            }
        }
    }
}

@Composable
private fun SantaCallApp(
    viewModel: SantaCallViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
        viewModel.startVideoCall(hasAudioPermission = hasAudioPermission)
    }

    val audioOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            viewModel.onMicButtonTapped(hasAudioPermission = true)
        } else {
            viewModel.onMicButtonTapped(hasAudioPermission = false)
        }
    }

    Crossfade(
        targetState = uiState.callPhase == CallPhase.HOME,
        animationSpec = tween(320),
        label = "screenTransition"
    ) { isHome ->
        if (isHome) {
            HomeScreen(
                kidProfile = uiState.kidProfile,
                onStartCall = {
                    val missing = buildList {
                        if (!hasCameraPermission) add(Manifest.permission.CAMERA)
                        if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
                    }
                    if (missing.isEmpty()) {
                        viewModel.startVideoCall(hasAudioPermission = hasAudioPermission)
                    } else {
                        callPermissionLauncher.launch(missing.toTypedArray())
                    }
                },
                onOpenParentSetup = viewModel::openParentSheet
            )
        } else {
            VideoCallScreen(
                uiState = uiState,
                hasCameraPermission = hasCameraPermission,
                hasAudioPermission = hasAudioPermission,
                onMicTap = {
                    if (!hasAudioPermission) {
                        audioOnlyLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.onMicButtonTapped(hasAudioPermission = true)
                    }
                },
                onToggleCamera = viewModel::toggleCamera,
                onFlipCamera = viewModel::flipCamera,
                onToggleSubtitles = viewModel::toggleSubtitles,
                onOpenQuickPhrases = viewModel::openPhraseSheet,
                onCloseQuickPhrases = viewModel::closePhraseSheet,
                onSendQuickPhrase = viewModel::sendTypedOrQuickBangla,
                onEndCall = viewModel::endCall,
                onCallAgain = {
                    viewModel.startVideoCall(hasAudioPermission = hasAudioPermission)
                },
                onReturnHome = viewModel::returnHome
            )
        }
    }

    if (uiState.isParentSheetOpen) {
        ParentSettingsSheet(
            currentProfile = uiState.kidProfile,
            onDismiss = viewModel::closeParentSheet,
            onSave = viewModel::saveKidProfile
        )
    }
}
