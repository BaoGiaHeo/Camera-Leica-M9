package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunaNovaYuv420ConverterTest {
    @Test
    fun convertsTwoArgbRowsUsingTheExistingBt601IntegerFormula() {
        val black = 0xff000000.toInt()
        val white = 0xffffffff.toInt()
        val red = 0xffff0000.toInt()
        val blue = 0xff0000ff.toInt()

        val y0 = ByteArray(2)
        val y1 = ByteArray(2)
        val u = ByteArray(1)
        val v = ByteArray(1)

        LunaNovaYuv420Converter.convertTwoRows(
            row0 = intArrayOf(black, white),
            row1 = intArrayOf(red, blue),
            width = 2,
            yRow0 = y0,
            yRow1 = y1,
            uRow = u,
            vRow = v
        )

        assertEquals(0, y0[0].toInt() and 0xff)
        assertEquals(255, y0[1].toInt() and 0xff)
        assertEquals(77, y1[0].toInt() and 0xff)
        assertEquals(29, y1[1].toInt() and 0xff)
        assertEquals(149, u[0].toInt() and 0xff)
        assertEquals(154, v[0].toInt() and 0xff)
    }

    @Test
    fun executionPolicyUsesAtMostEightWorkersAndThermalAwareConcurrency() {
        val normal = LunaNovaExecutionPolicy.resolve(12, 0)
        assertEquals(8, normal.workerCount)
        assertEquals(6, normal.maxInFlightTasks)

        val fourCore = LunaNovaExecutionPolicy.resolve(4, 0)
        assertEquals(4, fourCore.workerCount)
        assertEquals(4, fourCore.maxInFlightTasks)

        assertEquals(4, LunaNovaExecutionPolicy.resolve(8, 2).maxInFlightTasks)
        assertEquals(2, LunaNovaExecutionPolicy.resolve(8, 3).maxInFlightTasks)
        assertEquals(1, LunaNovaExecutionPolicy.resolve(8, 4).maxInFlightTasks)

        val singleCore = LunaNovaExecutionPolicy.resolve(0, 0)
        assertEquals(1, singleCore.workerCount)
        assertTrue(singleCore.maxInFlightTasks >= 1)
    }
}
