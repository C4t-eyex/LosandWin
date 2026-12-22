package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.test.ExpectedTransaction
import com.pennywiseai.parser.core.test.ParserTestCase
import com.pennywiseai.parser.core.test.ParserTestUtils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal

class UalaParserTest {

    @TestFactory
    fun `uala parser handles current sms shapes`(): List<DynamicTest> {
        val parser = UalaParser()

        val testCases = listOf(
            ParserTestCase(
                name = "App notification: money received",
                message = "¡Recibiste \$1,00!\nDe NOMBRE EJEMPLO APELLIDO.",
                sender = "Ualá",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "NOMBRE EJEMPLO APELLIDO"
                )
            ),
            ParserTestCase(
                name = "App notification: amount with thousands dots",
                message = "¡Recibiste \$12.500,50!\nDe NOMBRE EJEMPLO APELLIDO.",
                sender = "Ualá",
                expected = ExpectedTransaction(
                    amount = BigDecimal("12500.50"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "NOMBRE EJEMPLO APELLIDO"
                )
            ),
            ParserTestCase(
                name = "Card purchase in Colombia",
                message = "Ualá Pagaste \$18500 en TIENDA EJEMPLO                BOGOTA        COL 🏦",
                sender = "890809",
                expected = ExpectedTransaction(
                    amount = BigDecimal("18500"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "TIENDA EJEMPLO",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "Card purchase abroad is still charged in COP",
                message = "Ualá Pagaste \$10100 en Streaming Ejemplo                STOCKHOLM     SWE 🏦",
                sender = "890200",
                expected = ExpectedTransaction(
                    amount = BigDecimal("10100"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Streaming Ejemplo",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "Interest credit",
                message = "Ualá Recibiste \$18.7 como abono de interés a tu cuenta 💰",
                sender = "890505",
                expected = ExpectedTransaction(
                    amount = BigDecimal("18.7"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Intereses Ualá",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "Cashback",
                message = "Ualá Devolvimos \$180.19 a tu Ualá 💸",
                sender = "890809",
                expected = ExpectedTransaction(
                    amount = BigDecimal("180.19"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Devolución Ualá"
                )
            ),
            ParserTestCase(
                name = "Purchase refund",
                message = "Ualá - Devolvimos \$2000 Por tu compra en TIENDA EJEMPLO                BOGOTA        COL.",
                sender = "890505",
                expected = ExpectedTransaction(
                    amount = BigDecimal("2000"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "TIENDA EJEMPLO"
                )
            ),
            ParserTestCase(
                name = "PSE top-up",
                message = "¡Tu recarga por PSE está lista! 💰 Realizaste una recarga por \$150000 a tu cuenta Ualá.",
                sender = "890509",
                expected = ExpectedTransaction(
                    amount = BigDecimal("150000"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Recarga PSE"
                )
            ),
            ParserTestCase(
                name = "Declined purchase is not a transaction",
                message = "Ualá - Se rechazó tu compra en TIENDA EJEMPLO                BOGOTA        COL 😞 Consigna a tu Ualá e intenta nuevamente.",
                sender = "890809",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Password change is not a transaction",
                message = "Ualá Cambiaste tu clave de ingreso Ualá 🔒",
                sender = "890505",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Another brand's OTP on a shared short code is not Ualá",
                message = "Tu codigo de verificacion de App Ejemplo es: 1234. No lo compartas.",
                sender = "890809",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Another brand's payment on a shared short code is not Ualá",
                message = "Tienda Ejemplo: Pagaste \$5000 en tu pedido 123.",
                sender = "890200",
                shouldParse = false
            )
        )

        val handleCases = listOf(
            "890505" to true,
            "890509" to true,
            "890200" to true,
            "890809" to true,
            "Ualá" to true,
            "85954" to false,
            "UNKNOWN" to false
        )

        return ParserTestUtils.runTestSuite(parser, testCases, handleCases, "Ualá Parser Tests")
    }

    @Test
    fun `factory routes ualá sms and leaves other brands on shared short codes`() {
        val purchase = "Ualá Pagaste \$18500 en TIENDA EJEMPLO                BOGOTA        COL 🏦"
        for (sender in listOf("890505", "890509", "890200", "890809")) {
            assertEquals("Ualá", BankParserFactory.parse(purchase, sender, 0L)?.bankName, sender)
        }
        assertNull(BankParserFactory.parse("Tu codigo es: 123456. No lo compartas con nadie.", "890505", 0L))
    }
}
