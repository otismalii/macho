package ke.wulfzzbyte.machoplus.core.business

/** AI observations are provisional; these fields require staff confirmation. */
data class StockIntakeLineDraft(
    val suggestedLabel: String,
    val confirmedProductName: String = "",
    val quantity: String = "",
    val unit: String = "pcs",
    val unitCostKes: String = "",
    val confirmed: Boolean = false
)

data class StockIntakeDraft(
    val capturedAtEpochMs: Long,
    val supplierName: String = "",
    val supplierReference: String = "",
    val notes: String = "",
    val imagePath: String,
    val lines: List<StockIntakeLineDraft> = emptyList(),
    val rawMirageJson: String
)
