package com.tavla.tavlapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Geri alinan, pes edilen, silinen ve yarim kalan islemlerin istatistige yansimasi. EMULATORDE calistirin. */
@RunWith(AndroidJUnit4::class)
class HistoryStatsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = DatabaseHelper(context)
    private var p1 = -1L
    private var p2 = -1L
    private val matches = mutableListOf<Long>()
    private var encounter = -1L

    @Before
    fun setUp() {
        val tag = System.nanoTime()
        p1 = db.addPlayer("HT1_$tag")
        p2 = db.addPlayer("HT2_$tag")
    }

    @After
    fun tearDown() {
        db.deleteMatches(matches)
        if (encounter != -1L) db.deleteRematchEncounter(encounter)
    }

    private fun newMatch() = db.startNewMatch(p1, p2, "Modern", 11).also { matches += it }

    @Test
    fun undoneRoundLeavesStatistics() {
        val m = newMatch()
        db.addRound(m, 1, p1, "SINGLE", false, 1)
        val mars = db.addRound(m, 2, p1, "MARS", true, 4)
        assertEquals(2, db.getPlayerStats(p1)!!.roundsWon)

        db.deleteRound(mars)

        val stats = db.getPlayerStats(p1)!!
        assertEquals(1, stats.roundsWon)
        assertEquals(1, stats.totalRounds)
        assertEquals(1, stats.singleWins)
        assertEquals(0, stats.doubleMarsWins)
        assertEquals(1, db.getMatchDetails(m)!!.player1Score)
    }

    @Test
    fun resignIsCountedAndShown() {
        val m = newMatch()
        db.addRound(m, 1, p2, "RESIGN", true, 2)
        val stats = db.getPlayerStats(p2)!!
        assertEquals(1, stats.roundsWon)
        assertEquals(0, stats.doubleSingleWins)
        val round = db.getMatchRounds(m).single()
        assertEquals("2P", round.combinedWinType)
        assertEquals("2× Pes", WinTypeUtils.typeToDisplayText(round.combinedWinType))
    }

    @Test
    fun tiedOrEmptyMatchHasNoWinner() {
        val empty = newMatch()
        assertEquals(0L, db.finishMatch(empty))
        assertEquals(0L, db.getMatchDetails(empty)!!.winnerId)
        assertEquals("Bos mac sayilmaz", 0, db.getPlayerStats(p1)!!.totalMatches)

        val tied = newMatch()
        db.addRound(tied, 1, p1, "SINGLE", false, 1)
        db.addRound(tied, 2, p2, "SINGLE", false, 1)
        assertEquals(0L, db.finishMatch(tied))
        assertEquals(0, db.getPlayerStats(p2)!!.matchesWon)
    }

    @Test
    fun deletedMatchLeavesStatistics() {
        val m = newMatch()
        db.addRound(m, 1, p1, "MARS", false, 2)
        assertEquals(p1, db.finishMatch(m))
        assertEquals(1, db.getPlayerStats(p1)!!.matchesWon)

        db.deleteMatch(m)

        val stats = db.getPlayerStats(p1)!!
        assertEquals(0, stats.totalMatches)
        assertEquals(0, stats.matchesWon)
        assertEquals(0, stats.roundsWon)
    }

    @Test
    fun rematchStoresDiceUsagePerPlayerAndTiedParty() {
        encounter = db.createRematchEncounter(p1, p2, 1, 3)
        assertTrue(db.generateAndSaveDiceSets(encounter, 1, 3))
        db.saveRematchGameResult(
            encounter, 0, 0, 1, p1, p2, p1, "RESIGN", 2, 2, 0, dicePairsUsed = 11,
            leftPairsUsed = 6, rightPairsUsed = 5
        )
        val game = db.getRematchGameResults(encounter, 1, 0).single()
        assertEquals(6, game.leftPairsUsed)
        assertEquals(5, game.rightPairsUsed)

        db.saveRematchPartyResult(encounter, 0, 1, 1, 1, null, 2)
        assertNull(db.getRematchPartyResults(encounter, 1).single().winnerId)
        assertEquals(0, db.getRematchEncounterStats(encounter).sumOf { it.totalPartiesWon })
    }

    @Test
    fun diceUsageSurvivesSaveAndLoad() {
        val usage = RematchDiceUsage(6, 5, 40, 33, 2, 1)
        usage.save(context, -99L)
        assertEquals(usage, RematchDiceUsage.load(context, -99L))
        RematchDiceUsage().save(context, -99L)
        assertEquals(20 to 1, RematchDiceUsage.pipsAndDoubles(listOf(4 to 4, 3 to 1)))
    }
}
