package com.lvl3234.material4.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelMathTest {
    @Test
    fun `app da posicao atual fica no topo`() {
        val top = wheelSlots(position = 3f, appCount = 20, maxVisible = 6).single { it.angle == 0f }
        assertEquals(3, top.appIndex)
    }

    @Test
    fun `respeita o limite de apps visiveis e nunca repete`() {
        for (count in 1..25) for (max in listOf(6, 10)) for (tenth in -60..60) {
            val slots = wheelSlots(tenth / 10f, count, max)
            assertEquals(minOf(count, max), slots.size)
            assertEquals(slots.size, slots.distinctBy { it.appIndex }.size)
            assertTrue(slots.all { it.angle in -180f..180f })
        }
    }

    @Test
    fun `girar alcanca todos os apps`() {
        val seen = (0 until 20).flatMap { wheelSlots(it.toFloat(), 20, 6) }.map { it.appIndex }.toSet()
        assertEquals((0 until 20).toSet(), seen)
    }

    @Test
    fun `lista vazia nao tem lugares`() = assertTrue(wheelSlots(0f, 0, 6).isEmpty())

    @Test
    fun `giro que cruza meia volta usa o caminho curto`() {
        assertEquals(-2f, sweepDegrees(-100f, -1.7455f, -100f, 1.7455f), 0.01f)
        assertEquals(90f, sweepDegrees(1f, 0f, 0f, 1f), 0.01f)
    }
}
