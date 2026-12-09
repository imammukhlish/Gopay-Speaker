package com.gopaysoundbox.app

import com.gopaysoundbox.app.core.SpeechTemplateFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechTemplateFormatterTest {

    @Test
    fun `renders all template variables accurately`() {
        val text = SpeechTemplateFormatter.render(
            template = "Alhamdulillah, masuk {nominal} dari {pengirim} pukul {waktu} via {aplikasi}",
            amount = 50_000L,
            senderOrOutlet = "Toko Kalonta",
            timeText = "09:41",
            appName = "GoPay Merchant",
            rawBody = "Rp 50.000 di Toko Kalonta"
        )
        assertEquals(
            "Alhamdulillah, masuk lima puluh ribu rupiah dari Toko Kalonta pukul 09:41 via GoPay Merchant",
            text
        )
    }

    @Test
    fun `uses fallback sender when outlet is null`() {
        val text = SpeechTemplateFormatter.render(
            template = "Masuk {nominal} dari {pengirim}",
            amount = 15_000L,
            senderOrOutlet = null,
            timeText = "10:00"
        )
        assertEquals("Masuk lima belas ribu rupiah dari pelanggan", text)
    }

    @Test
    fun `falls back to default spoken text when template is blank`() {
        val text = SpeechTemplateFormatter.render(
            template = "   ",
            amount = 25_000L,
            senderOrOutlet = null,
            timeText = "10:00"
        )
        assertEquals("Pembayaran GoPay masuk, dua puluh lima ribu rupiah.", text)
    }
}
