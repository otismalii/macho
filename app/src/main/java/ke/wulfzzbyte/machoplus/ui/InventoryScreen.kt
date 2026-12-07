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
import ke.wulfzzbyte.machoplus.core.business.InventoryItemRecord
import ke.wulfzzbyte.machoplus.core.business.StockRepository
import ke.wulfzzbyte.machoplus.core.business.StockSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DecimalFormat

@Composable
internal fun InventoryScreen(
    repository: StockRepository,
    refreshKey: Int,
    modifier: Modifier = Modifier,
    onReceiveStock: () -> Unit
) {
    var inventory by remember { mutableStateOf<List<InventoryItemRecord>>(emptyList()) }
    var summary by remember { mutableStateOf(StockSummary(0, 0.0, 0.0, 0)) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(refreshKey) {
        loading = true
        val snapshot = withContext(Dispatchers.IO) {
            repository.getInventory() to repository.getSummary()
        }
        inventory = snapshot.first
        summary = snapshot.second
        loading = false
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Macho+", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Stock overview · saved on this device", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STOCK RECEIVING", style = MaterialTheme.typography.labelMedium)
                Text(
                    "Record deliveries from a photo, then confirm every stock line.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Button(onClick = onReceiveStock) { Text("Receive stock") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("Products", summary.productCount.toString(), Modifier.weight(1f))
            SummaryCard("Receipts", summary.receiptCount.toString(), Modifier.weight(1f))
        }
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Estimated stock value", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("KSh ${money(summary.stockValueKes)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${quantity(summary.totalUnits)} total units · purchase-cost basis",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text("Current inventory", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        when {
            loading -> CircularProgressIndicator()
            inventory.isEmpty() -> Card {
                Text(
                    "No stock recorded yet. Use Receive stock to create your first confirmed receipt.",
                    Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> inventory.forEach { item -> InventoryItemCard(item) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InventoryItemCard(item: InventoryItemRecord) {
    Card(shape = RoundedCornerShape(14.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Last unit cost · KSh ${money(item.unitCostKes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${quantity(item.quantity)} ${item.unit}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun money(value: Double): String = DecimalFormat("#,##0.00").format(value)
private fun quantity(value: Double): String = DecimalFormat("#,##0.##").format(value)
