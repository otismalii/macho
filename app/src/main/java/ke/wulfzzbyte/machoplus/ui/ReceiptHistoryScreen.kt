package ke.wulfzzbyte.machoplus.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.wulfzzbyte.machoplus.core.business.ReceiptHistoryRecord
import ke.wulfzzbyte.machoplus.core.business.StockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ReceiptHistoryScreen(
    repository: StockRepository,
    refreshKey: Int,
    modifier: Modifier = Modifier
) {
    var receipts by remember { mutableStateOf<List<ReceiptHistoryRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(refreshKey) {
        loading = true
        receipts = withContext(Dispatchers.IO) { repository.getRecentReceipts() }
        loading = false
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Receipt history", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(
            "The latest 100 stock receipts stored on this phone.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        when {
            loading -> CircularProgressIndicator()
            receipts.isEmpty() -> Card {
                Text(
                    "No receipts saved yet.",
                    Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> receipts.forEach { receipt -> ReceiptCard(receipt) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ReceiptCard(receipt: ReceiptHistoryRecord) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(receipt.supplierName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(formatDate(receipt.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (receipt.supplierReference.isNotBlank()) {
                Text("Ref: ${receipt.supplierReference}", style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${receipt.lineCount} item line(s)", style = MaterialTheme.typography.bodyMedium)
                Text("KSh ${DecimalFormat("#,##0.00").format(receipt.totalKes)}", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(timestamp))
