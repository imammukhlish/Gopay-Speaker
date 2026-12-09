package com.gopaysoundbox.app

import com.gopaysoundbox.app.core.GopayNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GopayNotificationParserTest {

    @Test
    fun `parses real static QRIS notification from device dumpsys`() {
        val result = GopayNotificationParser.parse(
            title = "Pembayaran QRIS statis diterima",
            text = "Rp 50.000 di Toko Kalonta, Kb. Jeruk.",
            bigText = "Rp 50.000 di Toko Kalonta, Kb. Jeruk."
        )
        assertNotNull(result)
        assertEquals(50_000L, result!!.amount)
        assertEquals("Toko Kalonta, Kb. Jeruk", result.outlet)
    }

    @Test
    fun `parses small amount and no-space Rp format`() {
        val result = GopayNotificationParser.parse(
            title = "Pembayaran QRIS statis diterima",
            text = "Rp 6.000 di Toko Kalonta, Kb. Jeruk.",
            bigText = null
        )
        assertNotNull(result)
        assertEquals(6_000L, result!!.amount)

        val noSpace = GopayNotificationParser.parse(
            title = "Pembayaran QRIS dinamis diterima",
            text = "Rp125.000 telah masuk ke saldo merchant.",
            bigText = null
        )
        assertNotNull(noSpace)
        assertEquals(125_000L, noSpace!!.amount)
        assertNull(noSpace.outlet)
    }

    @Test
    fun `rejects real disbursement false positive from device dumpsys`() {
        val payout = GopayNotificationParser.parse(
            title = "Pencairan dana berhasil",
            text = "Proses pencairan dana sebesar Rp1.033.777 telah selesai. Silakan cek akun bank Anda.",
            bigText = "Proses pencairan dana sebesar Rp1.033.777 telah selesai. Silakan cek akun bank Anda."
        )
        assertNull(payout)
    }

    @Test
    fun `rejects empty group summary, promo, and refund notifications`() {
        assertNull(GopayNotificationParser.parse(null, null, null))
        assertNull(GopayNotificationParser.parse("", "", ""))

        assertNull(
            GopayNotificationParser.parse(
                title = "Promo Cashback Rp 50.000",
                text = "Dapatkan cashback spesial!",
                bigText = null
            )
        )

        assertNull(
            GopayNotificationParser.parse(
                title = "Pengembalian dana berhasil",
                text = "Refund sebesar Rp 20.000 telah diproses.",
                bigText = null
            )
        )

        assertNull(
            GopayNotificationParser.parse(
                title = "Pembayaran gagal",
                text = "Transaksi Rp 15.000 dibatalkan.",
                bigText = null
            )
        )
    }
}
