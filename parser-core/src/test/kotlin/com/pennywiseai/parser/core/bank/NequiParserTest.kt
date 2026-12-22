package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.test.ExpectedTransaction
import com.pennywiseai.parser.core.test.ParserTestCase
import com.pennywiseai.parser.core.test.ParserTestUtils
import com.pennywiseai.parser.core.test.SimpleTestCase
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal

class NequiParserTest {

    @TestFactory
    fun `nequi parser handles current sms shapes`(): List<DynamicTest> {
        val parser = NequiParser()

        val testCases = listOf(
            ParserTestCase(
                name = "Virtual card purchase",
                message = "Nequi: Pagaste \$13300.00 en TIENDA DIGITAL EJEMPLO .",
                sender = "85954",
                expected = ExpectedTransaction(
                    amount = BigDecimal("13300.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "TIENDA DIGITAL EJEMPLO",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "Purchase with cents",
                message = "Nequi: Pagaste \$7621.77 en COMERCIO EJEMPLO SAS .",
                sender = "85954",
                expected = ExpectedTransaction(
                    amount = BigDecimal("7621.77"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "COMERCIO EJEMPLO SAS"
                )
            ),
            ParserTestCase(
                name = "Card reversal",
                message = "Nequi: Reversamos \$3000.00 a tu Tarjeta ;) [ http://t.ly/XXXX ]",
                sender = "85954",
                expected = ExpectedTransaction(
                    amount = BigDecimal("3000.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Reverso Nequi"
                )
            ),
            ParserTestCase(
                name = "Civica transit card top-up",
                message = "Hola!, Ya esta lista tu recarga de 10000 en tu Civica. Recuerda pasarla por una maquina lectora de saldo para que quede cargado.",
                sender = "85954",
                expected = ExpectedTransaction(
                    amount = BigDecimal("10000"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Cívica",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "App notification: Bre-B money received",
                message = "Te enviaron plata por Bre-B\nTe enviaron \$1. Entra a tu app y revisa tu saldo.",
                sender = "Nequi",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Bre-B Nequi"
                )
            ),
            ParserTestCase(
                name = "App notification: Bre-B amount with thousands dots",
                message = "Te enviaron plata por Bre-B\nTe enviaron \$10.000. Entra a tu app y revisa tu saldo.",
                sender = "Nequi",
                expected = ExpectedTransaction(
                    amount = BigDecimal("10000"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "Bre-B Nequi"
                )
            ),
            ParserTestCase(
                name = "App notification: money sent",
                message = "Envío de plata exitoso\nTe contamos que el envío de plata por \$1.200 fue exitoso. Puedes revisar en tus movimientos el detalle del envío.",
                sender = "Nequi",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1200"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Envío Nequi"
                )
            ),
            ParserTestCase(
                name = "Email text (Gmail notification): Bre-B received with sender name",
                message = "¡Recibiste plata por Bre-B!\n¡Hola, Persona Ejemplo!\nRecibiste 1.000 de NOMBRE EJEMPLO APELLIDO el 19 de diciembre de 2026 a las 12:46 p.m, desde el banco Ejemplo. Revisa el detalle en los movimientos de tu app.",
                sender = "Nequi",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1000"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "NOMBRE EJEMPLO APELLIDO"
                )
            ),
            ParserTestCase(
                name = "Insufficient funds is not a transaction",
                message = "Nequi: No te alcanzo para pagar \$13300.00 en TIENDA DIGITAL EJEMPLO .",
                sender = "85954",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Amount-less payment notice is not a transaction",
                message = "Nequi: Hola, acabas de realizar un pago a traves de tu app Nequi. Ya puedes verlo en tus Movimientos en la app.",
                sender = "85954",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Security tip is not a transaction",
                message = "Nequi: Si te mandan un link para pagar facturas, ¡pilas! Podrían robarte los datos. No des papaya.",
                sender = "85954",
                shouldParse = false
            )
        )

        val handleCases = listOf(
            "85954" to true,
            "Nequi" to true,
            "85784" to false,
            "890505" to false
        )

        return ParserTestUtils.runTestSuite(parser, testCases, handleCases, "Nequi Parser Tests")
    }

    @TestFactory
    fun `factory routes nequi sender`(): List<DynamicTest> =
        ParserTestUtils.runFactoryTestSuite(
            listOf(
                SimpleTestCase(
                    bankName = "Nequi",
                    sender = "85954",
                    currency = "COP",
                    message = "Nequi: Pagaste \$13300.00 en TIENDA DIGITAL EJEMPLO .",
                    expected = ExpectedTransaction(BigDecimal("13300.00"), "COP", TransactionType.EXPENSE)
                )
            ),
            "Nequi factory routing"
        )
}
