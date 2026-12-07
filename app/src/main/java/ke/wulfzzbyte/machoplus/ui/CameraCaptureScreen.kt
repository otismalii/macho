package ke.wulfzzbyte.machoplus.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import ke.wulfzzbyte.machoplus.core.vision.ImageFiles
import java.io.File

@Composable
internal fun CameraCaptureScreen(
    onPhotoCaptured: (File) -> Unit,
    onError: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var ready by remember { mutableStateOf(false) }
    var issue by remember { mutableStateOf<String?>(null) }
    var permitted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permitted = granted
        issue = if (granted) null else "Camera permission was not granted. You can retry below."
    }

    LaunchedEffect(Unit) {
        if (!permitted) requestPermission.launch(Manifest.permission.CAMERA)
    }

    DisposableEffect(permitted, previewView, owner) {
        var provider: ProcessCameraProvider? = null
        var disposed = false

        if (permitted) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    val cameraProvider = future.get()
                    if (disposed) {
                        cameraProvider.unbindAll()
                        return@addListener
                    }
                    provider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val photoCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        owner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        photoCapture
                    )
                    capture = photoCapture
                    ready = true
                    issue = null
                } catch (error: Exception) {
                    issue = "Camera could not start: ${error.message ?: "unknown error"}"
                }
            }, ContextCompat.getMainExecutor(context))
        }

        onDispose {
            disposed = true
            provider?.unbindAll()
            capture = null
            ready = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (permitted) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        }
        Column(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            issue?.let { Text(it) }
            if (!permitted) {
                Button(onClick = { requestPermission.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow camera")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    enabled = ready && capture != null,
                    onClick = { savePhoto(context, capture, onPhotoCaptured, onError) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Capture photo")
                }
            }
        }
    }
}

private fun savePhoto(
    context: Context,
    capture: ImageCapture?,
    onSaved: (File) -> Unit,
    onError: (String) -> Unit
) {
    val imageCapture = capture ?: return
    val photo = ImageFiles.cameraDestination(context)
    val output = ImageCapture.OutputFileOptions.Builder(photo).build()
    imageCapture.takePicture(
        output,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                onSaved(photo)
            }

            override fun onError(exception: ImageCaptureException) {
                photo.delete()
                onError(exception.message ?: "Camera capture failed.")
            }
        }
    )
}
