package com.gopaysoundbox.app.core

/**
 * Renders customizable TTS announcement templates with dynamic variables:
 * {nominal}, {pengirim}, {waktu}, {aplikasi}, {pesan}.
 */
object SpeechTemplateFormatter {

    const val DEFAULT_TEMPLATE = "Pembayaran GoPay masuk, {nominal}"

    fun render(
        template: String,
        amount: Long,
        senderOrOutlet: String?,
        timeText: String,
        appName: String = "GoPay Merchant",
        rawBody: String = ""
    ): String {
        val base = template.trim()
        if (base.isEmpty()) {
            return IndonesianTerbilang.buildSpokenText(amount)
        }

        val nominalWords = "${IndonesianTerbilang.convert(amount)} rupiah"
        val pengirim = senderOrOutlet?.trim()?.takeIf { it.isNotEmpty() } ?: "pelanggan"

        val rendered = base
            .replace("{nominal}", nominalWords, ignoreCase = true)
            .replace("{pengirim}", pengirim, ignoreCase = true)
            .replace("{waktu}", timeText.trim(), ignoreCase = true)
            .replace("{aplikasi}", appName.trim(), ignoreCase = true)
            .replace("{pesan}", rawBody.trim(), ignoreCase = true)
            .replace(Regex("\\s+"), " ")
            .trim()

        return if (rendered.isEmpty()) {
            IndonesianTerbilang.buildSpokenText(amount)
        } else {
            rendered
        }
    }
}
