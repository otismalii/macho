package ke.wulfzzbyte.machoplus.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ke.wulfzzbyte.machoplus.core.business.StockIntakeDraft
import ke.wulfzzbyte.machoplus.core.business.StockIntakeLineDraft
import ke.wulfzzbyte.machoplus.core.business.StockRepository
import ke.wulfzzbyte.machoplus.core.vision.ImageFiles
import ke.wulfzzbyte.machoplus.core.vision.MirageEngine
import ke.wulfzzbyte.machoplus.core.vision.MirageResultParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun ReceiveStockScreen(
    repository: StockRepository,
    initialPhotoPath: String?,
    externalError: String?,
    modifier: Modifier = Modifier,
    onTakePhoto: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { MirageEngine(context.applicationContext) }

    var photoPath by remember { mutableStateOf(initialPhotoPath) }
    var supplier by remember { mutableStateOf("") }
    var supplierReference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var rawMirageJson by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Choose a delivery photo to begin.") }
    var busy by remember { mutableStateOf(false) }
    var showRaw by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf<StockIntakeLineDraft>() }

    LaunchedEffect(initialPhotoPath) {
        if (initialPhotoPath != null) {
            if (initialPhotoPath != photoPath) {
                photoPath = initialPhotoPath
                rawMirageJson = ""
                lines.clear()
            }
            status = "Photo ready. Analyse it or add stock lines manually."
        }
    }
    LaunchedEffect(externalError) {
        if (!externalError.isNullOrBlank()) status = externalError
    }

    val photo by produceState<Bitmap?>(initialValue = null, photoPath) {
        val selectedPath = photoPath
        value = if (selectedPath == null) null else withContext(Dispatchers.IO) {
            ImageFiles.decodeForPreview(selectedPath)
        }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { ImageFiles.importUri(context, uri) }
                }.onSuccess { file ->
                    photoPath = file.absolutePath
                    rawMirageJson = ""
                    lines.clear()
                    status = "Photo imported. Run Mirage or enter stock lines manually."
                }.onFailure { error ->
                    status = error.message ?: "Could not import this image."
                }
            }
        }
    }

    fun updateLine(index: Int, transform: (StockIntakeLineDraft) -> StockIntakeLineDraft) {
        if (index in lines.indices) lines[index] = transform(lines[index])
    }

    val canSave = !supplier.isBlank() &&
        photoPath != null &&
        lines.isNotEmpty() &&
        lines.all { it.validationError() == null }

    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Receive stock", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                "Photograph a delivery, review every suggestion, then confirm the stock record.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (photo != null) {
                    Image(
                        bitmap = photo!!.asImageBitmap(),
                        contentDescription = "Delivery photo",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Column(
                        Modifier.fillMaxWidth().height(154.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No delivery photo selected", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Use the camera or import an image. Photos stay on this device.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onTakePhoto, modifier = Modifier.weight(1f)) {
                        Text("Open camera")
                    }
                    OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                        Text("Import photo")
                    }
                }
            }
        }

        OutlinedTextField(
            value = supplier,
            onValueChange = { supplier = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Supplier name *") },
            singleLine = true
        )
        OutlinedTextField(
            value = supplierReference,
            onValueChange = { supplierReference = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Delivery note / invoice reference") },
            singleLine = true
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Notes (optional)") },
            minLines = 2
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Detected items", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Mirage observations are suggestions, never stock quantities.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                lines += StockIntakeLineDraft(suggestedLabel = "")
                status = "Manual stock line added."
            }) { Text("Add item") }
        }

        if (photoPath != null) {
            Button(
                enabled = !busy && photo != null,
                onClick = {
                    val image = photo ?: return@Button
                    scope.launch {
                        busy = true
                        status = "Running Mirage locally on this device…"
                        rawMirageJson = ""
                        try {
                            val raw = engine.analyseStockPhoto(image)
                            rawMirageJson = raw
                            val suggestions = MirageResultParser.parseObjects(raw)
                            lines.clear()
                            suggestions.forEach { suggestion ->
                                lines += StockIntakeLineDraft(
                                    suggestedLabel = suggestion.label,
                                    confirmedProductName = suggestion.label,
                                    confidence = suggestion.confidence
                                )
                            }
                            status = if (suggestions.isEmpty()) {
                                "Analysis finished. No object labels were returned; add items manually."
                            } else {
                                "${suggestions.size} observation(s) returned. Enter and confirm each quantity, unit and cost."
                            }
                        } catch (error: Exception) {
                            status = error.message ?: "Mirage analysis failed."
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Analysing…")
                } else {
                    Text("Analyse with Mirage")
                }
            }
        }

        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

        if (lines.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(
                    "No item lines yet. Analyse the photo or add an item manually.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        lines.toList().forEachIndexed { index, line ->
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (line.suggestedLabel.isBlank()) "Manual item ${index + 1}" else "Suggestion ${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { if (index in lines.indices) lines.removeAt(index) }) {
                            Text("Remove")
                        }
                    }
                    if (line.suggestedLabel.isNotBlank()) {
                        Text(
                            buildString {
                                append("Mirage: ")
                                append(line.suggestedLabel)
                                line.confidence?.let {
                                    append(" · ")
                                    append((it * 100).toInt())
                                    append("%")
                                }
                            },
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = line.confirmedProductName,
                        onValueChange = { value ->
                            updateLine(index) { it.copy(confirmedProductName = value, confirmed = false) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Confirmed product name *") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = line.quantity,
                            onValueChange = { value -> updateLine(index) { it.copy(quantity = value, confirmed = false) } },
                            modifier = Modifier.weight(1f),
                            label = { Text("Quantity *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = line.unit,
                            onValueChange = { value -> updateLine(index) { it.copy(unit = value, confirmed = false) } },
                            modifier = Modifier.weight(1f),
                            label = { Text("Unit *") },
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = line.unitCostKes,
                        onValueChange = { value -> updateLine(index) { it.copy(unitCostKes = value, confirmed = false) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cost per unit (KSh) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = line.confirmed,
                            onCheckedChange = { checked ->
                                updateLine(index) { it.copy(confirmed = checked) }
                            }
                        )
                        Text(
                            "I checked the product, quantity, unit and cost",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    line.validationError()?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (rawMirageJson.isNotBlank()) {
            TextButton(onClick = { showRaw = true }) { Text("View raw Mirage response") }
        }

        Button(
            enabled = canSave && !busy,
            onClick = {
                val photoFile = photoPath ?: return@Button
                val draft = StockIntakeDraft(
                    capturedAtEpochMs = System.currentTimeMillis(),
                    supplierName = supplier,
                    supplierReference = supplierReference,
                    notes = notes,
                    imagePath = photoFile,
                    lines = lines.toList(),
                    rawMirageJson = rawMirageJson
                )
                scope.launch {
                    busy = true
                    status = "Saving confirmed stock on this device…"
                    try {
                        withContext(Dispatchers.IO) { repository.saveReceipt(draft) }
                        status = "Receipt saved. Inventory has been updated."
                        lines.clear()
                        supplier = ""
                        supplierReference = ""
                        notes = ""
                        rawMirageJson = ""
                        photoPath = null
                        onSaved()
                    } catch (error: Exception) {
                        status = error.message ?: "Could not save the receipt."
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save confirmed stock")
        }

        Text(
            "Nothing is posted automatically. Product names, quantities, units, costs and supplier details are stored only after your confirmation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
    }

    if (showRaw) {
        AlertDialog(
            onDismissRequest = { showRaw = false },
            confirmButton = { TextButton(onClick = { showRaw = false }) { Text("Close") } },
            title = { Text("Mirage response") },
            text = { Text(rawMirageJson, style = MaterialTheme.typography.bodySmall) }
        )
    }
}
