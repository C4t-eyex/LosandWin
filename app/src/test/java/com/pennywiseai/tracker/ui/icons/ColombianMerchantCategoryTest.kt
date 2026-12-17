package com.pennywiseai.tracker.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Test

class ColombianMerchantCategoryTest {
    @Test
    fun merchantsGetACategory() {
        mapOf(
            "Steamgames.com 4259522" to "Entertainment",
            "Primax La 80" to "Transportation",
            "Colombiana De Cines Sa" to "Entertainment",
            "Comunicacion Celular Sa Comcel" to "Bills & Utilities",
            "Empresas Publicas De Medellin" to "Bills & Utilities",
            "Jeronimo Martins Col" to "Groceries",
            "Mercpago*mercadolibr" to "Shopping",
            "Mercado Pago*cruzver" to "Healthcare",
        ).forEach { (merchant, category) ->
            assertEquals(merchant, category, CategoryMapping.getCategory(merchant))
        }
    }
}
