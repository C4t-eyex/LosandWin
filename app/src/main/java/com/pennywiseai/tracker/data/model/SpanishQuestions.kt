package com.pennywiseai.tracker.data.model

import java.text.Normalizer

/**
 * Preguntas de gasto escritas en español ("cuánto gasté de comida la semana pasada").
 * Se leen con reglas y se responden con las cifras de la app, sin pasar por el modelo
 * pequeño, que en español inventa montos, monedas y fechas. Lo que no reconoce
 * (comparaciones, presupuestos, mensajes con montos) devuelve null y sigue al modelo.
 */
internal object SpanishQuestions {
    private val MARKS = Regex("\\p{M}+")
    private val NOT_WORD = Regex("[^a-z0-9 ]+")
    private val SPACES = Regex("\\s+")

    /** Minúsculas, sin tildes ni signos: "¿Cuánto gasté?" → "cuanto gaste". */
    private fun plain(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(MARKS, "").replace(NOT_WORD, " ").replace(SPACES, " ").trim()

    private fun word(alternatives: String) = Regex("\\b(?:$alternatives)\\b")

    private val SPENDING = word("gast\\w*")
    private val INCOME = word("entro|entraron|ingreso|ingresos|ingresaron|recibi|recibido|recibimos|llego|llegaron|gane|ganado")
    private val ASKS = word("cuanto|cuanta|cuantos|que|cuales|cual|dime|muestrame|muestra|total|resumen|revisa")
    // Otras herramientas (comparar, presupuestos, facturas): las resuelve el modelo.
    private val OTHER_TOOLS = word("compara|comparar|comparame|comparalo|comparacion|presupuest\\w*|factur\\w*|suscripc\\w*|metas?|deuda\\w*|prestamo\\w*")
    private const val MAX_WORDS = 14
    // Aún no pasó: no hay cifra que dar.
    private val FUTURE = word("manana|semana que viene|proxim\\w*")
    // Lo que sigue a "en" o "de" y no está en las listas: un comercio o una categoría propia.
    private val SUBJECT = Regex("\\b(?:en|de) (?:(?:el|la|los|las|mi|mis) )?(.+)$")
    private val NOT_A_SUBJECT = word("total|todo|general|tarjeta|credito|efectivo|plata|dinero|mas|que|donde|categorias?|comercios?|tiendas?")

    private val PERIODS = listOf(
        word("semana pasada|ultima semana|semana anterior") to "last_week",
        word("esta semana|semana actual|de la semana") to "this_week",
        word("mes pasado|ultimo mes|mes anterior") to "last_month",
        word("este mes|del mes|mes actual") to "this_month",
        word("ano pasado|ano anterior") to "last_year",
        word("este ano|del ano|ano actual") to "this_year",
        word("ayer") to "yesterday",
        word("hoy") to "today",
    )

    /** Palabra del usuario → nombre de la categoría incluida con la app. */
    private val CATEGORIES = listOf(
        word("comida|almuerzo|restaurante\\w*|domicilio\\w*|desayuno|cena|cafe|panaderia|comer") to "Food & Dining",
        word("mercado|supermercado|despensa|viveres") to "Groceries",
        word("transporte|taxi|uber|gasolina|bus|metro|peaje\\w*") to "Transportation",
        word("ropa|compras") to "Shopping",
        word("servicios|luz|agua|internet|gas") to "Bills & Utilities",
        word("entretenimiento|cine|diversion|salidas?") to "Entertainment",
        word("salud|medic\\w*|farmacia|droga\\w*") to "Healthcare",
        word("educacion|universidad|cursos?|matricula") to "Education",
        word("arriendo|alquiler") to "Rent",
        word("viajes?") to "Travel",
        word("regalos?") to "Gifts",
        word("gimnasio|gym") to "Fitness",
        word("celular|minutos|plan de datos") to "Mobile",
        word("seguros?") to "Insurance",
        word("impuestos?") to "Tax",
        word("comisiones?|cuota de manejo") to "Bank Charges",
        word("salario|sueldo|nomina") to "Salary",
    )

    /** Pregunta por un gasto que aún no pasa: se responde sin el modelo, que ahí divaga. */
    fun asksFuture(message: String): Boolean = plain(message).let { SPENDING.containsMatchIn(it) && ASKS.containsMatchIn(it) && FUTURE.containsMatchIn(it) }

    /** Consultas en español que no son de gasto y que la app responde con sus propios datos. */
    enum class Other { BUDGETS, BILLS, COMPARE, BALANCES, CARDS, LOANS, GOALS }

    private val ORDERS = word("borra\\w*|elimina\\w*|cambia\\w*|agrega\\w*|anade\\w*|anota\\w*|registra\\w*|crea\\w*")
    private val OTHERS = listOf(
        word("presupuest\\w*") to Other.BUDGETS,
        word("factur\\w*|suscripc\\w*|pagos? pendientes?|proximos pagos|(?:que|cuales) (?:me falta|debo|tengo que|hay que) pagar\\w*") to Other.BILLS,
        word("compara|comparar|comparame|comparalo|comparacion|(?:mas|menos) que (?:el mes|la semana) pasad\\w*") to Other.COMPARE,
        Regex("\\b(?:debo|deuda|saldo|cupo|disponible)\\b.*\\btarjetas?\\b|\\btarjetas?\\b.*\\b(?:debo|deuda|saldo|cupo|disponible)\\b") to Other.CARDS,
        word("prestamos?|preste|prestado|me deben|quien me debe|le debo|debo a|cuanto debo|mis deudas") to Other.LOANS,
        word("saldos?|mis cuentas|cuanto (?:(?:dinero|plata) )?(?:tengo|me queda)") to Other.BALANCES,
        word("metas?") to Other.GOALS,
    )

    /** La otra consulta que es [message], o null. Con cifras es un gasto que se cuenta. */
    fun parseOther(message: String): Other? {
        val text = plain(message)
        if (text.split(" ").size > MAX_WORDS || text.any { it.isDigit() } || ORDERS.containsMatchIn(text)) return null
        return OTHERS.firstOrNull { (re, _) -> re.containsMatchIn(text) }?.second
    }

    /** period (week o month) y categoría de una comparación. */
    fun compareArgs(message: String): Map<String, Any?> {
        val text = plain(message)
        val category = CATEGORIES.firstOrNull { (re, _) -> re.containsMatchIn(text) }?.second
        return buildMap {
            put("period", if (word("semanas?").containsMatchIn(text)) "week" else "month")
            category?.let { put("category", it) }
        }
    }

    /**
     * Los argumentos de querySpending (period, category, groupBy) para [message], o null si no
     * es una pregunta de gasto clara. La categoría va con su nombre original; quien llama lo
     * traduce al nombre actual si el usuario la renombró.
     */
    fun parse(message: String): Map<String, Any?>? {
        val text = plain(message)
        val words = text.split(" ").size
        // Con un monto o una cifra es un gasto que se cuenta o una conversación, no una consulta.
        if (words > MAX_WORDS || text.any { it.isDigit() } || FUTURE.containsMatchIn(text)) return null
        val asksMoney = SPENDING.containsMatchIn(text) || INCOME.containsMatchIn(text)
        if (!asksMoney || !ASKS.containsMatchIn(text) || OTHER_TOOLS.containsMatchIn(text)) return null
        val period = PERIODS.firstOrNull { (re, _) -> re.containsMatchIn(text) }?.second
        val category = CATEGORIES.firstOrNull { (re, _) -> re.containsMatchIn(text) }?.second
        val subject = if (category != null || !SPENDING.containsMatchIn(text)) {
            null
        } else {
            val rest = PERIODS.fold(text) { t, (re, _) -> re.replace(t, "") }.replace(SPACES, " ").trim()
            SUBJECT.find(rest)?.groupValues?.get(1)?.trim()?.removeSuffix(" el")?.removeSuffix(" la")?.takeUnless {
                it.isEmpty() || NOT_A_SUBJECT.containsMatchIn(it) || SPENDING.containsMatchIn(it) || ASKS.containsMatchIn(it)
            }
        }
        val groupBy = when {
            word("mas grandes?|mayores").containsMatchIn(text) -> "merchant"
            word("donde|comercios?|tiendas?|negocios?|sitios?|lugares").containsMatchIn(text) -> "merchant"
            word("categorias?").containsMatchIn(text) -> "category"
            // "¿en qué he gastado?": en qué categorías; "¿en qué he gastado de comida?": en qué comercios.
            word("en que").containsMatchIn(text) -> if (category == null) "category" else "merchant"
            else -> null
        }
        return buildMap {
            period?.let { put("period", it) }
            category?.let { put("category", it) }
            subject?.let { put("merchant", it) }
            groupBy?.let { put("groupBy", it) }
        }
    }
}
