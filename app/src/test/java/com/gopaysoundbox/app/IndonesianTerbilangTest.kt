package com.gopaysoundbox.app

import com.gopaysoundbox.app.core.IndonesianTerbilang
import org.junit.Assert.assertEquals
import org.junit.Test

class IndonesianTerbilangTest {

    @Test
    fun `converts zero and single digits`() {
        assertEquals("nol", IndonesianTerbilang.convert(0))
        assertEquals("satu", IndonesianTerbilang.convert(1))
        assertEquals("sebelas", IndonesianTerbilang.convert(11))
        assertEquals("lima belas", IndonesianTerbilang.convert(15))
    }

    @Test
    fun `converts hundreds and thousands naturally`() {
        assertEquals("seratus", IndonesianTerbilang.convert(100))
        assertEquals("seribu", IndonesianTerbilang.convert(1_000))
        assertEquals("seribu lima ratus", IndonesianTerbilang.convert(1_500))
        assertEquals("enam ribu", IndonesianTerbilang.convert(6_000))
        assertEquals("lima puluh ribu", IndonesianTerbilang.convert(50_000))
        assertEquals("tiga puluh delapan ribu", IndonesianTerbilang.convert(38_000))
    }

    @Test
    fun `converts millions accurately`() {
        assertEquals(
            "satu juta tiga puluh tiga ribu tujuh ratus tujuh puluh tujuh",
            IndonesianTerbilang.convert(1_033_777)
        )
        assertEquals("dua juta lima ratus ribu", IndonesianTerbilang.convert(2_500_000))
    }

    @Test
    fun `builds normal and short spoken text`() {
        assertEquals(
            "Pembayaran GoPay masuk, lima puluh ribu rupiah.",
            IndonesianTerbilang.buildSpokenText(50_000, shortMode = false)
        )
        assertEquals(
            "Masuk, lima puluh ribu rupiah.",
            IndonesianTerbilang.buildSpokenText(50_000, shortMode = true)
        )
    }
}
