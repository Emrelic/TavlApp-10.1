package com.tavla.tavlapp

import org.junit.Assert.assertEquals
import org.junit.Test

class PartyNameTest {
    @Test
    fun usesTurkishDate() {
        assertEquals("Mustafa-Emre 12 Aralık 2026 partisi", partyName("Mustafa", "Emre", "2026-12-12 18:30:00"))
    }

    @Test
    fun worksWithoutDate() {
        assertEquals("Mustafa-Emre partisi", partyName("Mustafa", "Emre", ""))
    }
}
