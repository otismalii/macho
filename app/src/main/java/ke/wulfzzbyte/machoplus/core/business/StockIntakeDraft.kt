package ke.wulfzzbyte.machoplus.core.business

/** Mirage detections are provisional; the user must confirm every commercial field. */
data class StockIntakeLineDraft(
    val suggestedLabel: String,
    val confirmedProductName: String = "",
    val quantity: String = "",
    val unit: String = "pcs",
    val unitCostKes: String = "",
    val confirmed: Boolean = false,
    val confidence: Double? = null
) {
    fun validationError(): String? {
        if (!confirmed) return "Confirm the product, quantity, unit and cost."
        if (confirmedProductName.isBlank()) return "Enter the confirmed product name."
        if (unit.isBlank()) return "Enter a unit."
        val amount = quantity.trim().toDoubleOrNull()
            ?: return "Enter a valid quantity."
        if (!amount.isFinite() || amount <= 0.0) return "Quantity must be greater than zero."
        val cost = unitCostKes.trim().toDoubleOrNull()
            ?: return "Enter the unit cost in KSh."
        if (!cost.isFinite() || cost < 0.0) return "Unit cost cannot be negative."
        return null
    }

    fun quantityValue(): Double = quantity.trim().toDouble()
    fun unitCostValue(): Double = unitCostKes.trim().toDouble()
}

data class StockIntakeDraft(
    val capturedAtEpochMs: Long,
    val supplierName: String,
    val supplierReference: String,
    val notes: String,
    val imagePath: String,
    val lines: List<StockIntakeLineDraft>,
    val rawMirageJson: String
)
