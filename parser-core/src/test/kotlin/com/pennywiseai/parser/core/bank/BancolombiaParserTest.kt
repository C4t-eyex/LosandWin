package com.pennywiseai.parser.core.bank

import com.pennywiseai.parser.core.TransactionType
import com.pennywiseai.parser.core.test.ExpectedTransaction
import com.pennywiseai.parser.core.test.ParserTestCase
import com.pennywiseai.parser.core.test.ParserTestUtils
import com.pennywiseai.parser.core.test.SimpleTestCase
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal

class BancolombiaParserTest {

    @TestFactory
    fun `bancolombia parser handles current sms shapes`(): List<DynamicTest> {
        val parser = BancolombiaParser()

        val testCases = listOf(
            ParserTestCase(
                name = "Credit card purchase, COP with dot thousands",
                message = "Bancolombia: Compraste COP45.900,00 en TIENDA EJEMPLO con tu T.Cred *1234, el 15/11/2026 a las 13:05. Si tienes dudas, encuentranos aqui: 6040000000 o 018000000000. Estamos cerca.",
                sender = "85540",
                expected = ExpectedTransaction(
                    amount = BigDecimal("45900.00"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "TIENDA EJEMPLO",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Cash advance is charged to the credit card, not the receiving account",
                message = "Bancolombia: Hiciste un avance de \$1,970,000 en tu SUC VIRTUAL el 19:48 03/12/2026 desde tu T.Credito *1234 a la cuenta *5678. ¿Dudas? Llamanos al 018000000000.",
                sender = "85784",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1970000"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "Avance",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Refund lands on the credit card it names",
                message = "Bancolombia: Recibiste la devolucion de \$398,385.00 por AMAZON COM en tu tarjeta de credito *1234, el 04:59 a las 08/01/2026. ¿Dudas? Llamanos al 018000000000. Estamos cerca",
                sender = "85540",
                expected = ExpectedTransaction(
                    amount = BigDecimal("398385.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "AMAZON COM",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Debit card purchase with $ sign",
                message = "Bancolombia: Compraste \$82.350,50 en ESTACION SERVICIO 10 con tu T.Deb *5678, el 16/11/2026 a las 08:20. Si tienes dudas, encuentranos aqui: 6040000000 o 018000000000. Estamos cerca.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("82350.50"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "ESTACION SERVICIO 10",
                    accountLast4 = "5678",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Purchase under one thousand pesos (comma decimals only)",
                message = "Bancolombia: Compraste COP900,00 en STREAMING*DL con tu T.Cred *1234, el 08/10/2026 a las 21:10. Si tienes dudas, encuentranos aqui: 6040000000 o 018000000000. Estamos cerca.",
                sender = "85784",
                expected = ExpectedTransaction(
                    amount = BigDecimal("900.00"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "STREAMING*DL"
                )
            ),
            ParserTestCase(
                name = "Purchase over one million pesos",
                message = "Bancolombia: Compraste COP1.250.000,00 en ALMACEN HOGAR con tu T.Cred *1234, el 18/04/2026 a las 16:45. Si tienes dudas, encuentranos aqui: 6040000000 o 018000000000. Estamos cerca.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1250000.00"),
                    currency = "COP",
                    type = TransactionType.CREDIT,
                    merchant = "ALMACEN HOGAR"
                )
            ),
            ParserTestCase(
                name = "Foreign-currency (USD) card purchase",
                message = "Bancolombia: Compraste USD20,00 en SOFTWARE *SUBS, el 10:30 a las 05/11/2026. Esta compra esta asociada a T.Cred *1234. Si tienes dudas, encuentranos aqui: 018000000000. Siempre contigo.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("20.00"),
                    currency = "USD",
                    type = TransactionType.CREDIT,
                    merchant = "SOFTWARE *SUBS",
                    accountLast4 = "1234",
                    isFromCard = true
                )
            ),
            ParserTestCase(
                name = "Bill payment with comma thousands and dot decimals",
                message = "Bancolombia: Pagaste \$125,400.00 a EMPRESA SERVICIOS SA desde tu producto 5678 el 03/11/2026 10:15:30. ¿Dudas? Llamanos al 018000000000. Estamos cerca",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("125400.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "EMPRESA SERVICIOS SA",
                    accountLast4 = "5678",
                    isFromCard = false
                )
            ),
            ParserTestCase(
                name = "Regression: \$55,000.00 is fifty-five thousand, not 55",
                message = "Bancolombia: Transferiste \$55,000.00 por Boton Bancolombia a OPERADOR MOVIL SA desde producto *5678. 10/11/2026 08:00:00 ¿Dudas? 018000000000.",
                sender = "85784",
                expected = ExpectedTransaction(
                    amount = BigDecimal("55000.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "OPERADOR MOVIL SA",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Account-to-account transfer without decimals",
                message = "Bancolombia: Transferiste \$30,000 desde tu cuenta *5678 a la cuenta *12345678901 el 12/11/2026 a las 09:15. ¿Dudas? Llamanos al 018000000000. Estamos cerca.",
                sender = "85540",
                expected = ExpectedTransaction(
                    amount = BigDecimal("30000"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Transferencia",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Cash withdrawal at an ATM with the debit card",
                message = "Bancolombia: Retiraste \$50.000,00 en CAJERO EJEMPLO de tu T.Deb **5678 el 22/11/2026 a las 20:27. ¿Dudas?, llamanos al 018000000000. Estamos cerca",
                sender = "85784",
                expected = ExpectedTransaction(
                    amount = BigDecimal("50000.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Retiro de efectivo",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Bre-B transfer to a key",
                message = "Bancolombia: JOHN, transferiste \$7,500.00 a la llave @johndoe123 desde tu cuenta *5678 a JANE DOE el 20/11/26 a las 18:40. Con Bre-b es de una y gratis. Dudas al 018000000000.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("7500.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "JANE DOE",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "QR payment that starts with the full name",
                message = "Bancolombia: JOHN DOE SMITH pagaste \$12,300.00 por codigo QR desde tu cuenta *5678 a la llave 0091234567 el 22/11/2026 a las 12:00. Con codigo QR es facil y de una. Dudas al 018000000000.",
                sender = "85540",
                expected = ExpectedTransaction(
                    amount = BigDecimal("12300.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "Pago QR",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Incoming Bre-B transfer",
                message = "Bancolombia: JOHN, recibiste una transferencia de JANE DOE por \$80,000.00 en tu producto *5678 conectado a la llave 3000000000 el 25/11/26 a las 19:30. Con llaves es de una y gratis. Dudas al 018000000000.",
                sender = "85540",
                expected = ExpectedTransaction(
                    amount = BigDecimal("80000.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "JANE DOE",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Transfer to a key, recipient after 'de'",
                message = "Bancolombia: JOHN, transferiste \$60,000.00 de tu producto *5678 a la llave 3000000000 de JANE DOE el 05/10/26 a las 11:10. Con llaves es de una y gratis. Dudas al 018000000000.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("60000.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "JANE DOE",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Online payment, account before merchant",
                message = "Bancolombia: Pagaste \$35,500.00 desde tu cuenta *5678 a PASARELA PAGOS SAS, el 14/09/2026 20:05. ¿Tienes dudas? Llamanos 6040000000 o 018000000000. Contigo siempre.",
                sender = "85784",
                expected = ExpectedTransaction(
                    amount = BigDecimal("35500.00"),
                    currency = "COP",
                    type = TransactionType.EXPENSE,
                    merchant = "PASARELA PAGOS SAS",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Incoming transfer, amount first",
                message = "Bancolombia: Recibiste una transferencia por \$45,000 de JANE DOE en tu cuenta **5678, el 13/07/2026 a las 10:20. Si tienes dudas, hablemos: 018000000000. Siempre a tu lado.",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("45000"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "JANE DOE",
                    accountLast4 = "5678"
                )
            ),
            ParserTestCase(
                name = "Incoming payment (payroll style)",
                message = "Bancolombia: Recibiste un pago por \$1,850,000.00 de EMPRESA EJEMPLO a tu cuenta AHORROS, el 10:00 a las 01/11/2026. ¿Tienes dudas? Encuentranos aqui:018000000000. Estamos cerca",
                sender = "87400",
                expected = ExpectedTransaction(
                    amount = BigDecimal("1850000.00"),
                    currency = "COP",
                    type = TransactionType.INCOME,
                    merchant = "EMPRESA EJEMPLO"
                )
            ),
            ParserTestCase(
                name = "Enrolment code is not a transaction",
                message = "Bancolombia: 123456 es tu codigo para inscribirte a Clave Dinamica. PILAS: no lo compartas con nadie. ¿No lo pediste? llamanos al 018000000000",
                sender = "85540",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Declined purchase is not a transaction",
                message = "Bancolombia: tu compra en TIENDA ONLINE por \$150.000,00 no fue exitosa, el cupo de tu T.Credito *1234 no se afecto. 10:00.18/03/2026. ¿Dudas? 018000000000",
                sender = "87400",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Monthly spending summary is not a transaction",
                message = "Bancolombia: JOHN, en octubre gastaste \$1.234.567. Aun estas a tiempo de recuperar tu racha en Dia a Dia. Entra a app Mi Bancolombia >Dia a Dia >Gastos",
                sender = "87400",
                shouldParse = false
            ),
            ParserTestCase(
                name = "Key registration is not a transaction",
                message = "Bancolombia: JOHN Genial. Ya registraste tu llave @johndoe123 y esta conectada a la cuenta *5678 el 30/01/2025 a las 10:00:00. Dudas al 018000000000. Con llaves es de una y gratis.",
                sender = "85540",
                shouldParse = false
            )
        )

        val handleCases = listOf(
            "87400" to true,
            "85540" to true,
            "85784" to true,
            "Bancolombia" to true,
            "891333" to false,
            "UNKNOWN" to false
        )

        return ParserTestUtils.runTestSuite(parser, testCases, handleCases, "Bancolombia Parser Tests")
    }

    @TestFactory
    fun `factory routes bancolombia senders`(): List<DynamicTest> {
        val message = "Bancolombia: Compraste COP45.900,00 en TIENDA EJEMPLO con tu T.Cred *1234, el 15/11/2026 a las 13:05."
        return ParserTestUtils.runFactoryTestSuite(
            listOf(
                SimpleTestCase(bankName = "Bancolombia", sender = "87400", currency = "COP", message = message, expected = ExpectedTransaction(BigDecimal("45900.00"), "COP", TransactionType.CREDIT)),
                SimpleTestCase(bankName = "Bancolombia", sender = "85540", currency = "COP", message = message, expected = ExpectedTransaction(BigDecimal("45900.00"), "COP", TransactionType.CREDIT)),
                SimpleTestCase(bankName = "Bancolombia", sender = "85784", currency = "COP", message = message, expected = ExpectedTransaction(BigDecimal("45900.00"), "COP", TransactionType.CREDIT))
            ),
            "Bancolombia factory routing"
        )
    }
}
