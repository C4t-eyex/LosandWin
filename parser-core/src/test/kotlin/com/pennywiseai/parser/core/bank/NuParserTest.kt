package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.test.ExpectedTransaction
import com.pennywiseai.parser.core.test.ParserTestCase
import com.pennywiseai.parser.core.test.ParserTestUtils
import com.pennywiseai.parser.core.test.SimpleTestCase
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal

class NuParserTest {

    @TestFactory
    fun `nu parser handles app notifications`(): List<DynamicTest> {
        val parser = NuParser()
        val testCases = listOf(
            ParserTestCase(
                name = "Bre-B money received",
                message = "Recibiste 1,00 en tu cuenta\nTe llegó dinero de NOMBRE EJEMPLO APELLIDO con tu llave.",
                sender = "Nu",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "NOMBRE EJEMPLO APELLIDO"
                )
            ),
            ParserTestCase(
                name = "Amount with thousands dots and decimal comma",
                message = "Recibiste \$100.000,50 en tu cuenta\nTe llegó dinero de NOMBRE EJEMPLO APELLIDO con tu llave.",
                sender = "Nu",
                expected = ExpectedTransaction(
                    amount = BigDecimal("100000.50"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "NOMBRE EJEMPLO APELLIDO"
                )
            ),
            ParserTestCase(
                name = "Money sent shows the masked name of the recipient",
                message = "Enviaste \$1.000,00\nLe enviaste a Nom***** Ape**** Ejem***** en su cuenta de Bancolombia.",
                sender = "Nu",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1000.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Nom***** Ape**** Ejem*****"
                )
            ),
            ParserTestCase(
                name = "Approved credit card purchase",
                message = "Compra aprobada por \$44.000,00\nTu compra en COMERCIO EJEMPLO 12 por \$44.000,00 con tu tarjeta terminada en 1234 ha sido APROBADA.",
                sender = "Nu",
                expected = ExpectedTransaction(
                    amount = BigDecimal("44000.00"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "COMERCIO EJEMPLO 12",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Google Wallet payment with the Nu card",
                message = "COMERCIO EJEMPLO 12\nCOP 44,000 con Nu Mastercard Platinum ••1234",
                sender = "Google Wallet",
                expected = ExpectedTransaction(
                    amount = BigDecimal("44000"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "COMERCIO EJEMPLO 12",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Google Wallet with another bank's card is ignored",
                message = "COMERCIO EJEMPLO\nCOP 44,000 con Mastercard Black ••1234",
                sender = "Google Wallet",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Declined purchase is not a transaction",
                message = "Compra rechazada por \$44.000,00\nTu compra en COMERCIO EJEMPLO por \$44.000,00 con tu tarjeta terminada en 1234 ha sido RECHAZADA.",
                sender = "Nu",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Promotional text is not a transaction",
                message = "Activa tus beneficios Nu Plus",
                sender = "Nu",
                shouldParse = false
            )
        )

        val handleCases = listOf(
            "Nu" to true,
            "85954" to false,
            "890505" to false
        )

        return ParserTestUtils.runTestSuite(parser, testCases, handleCases, "Nu Parser Tests")
    }

    @TestFactory
    fun `factory routes nu alias`(): List<DynamicTest> =
        ParserTestUtils.runFactoryTestSuite(
            listOf(
                SimpleTestCase(
                    bankName = "Nu",
                    sender = "Nu",
                    currency = "COP",
                    message = "Recibiste 1,00 en tu cuenta\nTe llegó dinero de NOMBRE EJEMPLO APELLIDO con tu llave.",
                    expected = ExpectedTransaction(BigDecimal("1.00"), "COP", TransactionType.INCOME)
                )
            ),
            "Nu factory routing"
        )
}
