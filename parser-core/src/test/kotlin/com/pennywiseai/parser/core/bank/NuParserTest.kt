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
