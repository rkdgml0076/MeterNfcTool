package com.example.myapplication.nfc

object A113Command {
    const val PREFIX = "A113"
    private const val MAX_RAW = 0xFFFF

    fun formatDisplay(positive: String, negative: String): String {
        return "${formatSigned(positive, "+")}, ${formatSigned(negative, "-")} ton"
    }

    fun formatDisplay(raw: String, positiveDirection: Boolean): String {
        val sign = if (positiveDirection) "+" else "-"
        return "${formatSigned(raw, sign)} ton"
    }

    fun formatPayload(positive: String, negative: String): String {
        return "$PREFIX${toHex(positive)}${toHex(negative)}"
    }

    fun formatPayload(raw: String, positiveDirection: Boolean): String {
        return if (positiveDirection) {
            formatPayload(raw, "0")
        } else {
            formatPayload("0", raw)
        }
    }

    fun isValid(raw: String, positiveDirection: Boolean, meterDigits: String): Boolean {
        val magnitude = magnitudeOf(raw) ?: return false
        val value = toRaw(magnitude)
        val max = if (positiveDirection) MAX_RAW else maxNegativeRaw(meterDigits)
        return value <= max
    }

    /** 화면의 0.1, 2.1에서 숫자만 모아 칸 수로 되돌린다. 1은 0.1 ton이다. */
    fun magnitudeOf(input: String): String? {
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        if (digits.length > 5) return null
        val value = digits.toIntOrNull() ?: return null
        if (value > MAX_RAW) return null
        return value.toString()
    }

    fun formatInput(raw: String, negative: Boolean): String {
        if (raw.isBlank()) return ""
        val value = raw.toIntOrNull() ?: return ""
        val text = "${value / 10}.${value % 10}"
        return if (negative) "-$text" else text
    }

    fun isNegativeInput(input: String): Boolean = input.trim().startsWith("-")

    fun rawOf(input: String): Int = toRaw(input)

    /**
     * A105 검침값(0.001 ton)을 0.1 ton 칸 수로 바꾼 상한.
     * 검침값이 없으면 16비트 최대 6553.5 ton.
     */
    fun maxNegativeRaw(meterDigits: String): Int {
        val digits = meterDigits.filter { it.isDigit() }.take(8)
        if (digits.isEmpty()) return MAX_RAW
        return (digits.toLong() / 100L).coerceIn(0L, MAX_RAW.toLong()).toInt()
    }

    private fun formatSigned(raw: String, sign: String): String {
        val value = toRaw(raw)
        return "$sign${value / 10}.${value % 10}"
    }

    private fun toHex(raw: String): String = "%04X".format(toRaw(raw))

    private fun toRaw(raw: String): Int {
        val body = raw.trim().removePrefix("+").removePrefix("-")
        if (body.isEmpty() || body.any { !it.isDigit() }) return 0
        return body.toIntOrNull()?.coerceIn(0, MAX_RAW) ?: 0
    }
}
