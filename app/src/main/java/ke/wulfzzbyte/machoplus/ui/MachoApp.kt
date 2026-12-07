package ke.wulfzzbyte.machoplus.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ke.wulfzzbyte.machoplus.core.business.StockRepository

private enum class MachoDestination(val label: String, val marker: String) {
    STOCK("Stock", "S"),
    RECEIVE("Receive", "+"),
    HISTORY("Receipts", "R")
}

@Composable
internal fun MachoApp() {
    val context = LocalContext.current
    val repository = remember { StockRepository(context.applicationContext) }

    var destination by remember { mutableStateOf(MachoDestination.STOCK) }
    var cameraOpen by remember { mutableStateOf(false) }
    var pendingPhotoPath by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var cameraIssue by remember { mutableStateOf<String?>(null) }

    if (cameraOpen) {
        CameraCaptureScreen(
            onPhotoCaptured = { file ->
                cameraOpen = false
                pendingPhotoPath = file.absolutePath
                destination = MachoDestination.RECEIVE
                cameraIssue = null
            },
            onError = { message ->
                cameraIssue = message
                cameraOpen = false
            },
            onClose = { cameraOpen = false }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                MachoDestination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = { destination = item },
                        icon = { Text(item.marker, fontWeight = MaterialTheme.typography.titleMedium.fontWeight) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        when (destination) {
            MachoDestination.STOCK -> InventoryScreen(
                repository = repository,
                refreshKey = refreshKey,
                modifier = Modifier.padding(padding),
                onReceiveStock = { destination = MachoDestination.RECEIVE }
            )
            MachoDestination.RECEIVE -> ReceiveStockScreen(
                repository = repository,
                initialPhotoPath = pendingPhotoPath,
                externalError = cameraIssue,
                modifier = Modifier.padding(padding),
                onTakePhoto = {
                    cameraIssue = null
                    cameraOpen = true
                },
                onSaved = {
                    pendingPhotoPath = null
                    refreshKey += 1
                    destination = MachoDestination.STOCK
                }
            )
            MachoDestination.HISTORY -> ReceiptHistoryScreen(
                repository = repository,
                refreshKey = refreshKey,
                modifier = Modifier.padding(padding)
            )
        }
    }
}
