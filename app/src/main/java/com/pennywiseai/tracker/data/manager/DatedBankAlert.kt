package com.pennywiseai.tracker.data.manager

private val DATE = Regex("""\d{1,2}/\d{1,2}/\d{2,4}""")
private val TIME = Regex("""\d{1,2}:\d{2}""")

/**
 * LosandWin: la alerta de Bancolombia llega por SMS y por correo con remitentes distintos.
 * Como el texto trae fecha y hora del cargo, texto igual es el mismo movimiento.
 */
fun isDatedBancolombiaAlert(body: String, bankName: String?): Boolean =
    bankName == "Bancolombia" && DATE.containsMatchIn(body) && TIME.containsMatchIn(body)
