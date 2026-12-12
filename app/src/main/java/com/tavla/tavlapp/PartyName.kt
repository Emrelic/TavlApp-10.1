package com.tavla.tavlapp

import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Parti adi: "Mustafa-Emre 12 Aralık 2026 partisi".
 * Kayitlardaki isim ve tarihten hesaplanir; bu yuzden eski partilerde de gorunur.
 *
 * @param dbDate veritabani tarihi (yyyy-MM-dd HH:mm:ss)
 */
fun partyName(player1Name: String, player2Name: String, dbDate: String): String {
    val day = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dbDate)
            ?.let { SimpleDateFormat("d MMMM yyyy", Locale("tr", "TR")).format(it) }
    } catch (e: Exception) {
        null
    }
    return listOfNotNull("$player1Name-$player2Name", day, "partisi").joinToString(" ")
}
