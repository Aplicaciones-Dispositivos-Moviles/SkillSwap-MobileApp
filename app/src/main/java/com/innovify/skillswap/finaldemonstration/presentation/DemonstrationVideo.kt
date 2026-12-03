package com.innovify.skillswap.finaldemonstration.presentation

import android.Manifest
import android.content.ActivityNotFoundException
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.finaldemonstration.domain.MAX_VIDEO_BYTES
import com.innovify.skillswap.finaldemonstration.domain.MAX_VIDEO_SECONDS
import com.innovify.skillswap.shared.presentation.components.rememberTexts
import com.innovify.skillswap.shared.presentation.theme.Error
import com.innovify.skillswap.shared.presentation.theme.TextSecondary
import com.innovify.skillswap.finaldemonstration.application.FinalDemonstrationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.localDate
import com.innovify.skillswap.shared.presentation.components.OfflineBanner

// US29 · Grabación y subida del video de la demostración final.
// Usa la cámara del sistema (sin dependencias nuevas), pidiendo antes los permisos de cámara y micrófono.
@Composable
fun DemonstrationVideo(viewModel: FinalDemonstrationViewModel, context: Context, nav: NavHostController) {

    val demo = viewModel.demonstration
    // Rutas guardadas con rememberSaveable: la app de cámara puede hacer que Android recree esta pantalla
    var recordingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var videoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    val video = videoPath?.let { File(it) }?.takeIf { it.exists() }
    val tooBig = video != null && video.length() > MAX_VIDEO_BYTES

    // ---------------------------------------------------------------- CÁMARA DE VIDEO
    val record = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val recorded = recordingPath?.let { File(it) }
        if (result.resultCode == Activity.RESULT_OK && recorded != null && recorded.exists() && recorded.length() > 0) {
            videoPath?.let { File(it).delete() } // reemplaza la grabación anterior
            videoPath = recorded.path
        } else {
            recorded?.delete()
        }
        recordingPath = null
    }

    // El video se guarda en cache/demonstrations y se comparte con la cámara por FileProvider
    fun openCamera() {
        val folder = File(context.cacheDir, "demonstrations").apply { mkdirs() }
        val file = File(folder, "demo_${System.currentTimeMillis()}.mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        recordingPath = file.path
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, MAX_VIDEO_SECONDS)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0) // calidad baja: cabe en los 25 MB del backend
            putExtra(MediaStore.EXTRA_SIZE_LIMIT, MAX_VIDEO_BYTES)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        try {
            record.launch(intent)
        } catch (e: ActivityNotFoundException) {
            recordingPath = null
            Toast.makeText(context, context.getString(R.string.video_no_camera_app), Toast.LENGTH_LONG).show()
        }
    }

    val permissions = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.all { it }) {
            openCamera()
        } else {
            Toast.makeText(
                context, context.getString(R.string.video_permissions),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ---------------------------------------------------------------- PANTALLA
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 32.dp, start = 16.dp, end = 24.dp)
    ) {
        ScreenTopBar(title = stringResource(R.string.video_title), onBack = { nav.popBackStack() })
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        Column(modifier = Modifier.padding(start = 8.dp)) {
            if (demo == null || !demo.canUploadVideo()) {
                Text(
                    text = stringResource(R.string.video_schedule_first),
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = { nav.popBackStack() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(52.dp)
                ) { Text(text = stringResource(R.string.common_back)) }
            } else {
                val texts = rememberTexts()
                Text(text = modalityLabel(texts, demo.modality), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.video_instructions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = stringResource(R.string.video_limits, MAX_VIDEO_SECONDS / 60),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                if (demo.hasVideo) {
                    Text(
                        text = stringResource(R.string.video_already_sent, localDate(demo.videoSubmittedAt, texts)),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                OutlinedButton(
                    enabled = !sending,
                    onClick = {
                        val granted = permissions.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (granted) openCamera() else permissionLauncher.launch(permissions)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) { Text(text = stringResource(if (video == null) R.string.video_record else R.string.video_record_again)) }

                if (video != null) {
                    Text(
                        text = stringResource(R.string.video_recorded_size, video.length() / 1048576.0),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    if (tooBig) {
                        Text(
                            text = stringResource(R.string.video_too_big),
                            style = MaterialTheme.typography.bodySmall,
                            color = Error
                        )
                    }
                    Button(
                        enabled = !sending && !tooBig && viewModel.connectivity.isOnline,
                        onClick = {
                            sending = true
                            // La red va en hilo IO (como en la plantilla del profe)
                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                val ok = viewModel.uploadDemonstrationVideo(video)
                                withContext(Dispatchers.Main) {
                                    sending = false
                                    if (ok) {
                                        video.delete()
                                        videoPath = null
                                        Toast.makeText(
                                            context, context.getString(R.string.video_sent), Toast.LENGTH_LONG
                                        ).show()
                                        nav.popBackStack()
                                    } else {
                                        Toast.makeText(context, viewModel.errorMessage, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(52.dp)
                    ) {
                        Text(
                            text = stringResource(
                                when {
                                    sending -> R.string.common_uploading
                                    !viewModel.connectivity.isOnline -> R.string.video_upload_offline
                                    else -> R.string.video_upload
                                }
                            )
                        )
                    }
                    if (sending) {
                        Text(
                            text = stringResource(R.string.video_upload_wait),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }

}
