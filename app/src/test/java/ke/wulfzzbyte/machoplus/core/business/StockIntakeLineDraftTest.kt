package ke.wulfzzbyte.machoplus.core.business

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StockIntakeLineDraftTest {
    @Test
    fun unconfirmedSuggestionCannotBeSaved() {
        val line = StockIntakeLineDraft(
            suggestedLabel = "Cooking oil",
            confirmedProductName = "Cooking oil",
            quantity = "12",
            unit = "bottles",
            unitCostKes = "240"
        )
        assertEquals(
            "Confirm the product, quantity, unit and cost.",
            line.validationError()
        )
    }

    @Test
    fun zeroQuantityIsRejected() {
        val line = StockIntakeLineDraft(
            suggestedLabel = "Sugar",
            confirmedProductName = "Sugar",
            quantity = "0",
            unit = "kg",
            unitCostKes = "180",
            confirmed = true
        )
        assertEquals("Quantity must be greater than zero.", line.validationError())
    }

    @Test
    fun confirmedManualLinePassesValidation() {
        val line = StockIntakeLineDraft(
            suggestedLabel = "",
            confirmedProductName = "Rice",
            quantity = "25",
            unit = "kg",
            unitCostKes = "165.50",
            confirmed = true
        )
        assertNull(line.validationError())
    }

    @Test
    fun negativeUnitCostIsRejected() {
        val line = StockIntakeLineDraft(
            suggestedLabel = "Rice",
            confirmedProductName = "Rice",
            quantity = "2",
            unit = "kg",
            unitCostKes = "-1",
            confirmed = true
        )
        assertEquals("Unit cost cannot be negative.", line.validationError())
    }
}
