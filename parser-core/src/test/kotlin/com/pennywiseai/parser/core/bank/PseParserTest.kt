package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.test.ExpectedTransaction
import com.pennywiseai.parser.core.test.ParserTestCase
import com.pennywiseai.parser.core.test.ParserTestUtils
import com.pennywiseai.parser.core.test.SimpleTestCase
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal

class PseParserTest {

    @TestFactory
    fun `pse parser handles the approved payment email`(): List<DynamicTest> {
        val parser = PseParser()

        val testCases = listOf(
            ParserTestCase(
                name = "Approved PSE payment with Colombian number format",
                message = "PSE - Transacción Aprobada ✅ CUS 000000001\nHola, PERSONA EJEMPLO ! Los siguientes son los datos de tu transacción: " +
                    "Valor: \$ 195.005,00 Empresa: EMPRESA EJEMPLO DE SERVICIOS Descripción: FACTURA WEB PSE Fecha de la transacción: 02/12/2026",
                sender = "PSE",
                expected = ExpectedTransaction(
                    amount = BigDecimal("195005.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "EMPRESA EJEMPLO DE SERVICIOS",
                    reference = "000000001"
                )
            ),
            ParserTestCase(
                name = "Company on its own line",
                message = "PSE - Transacción Aprobada\nValor: \$ 50.000,00\nEmpresa: ENTIDAD EJEMPLO\nDescripción: PAGO",
                sender = "PSE",
                expected = ExpectedTransaction(
                    amount = BigDecimal("50000.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "ENTIDAD EJEMPLO"
                )
            ),
            ParserTestCase(
                name = "Rejected payment moves no money",
                message = "PSE - Transacción Rechazada\nValor: \$ 50.000,00\nEmpresa: ENTIDAD EJEMPLO",
                sender = "PSE",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Pending payment is ignored until approved",
                message = "PSE - Transacción Pendiente\nValor: \$ 50.000,00\nEmpresa: ENTIDAD EJEMPLO",
                sender = "PSE",
                shouldParse = false
            )
        )

        val handleCases = listOf(
            "PSE" to true,
            "Nequi" to false,
            "85540" to false
        )

        return ParserTestUtils.runTestSuite(parser, testCases, handleCases, "PSE Parser Tests")
    }

    @TestFactory
    fun `factory routes the pse alias`(): List<DynamicTest> =
        ParserTestUtils.runFactoryTestSuite(
            listOf(
                SimpleTestCase(
                    bankName = "PSE",
                    sender = "PSE",
                    currency = "COP",
                    message = "PSE - Transacción Aprobada ✅ CUS 000000001\nValor: \$ 195.005,00 Empresa: EMPRESA EJEMPLO Descripción: FACTURA",
                    expected = ExpectedTransaction(BigDecimal("195005.00"), "COP", TransactionType.EXPENSE)
                )
            ),
            "PSE factory routing"
        )
}
