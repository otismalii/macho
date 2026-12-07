package ke.wulfzzbyte.machoplus.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.wulfzzbyte.machoplus.core.vision.MirageEngine
import kotlinx.coroutines.launch
import java.io.File

@Composable
internal fun MachoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { MirageEngine(context.applicationContext) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Offline-first · Kenyan retail") }
    var busy by remember { mutableStateOf(false) }
    var cameraOpen by remember { mutableStateOf(false) }
    var supplier by remember { mutableStateOf("") }
    var deliveryRef by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: error("Could not read selected image.")
        }.onSuccess { bitmap -> photo = bitmap; result = null; status = "Photo ready for review" }
            .onFailure { status = it.message ?: "Image import failed" }
    }

    if (cameraOpen) {
        CameraCaptureScreen(onPhotoCaptured = { file: File ->
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap != null) { photo = bitmap; result = null; status = "Camera photo ready for review" }
            else status = "Could not decode captured photo."
            cameraOpen = false
        }, onClose = { cameraOpen = false })
        return
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Macho+", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Visual business assistant", color = MaterialTheme.colorScheme.secondary)
                Text("LOCAL AI  ·  BUILT FOR KENYAN SHOPS", style = MaterialTheme.typography.labelMedium)
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("STOCK RECEIVING", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Photograph a delivery or shelf. Macho+ drafts what it can see; your team confirms the stock record.", style = MaterialTheme.typography.titleMedium)
                    Text("AI detections are not stock counts. Confirm quantities, units and costs manually.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { cameraOpen = true }, modifier = Modifier.weight(1f)) { Text("Open camera") }
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Choose photo") }
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            photo?.let { image ->
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(image.asImageBitmap(), "Selected stock photo", Modifier.fillMaxWidth().height(220.dp))
                        OutlinedTextField(supplier, { supplier = it }, Modifier.fillMaxWidth(), label = { Text("Supplier name (manual)") }, singleLine = true)
                        OutlinedTextField(deliveryRef, { deliveryRef = it }, Modifier.fillMaxWidth(), label = { Text("Delivery note / invoice reference") }, singleLine = true)
                        Button(enabled = !busy, onClick = {
                            scope.launch {
                                busy = true; result = null; status = "Analysing on this device…"
                                try { result = engine.analyseStockPhoto(image); status = "Analysis complete · verify every suggestion" }
                                catch (error: Exception) { status = error.message ?: "Analysis failed" }
                                finally { busy = false }
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            if (busy) CircularProgressIndicator(strokeWidth = 2.dp) else Text("Analyse photo")
                        }
                    }
                }
            }
            result?.let { raw ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Raw Mirage observations", style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        Text(raw, style = MaterialTheme.typography.bodySmall)
                        Text("Observation draft only · not an inventory transaction", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("On-device model", style = MaterialTheme.typography.titleMedium)
                    Text("Embedded Mirage weights + local Cactus runtime", style = MaterialTheme.typography.bodyMedium)
                    Text("The native stub is runtime-disabled until the matching Android ARM64 Cactus library is added. This app does not fabricate demo predictions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
