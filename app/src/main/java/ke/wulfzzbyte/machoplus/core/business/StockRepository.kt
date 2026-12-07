package ke.wulfzzbyte.machoplus.core.business

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

internal data class InventoryItemRecord(
    val productName: String,
    val unit: String,
    val quantity: Double,
    val unitCostKes: Double,
    val updatedAt: Long
)

internal data class ReceiptHistoryRecord(
    val id: Long,
    val createdAt: Long,
    val supplierName: String,
    val supplierReference: String,
    val imagePath: String,
    val lineCount: Int,
    val totalKes: Double
)

internal data class StockSummary(
    val productCount: Int,
    val totalUnits: Double,
    val stockValueKes: Double,
    val receiptCount: Int
)

/** A device-local ledger. No network or remote database is used. */
internal class StockRepository(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE receipts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                created_at INTEGER NOT NULL,
                supplier_name TEXT NOT NULL,
                supplier_reference TEXT NOT NULL,
                notes TEXT NOT NULL,
                image_path TEXT NOT NULL,
                mirage_json TEXT NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE receipt_lines (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                receipt_id INTEGER NOT NULL REFERENCES receipts(id) ON DELETE CASCADE,
                product_name TEXT NOT NULL,
                quantity REAL NOT NULL CHECK(quantity > 0),
                unit TEXT NOT NULL,
                unit_cost_kes REAL NOT NULL CHECK(unit_cost_kes >= 0)
            )"""
        )
        db.execSQL(
            """CREATE TABLE inventory (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_name TEXT NOT NULL COLLATE NOCASE,
                unit TEXT NOT NULL COLLATE NOCASE,
                quantity REAL NOT NULL CHECK(quantity >= 0),
                unit_cost_kes REAL NOT NULL CHECK(unit_cost_kes >= 0),
                updated_at INTEGER NOT NULL,
                UNIQUE(product_name, unit)
            )"""
        )
        db.execSQL("CREATE INDEX idx_receipts_created_at ON receipts(created_at DESC)")
        db.execSQL("CREATE INDEX idx_receipt_lines_receipt_id ON receipt_lines(receipt_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Never silently drop the local ledger. Future schema changes need explicit migrations.
    }

    fun saveReceipt(draft: StockIntakeDraft): Long {
        require(draft.supplierName.isNotBlank()) { "Supplier name is required." }
        require(draft.imagePath.isNotBlank() && File(draft.imagePath).isFile) {
            "A saved delivery photo is required."
        }
        require(draft.lines.isNotEmpty()) { "Add at least one stock line." }
        draft.lines.forEachIndexed { index, line ->
            require(line.validationError() == null) {
                "Line ${index + 1}: ${line.validationError()}"
            }
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            val timestamp = draft.capturedAtEpochMs
            val receipt = ContentValues().apply {
                put("created_at", timestamp)
                put("supplier_name", draft.supplierName.trim())
                put("supplier_reference", draft.supplierReference.trim())
                put("notes", draft.notes.trim())
                put("image_path", draft.imagePath)
                put("mirage_json", draft.rawMirageJson)
            }
            val receiptId = db.insertOrThrow("receipts", null, receipt)

            draft.lines.forEach { line ->
                val name = line.confirmedProductName.trim()
                val unit = line.unit.trim()
                val quantity = line.quantityValue()
                val unitCost = line.unitCostValue()

                val lineValues = ContentValues().apply {
                    put("receipt_id", receiptId)
                    put("product_name", name)
                    put("quantity", quantity)
                    put("unit", unit)
                    put("unit_cost_kes", unitCost)
                }
                db.insertOrThrow("receipt_lines", null, lineValues)

                var existingId: Long? = null
                var existingQuantity = 0.0
                db.query(
                    "inventory",
                    arrayOf("id", "quantity"),
                    "product_name = ? AND unit = ?",
                    arrayOf(name, unit),
                    null,
                    null,
                    null,
                    "1"
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        existingId = cursor.getLong(0)
                        existingQuantity = cursor.getDouble(1)
                    }
                }

                val inventoryValues = ContentValues().apply {
                    put("product_name", name)
                    put("unit", unit)
                    put("quantity", existingQuantity + quantity)
                    put("unit_cost_kes", unitCost)
                    put("updated_at", timestamp)
                }
                if (existingId == null) {
                    db.insertOrThrow("inventory", null, inventoryValues)
                } else {
                    db.update(
                        "inventory",
                        inventoryValues,
                        "id = ?",
                        arrayOf(existingId.toString())
                    )
                }
            }

            db.setTransactionSuccessful()
            return receiptId
        } finally {
            db.endTransaction()
        }
    }

    fun getInventory(): List<InventoryItemRecord> {
        val result = mutableListOf<InventoryItemRecord>()
        readableDatabase.rawQuery(
            """SELECT product_name, unit, quantity, unit_cost_kes, updated_at
               FROM inventory ORDER BY product_name COLLATE NOCASE""",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += InventoryItemRecord(
                    productName = cursor.getString(0),
                    unit = cursor.getString(1),
                    quantity = cursor.getDouble(2),
                    unitCostKes = cursor.getDouble(3),
                    updatedAt = cursor.getLong(4)
                )
            }
        }
        return result
    }

    fun getSummary(): StockSummary {
        val totals = readableDatabase.rawQuery(
            """SELECT COUNT(*), COALESCE(SUM(quantity), 0),
                      COALESCE(SUM(quantity * unit_cost_kes), 0)
               FROM inventory""",
            null
        ).use { cursor ->
            cursor.moveToFirst()
            Triple(cursor.getInt(0), cursor.getDouble(1), cursor.getDouble(2))
        }
        val receiptCount = readableDatabase.rawQuery("SELECT COUNT(*) FROM receipts", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        return StockSummary(totals.first, totals.second, totals.third, receiptCount)
    }

    fun getRecentReceipts(): List<ReceiptHistoryRecord> {
        val result = mutableListOf<ReceiptHistoryRecord>()
        readableDatabase.rawQuery(
            """SELECT r.id, r.created_at, r.supplier_name, r.supplier_reference,
                      r.image_path, COUNT(l.id), COALESCE(SUM(l.quantity * l.unit_cost_kes), 0)
               FROM receipts r
               LEFT JOIN receipt_lines l ON l.receipt_id = r.id
               GROUP BY r.id
               ORDER BY r.created_at DESC
               LIMIT 100""",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += ReceiptHistoryRecord(
                    id = cursor.getLong(0),
                    createdAt = cursor.getLong(1),
                    supplierName = cursor.getString(2),
                    supplierReference = cursor.getString(3),
                    imagePath = cursor.getString(4),
                    lineCount = cursor.getInt(5),
                    totalKes = cursor.getDouble(6)
                )
            }
        }
        return result
    }

    companion object {
        private const val DATABASE_NAME = "macho_stock.db"
        private const val DATABASE_VERSION = 1
    }
}
