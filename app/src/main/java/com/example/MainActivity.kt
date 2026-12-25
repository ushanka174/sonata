package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SonataAppRoot
import com.example.ui.SonataViewModel
import com.example.ui.theme.SonataTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SonataViewModel by viewModels {
        SonataViewModel.Factory((application as SonataApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { results ->
                val granted = results[audioPermission] == true
                viewModel.onPermissionStatusChanged(granted)
                if (granted) {
                    viewModel.rescanDeviceLibrary(silent = false)
                } else {
                    viewModel.emitToast("Audio permission denied — use Import to pick files anytime")
                }
            }

            val importAudioLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.importAudioFiles(uris)
                }
            }

            LaunchedEffect(Unit) {
                val alreadyGranted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    audioPermission,
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onPermissionStatusChanged(alreadyGranted)
            }

            SonataTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                SonataAppRoot(
                    viewModel = viewModel,
                    onRequestPermissionAndScan = {
                        val granted = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            audioPermission,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.onPermissionStatusChanged(true)
                            viewModel.rescanDeviceLibrary(silent = false)
                        } else {
                            val toRequest = buildList {
                                add(audioPermission)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }.toTypedArray()
                            permissionLauncher.launch(toRequest)
                        }
                    },
                    onImportAudio = {
                        importAudioLauncher.launch(arrayOf("audio/*"))
                    },
                )
            }
        }
    }
}
