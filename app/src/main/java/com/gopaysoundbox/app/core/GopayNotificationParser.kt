package com.gopaysoundbox.app.core

/**
 * Result of parsing an incoming GoPay Merchant payment notification.
 */
data class ParsedPayment(
    val amount: Long,
    val formattedAmount: String,
    val outlet: String?,
    val title: String,
    val body: String
)

/**
 * Pure parser for notifications emitted by `com.gojek.gopaymerchant`.
 *
 * Verified against real device dumpsys output:
 * - GoPay Merchant sends both payment notifications and disbursement notifications
 *   through the `promotional_notifications` channel, so channel ID MUST NOT be trusted.
 * - Real payment:
 *   title = "Pembayaran QRIS statis diterima"
 *   text  = "Rp 50.000 di Toko Kalonta, Kb. Jeruk."
 * - False positive disbursement:
 *   title = "Pencairan dana berhasil"
 *   text  = "Proses pencairan dana sebesar Rp1.033.777 telah selesai. Silakan cek akun bank Anda."
 */
object GopayNotificationParser {

    const val GOPAY_MERCHANT_PACKAGE = "com.gojek.gopaymerchant"

    private val blacklistKeywords = listOf(
        "pencairan",
        "tarik dana",
        "withdraw",
        "refund",
        "pengembalian",
        "gagal",
        "dibatalkan",
        "kadaluarsa",
        "expired",
        "promo",
        "cashback",
        "voucher",
        "diskon"
    )

    private val amountRegex = Regex("""(?i)Rp\.?\s*([\d.]+)(?:,(\d{1,2}))?""")
    private val outletRegex = Regex("""(?i)\bdi\s+(.+?)\.?\s*$""")

    fun parse(
        title: String?,
        text: String?,
        bigText: String?,
        strictKeywordFilter: Boolean = true
    ): ParsedPayment? {
        val cleanTitle = title?.trim().orEmpty()
        val body = bigText?.trim()?.takeIf { it.isNotEmpty() } ?: text?.trim().orEmpty()

        if (cleanTitle.isEmpty() && body.isEmpty()) {
            return null
        }

        val lowerTitle = cleanTitle.lowercase()
        val lowerBody = body.lowercase()

        if (blacklistKeywords.any { lowerTitle.contains(it) || lowerBody.contains(it) }) {
            return null
        }

        if (strictKeywordFilter) {
            val isPaymentTitle =
                (lowerTitle.contains("pembayaran") &&
                    (lowerTitle.contains("diterima") || lowerTitle.contains("berhasil") || lowerTitle.contains("masuk"))) ||
                    (lowerTitle.contains("qris") &&
                        (lowerTitle.contains("diterima") || lowerTitle.contains("berhasil"))) ||
                    (lowerTitle.contains("transaksi") &&
                        (lowerTitle.contains("diterima") || lowerTitle.contains("berhasil"))) ||
                    (lowerTitle.contains("gopay") &&
                        (lowerTitle.contains("diterima") || lowerTitle.contains("masuk")))

            if (!isPaymentTitle) {
                return null
            }
        }

        val amount = extractAmount(body) ?: extractAmount(cleanTitle) ?: return null
        if (amount <= 0L) {
            return null
        }

        val outlet = outletRegex.find(body)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

        return ParsedPayment(
            amount = amount,
            formattedAmount = IndonesianTerbilang.formatCurrency(amount),
            outlet = outlet,
            title = cleanTitle,
            body = body
        )
    }

    private fun extractAmount(source: String): Long? {
        val match = amountRegex.find(source) ?: return null
        val digitsOnly = match.groupValues[1].replace(".", "")
        return digitsOnly.toLongOrNull()
    }
}
