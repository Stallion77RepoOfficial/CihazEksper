package com.cihazeksper.app.hardware

/**
 * Hafta 4 — Android 10+ Play politikasina uygun tamamen yerel (offline) IMEI Luhn dogrulayicisi.
 * Uygulama READ_PHONE_STATE kullanmaz; kullanicinin *#06# ile gorup girdigi 15 haneli IMEI'yi
 * matematiksel Luhn kontrol basamagi ve TAC/Seri yapisina gore dogrular.
 */
data class ImeiValidationResult(
    val isValid: Boolean,
    val normalizedImei: String,
    val tac: String,
    val serialNumber: String,
    val checkDigit: Int?,
    val expectedCheckDigit: Int?,
    val message: String
)

object ImeiValidator {

    fun validate(rawInput: String): ImeiValidationResult {
        val cleaned = rawInput.filter { !it.isWhitespace() && it != '-' }
        if (cleaned.isEmpty()) {
            return ImeiValidationResult(
                isValid = false,
                normalizedImei = "",
                tac = "",
                serialNumber = "",
                checkDigit = null,
                expectedCheckDigit = null,
                message = "IMEI alanı boş olamaz. Telefon tuş takımından *#06# yazıp 15 haneli numarayı girin."
            )
        }
        if (!cleaned.all { it.isDigit() }) {
            return ImeiValidationResult(
                isValid = false,
                normalizedImei = cleaned,
                tac = "",
                serialNumber = "",
                checkDigit = null,
                expectedCheckDigit = null,
                message = "Geçersiz karakter: IMEI yalnızca 0-9 rakamlarından oluşmalıdır."
            )
        }
        if (cleaned.length != 15) {
            return ImeiValidationResult(
                isValid = false,
                normalizedImei = cleaned,
                tac = "",
                serialNumber = "",
                checkDigit = null,
                expectedCheckDigit = null,
                message = "IMEI tam 15 hane olmalıdır (girilen: ${cleaned.length} hane)."
            )
        }
        if (cleaned.toSet().size == 1) {
            return ImeiValidationResult(
                isValid = false,
                normalizedImei = cleaned,
                tac = cleaned.substring(0, 8),
                serialNumber = cleaned.substring(8, 14),
                checkDigit = cleaned[14].digitToInt(),
                expectedCheckDigit = null,
                message = "Tüm haneleri aynı olan IMEI (${cleaned}) geçersiz / sahtedir."
            )
        }

        val expected = computeLuhnCheckDigit(cleaned.substring(0, 14))
        val actual = cleaned[14].digitToInt()
        val tac = cleaned.substring(0, 8)
        val serial = cleaned.substring(8, 14)

        return if (actual == expected) {
            ImeiValidationResult(
                isValid = true,
                normalizedImei = cleaned,
                tac = tac,
                serialNumber = serial,
                checkDigit = actual,
                expectedCheckDigit = expected,
                message = "Luhn doğrulaması GEÇTİ (TAC: $tac · Seri: $serial · Kontrol: $actual). Klon/kayıt teyidi için BTK sorgusu yapabilirsiniz."
            )
        } else {
            ImeiValidationResult(
                isValid = false,
                normalizedImei = cleaned,
                tac = tac,
                serialNumber = serial,
                checkDigit = actual,
                expectedCheckDigit = expected,
                message = "Luhn doğrulaması BAŞARISIZ! Son hane $actual yerine $expected olmalıydı — hatalı giriş veya geçersiz IMEI."
            )
        }
    }

    fun computeLuhnCheckDigit(first14Digits: String): Int {
        require(first14Digits.length == 14 && first14Digits.all { it.isDigit() })
        var sum = 0
        for (i in 0 until 14) {
            var d = first14Digits[i].digitToInt()
            if (i % 2 == 1) {
                d *= 2
                if (d > 9) d = (d / 10) + (d % 10)
            }
            sum += d
        }
        return (10 - (sum % 10)) % 10
    }
}
