package com.example

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Track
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
            var pendingDeleteTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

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

            val deleteResultLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult(),
            ) { result ->
                val pending = pendingDeleteTracks
                pendingDeleteTracks = emptyList()
                if (result.resultCode == Activity.RESULT_OK && pending.isNotEmpty()) {
                    val count = pending.size
                    viewModel.finalizeTracksRemoved(
                        tracks = pending,
                        message = if (count == 1) "Deleted 1 song" else "Deleted $count songs",
                    )
                } else if (pending.isNotEmpty()) {
                    viewModel.emitToast("Delete canceled")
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
                    onDeleteDeviceTracks = { tracks ->
                        val deviceTracks = tracks.filter { it.id.startsWith("ms_") }
                        val nonDeviceTracks = tracks.filterNot { it.id.startsWith("ms_") }
                        if (deviceTracks.isEmpty()) {
                            viewModel.finalizeTracksRemoved(nonDeviceTracks)
                        } else {
                            val uris = deviceTracks.map { Uri.parse(it.uri) }
                            when {
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                                    runCatching {
                                        val pi = MediaStore.createDeleteRequest(contentResolver, uris)
                                        pendingDeleteTracks = tracks
                                        deleteResultLauncher.launch(
                                            IntentSenderRequest.Builder(pi.intentSender).build(),
                                        )
                                    }.onFailure {
                                        viewModel.emitToast("Could not request deletion for selected files")
                                    }
                                }
                                Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                                    val deleted = mutableListOf<Track>()
                                    var recoverable: RecoverableSecurityException? = null
                                    for (t in deviceTracks) {
                                        try {
                                            val rows = contentResolver.delete(Uri.parse(t.uri), null, null)
                                            if (rows > 0) deleted.add(t)
                                        } catch (e: RecoverableSecurityException) {
                                            recoverable = e
                                            break
                                        } catch (_: Exception) {
                                            // Skip unreadable entry
                                        }
                                    }
                                    if (deleted.isNotEmpty()) {
                                        viewModel.finalizeTracksRemoved(deleted + nonDeviceTracks)
                                    }
                                    if (recoverable != null) {
                                        pendingDeleteTracks = deviceTracks.filterNot { it in deleted }
                                        deleteResultLauncher.launch(
                                            IntentSenderRequest.Builder(
                                                recoverable.userAction.actionIntent.intentSender,
                                            ).build(),
                                        )
                                    }
                                }
                                else -> {
                                    val deleted = deviceTracks.filter { t ->
                                        runCatching {
                                            contentResolver.delete(Uri.parse(t.uri), null, null) > 0
                                        }.getOrDefault(false)
                                    }
                                    viewModel.finalizeTracksRemoved(deleted + nonDeviceTracks)
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
