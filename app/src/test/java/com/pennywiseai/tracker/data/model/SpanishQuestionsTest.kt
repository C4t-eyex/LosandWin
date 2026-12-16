package com.pennywiseai.tracker.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpanishQuestionsTest {
    @Test
    fun `una pregunta de gasto con categoria y semana se lee completa`() {
        assertEquals(
            mapOf("period" to "last_week", "category" to "Food & Dining"),
            SpanishQuestions.parse("la semana pasada cuanto le gaste de comida")
        )
    }

    @Test
    fun `las tildes y los signos no cambian la lectura`() {
        assertEquals(
            mapOf("period" to "this_month", "category" to "Transportation"),
            SpanishQuestions.parse("¿Cuánto he gastado en transporte este mes?")
        )
    }

    @Test
    fun `en que he gastado pide categorias y con categoria pide comercios`() {
        assertEquals(mapOf("groupBy" to "category"), SpanishQuestions.parse("en que he gastado"))
        assertEquals(
            mapOf("category" to "Food & Dining", "groupBy" to "merchant"),
            SpanishQuestions.parse("en que he gastado de comida")
        )
    }

    @Test
    fun `sin periodo ni categoria es el gasto del mes de Home`() {
        assertEquals(emptyMap<String, Any?>(), SpanishQuestions.parse("cuanto he gastado"))
    }

    @Test
    fun `ayer, hoy y el mes pasado`() {
        assertEquals("yesterday", SpanishQuestions.parse("cuanto gaste ayer")?.get("period"))
        assertEquals("today", SpanishQuestions.parse("cuanto gaste hoy")?.get("period"))
        assertEquals("last_month", SpanishQuestions.parse("cuanto gaste el mes pasado")?.get("period"))
    }

    @Test
    fun `una pregunta de ingresos se lee como el resumen del periodo`() {
        assertEquals(mapOf("period" to "this_month"), SpanishQuestions.parse("cuanto dinero me entro este mes"))
        assertEquals(
            mapOf("period" to "last_month", "category" to "Salary"),
            SpanishQuestions.parse("cuanto recibi de salario el mes pasado")
        )
    }

    @Test
    fun `un monto, una queja o una orden de otra herramienta pasan al modelo`() {
        assertNull(SpanishQuestions.parse("gaste 20 mil en almuerzo"))
        assertNull(SpanishQuestions.parse("pero porque dices 50 si las transacciones que me muestras son 44 + 28"))
        assertNull(SpanishQuestions.parse("Responde todo siempre en español, sobre la comida enserio ese es el cálculo real?"))
        assertNull(SpanishQuestions.parse("compara cuanto gaste este mes con el mes pasado"))
        assertNull(SpanishQuestions.parse("como van mis presupuestos y lo que he gastado"))
        assertNull(SpanishQuestions.parse("gaste en almuerzo"))
    }
}
