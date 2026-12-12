package com.tavla.tavlapp

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Skorboard ve zar ekranlari: katlama kilidi, geri al, pes kaydi. EMULATORDE calistirin. */
@RunWith(AndroidJUnit4::class)
class ScoreboardFlowTest {
    @get:Rule
    val ui = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = DatabaseHelper(context)
    private var p1 = -1L
    private var p2 = -1L
    private var encounter = -1L
    private var scenario: ActivityScenario<GameScoreActivity>? = null

    @Before
    fun setUp() {
        val tag = System.nanoTime() % 100000
        p1 = db.addPlayer("A$tag")
        p2 = db.addPlayer("B$tag")
    }

    @After
    fun tearDown() {
        scenario?.close()
        db.deleteMatches(db.getMatchesBetweenPlayers(p1, p2).map { it.id })
        if (encounter != -1L) db.deleteRematchEncounter(encounter)
    }

    private fun launch(target: Int = 11, extras: Intent.() -> Unit = {}) {
        scenario = ActivityScenario.launch(Intent(context, GameScoreActivity::class.java).apply {
            putExtra("player1_id", p1)
            putExtra("player2_id", p2)
            putExtra("player1_name", "Ali")
            putExtra("player2_name", "Veli")
            putExtra("game_type", "Modern")
            putExtra("rounds", target)
            extras()
        })
        // Zar atici aciksa zar ekrani kendiliginden acilir
        ui.waitUntil(20_000) { shown("Geri Al") || shown("KATLA") || shown("ZARLAR") }
    }

    private fun launchRematch(extras: Intent.() -> Unit = {}) {
        encounter = db.createRematchEncounter(p1, p2, 2, 5)
        assertTrue(db.generateAndSaveDiceSets(encounter, 2, 5))
        launch(5) {
            putExtra("is_rematch_mode", true)
            putExtra("encounter_id", encounter)
            putExtra("total_parties", 2)
            extras()
        }
    }

    private fun waitFor(text: String) = ui.waitUntil(20_000) {
        ui.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    private fun tap(text: String, index: Int = 0) {
        waitFor(text)
        ui.onAllNodes(hasText(text) and hasClickAction())[index].performClick()
        ui.waitForIdle()
    }
    private fun shown(text: String) =
        ui.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tapSingle() = tap("1P")

    private fun match() = db.getMatchesBetweenPlayers(p1, p2).first()
    private fun rounds() = db.getMatchRounds(match().id)
    private fun games() = db.getRematchGameResults(encounter, 1, 0)

    @Test
    fun pendingDoubleLocksScoreboard() {
        launch()
        tap("KATLA")
        waitFor("cevap vermeli")

        tapSingle()
        tap("Geri Al")
        tap("Maçı\nSonlandır")

        assertEquals(0, rounds().size)
        assertFalse(shown("Evet, Sonlandır"))
        assertTrue(shown("cevap vermeli"))

        tap("İPTAL")
        assertFalse(shown("cevap vermeli"))
        tapSingle()
        assertEquals("Iptal edilen katlama puani etkilememeli", 1, rounds().single().score)
    }

    @Test
    fun undoingDoubleKeepsPreviousRound() {
        launch()
        tapSingle()
        tap("KATLA"); tap("KABUL")
        tap("Geri Al")
        assertEquals("Katlama geri alininca onceki el silinmemeli", 1, rounds().size)

        tapSingle()
        assertEquals("Kup x1'e donmeli", listOf(1, 1), rounds().map { it.score })

        tap("Geri Al"); tap("Geri Al")
        assertEquals(0, rounds().size)
        assertEquals(0, match().player1Score + match().player2Score)
    }

    @Test
    fun resignScoresCubeBeforeOffer() {
        launch()
        tap("KATLA"); tap("KABUL")
        tap("KATLA"); tap("PES")
        val round = rounds().single()
        assertEquals("RESIGN", round.winType)
        assertEquals(2, round.score)

        tap("Geri Al")
        assertEquals(0, rounds().size)
        tapSingle()
        assertEquals("Pes geri alininca kup x2 kalmali", 2, rounds().single().score)
    }

    @Test
    fun diceScreenResignIsSaved() {
        scenario = null
        launch { putExtra("use_dice_roller", true) }
        waitFor("KAPAT")
        tap("KATLA")
        waitFor("Katlama teklifi")
        tap("KAPAT")
        assertTrue("Cevapsiz teklifle zar ekrani kapanmamali", shown("Katlama teklifi"))
        tap("PES")
        ui.waitUntil(20_000) { rounds().isNotEmpty() }
        val round = rounds().single()
        assertEquals("RESIGN", round.winType)
        assertEquals(1, round.score)
        assertEquals("Katlayan kazanmali", p1, round.winnerId)
    }

    @Test
    fun diceScreenMatchWinAsksConfirmation() {
        launch(1) { putExtra("use_dice_roller", true) }
        waitFor("KAPAT")
        tap("KATLA"); tap("PES")
        waitFor("Maç Sonu Onayı")
        assertEquals(0, rounds().size)
        tap("Evet, Onayla")
        assertEquals(1, rounds().size)
        assertEquals(p1, match().winnerId)
    }

    @Test
    fun rematchUndoRestoresProgress() {
        launchRematch()
        tapSingle(); tap("Atla (pip=0)")
        assertEquals(1, games().size)
        assertEquals(1, db.getRematchEncounter(encounter)!!.currentGameIndex)

        tap("KATLA"); tap("KABUL"); tap("Geri Al")
        assertEquals("Katlama geri alininca onceki el silinmemeli", 1, games().size)

        tap("Geri Al")
        assertEquals(0, games().size)
        assertEquals(0, db.getRematchEncounter(encounter)!!.currentGameIndex)
        assertEquals(0, db.getRematchEncounterStats(encounter).sumOf { it.totalPoints })
    }

    @Test
    fun rematchDiceScreenLocksAndSavesResign() {
        launchRematch()
        tap("🎲 Zarlar")
        waitFor("SKOR ▶")
        tap("KATLA")
        tap("SKOR ▶")
        assertTrue("Cevapsiz teklifle zar ekrani kapanmamali", shown("KABUL"))
        tap("PES")
        ui.waitUntil(20_000) { games().isNotEmpty() }
        val game = games().single()
        assertEquals("RESIGN", game.winType)
        assertEquals(1, game.finalScore)
        assertEquals(1, game.cubeValue)
        assertEquals("Katlayan kazanmali", game.doublerPlayerId, game.winnerId)
    }

    /** Acilis + karsi tarafin ilk zari atilir; sira, katlayabilecek olan ilk oyuncudadir */
    private fun playOpening(): RematchDiceSet {
        val set = db.getDiceSetForGame(encounter, 0, 0, 1)!!
        tap("🎲 Zarlar")
        tap("A\nÇ\nI\nL\nI\nŞ\n\nZ\nA\nR")
        tap("B\nE\nK\nL\nE")
        return set
    }

    private fun tapLast(text: String) {
        ui.onAllNodes(hasText(text) and hasClickAction()).onLast().performClick()
        ui.waitForIdle()
    }

    private fun assertDice(expected: Pair<Int, Int>) {
        ui.onNodeWithContentDescription("Zar ${expected.first}-${expected.second}").assertExists()
    }

    @Test
    fun futureDiceContinueAfterResignOnDiceScreen() {
        launchRematch()
        val set = playOpening()
        val p1First = set.getFirstPlayer() == 1
        val offerer = if (p1First) set.player1Dice else set.player2Dice
        val other = if (p1First) set.player2Dice else set.player1Dice

        tap("KATLA", if (p1First) 0 else 1)
        tap("PES")
        waitFor("İleriki zarları görmek ister misiniz?")
        assertEquals("Pencere kapanmadan sonuc yazilmamali", 0, games().size)
        tap("Evet, Göster")

        val roll = "Z\nA\nR\n\nA\nT"
        tapLast(roll); assertDice(offerer[0])
        tapLast("B\nE\nK\nL\nE"); assertDice(offerer[0]) // sira disi basis zar atmaz
        tapLast(roll); assertDice(other[1]) // other[0] oyunda kullanildi
        tapLast(roll); assertDice(offerer[1])
        tapLast("◀ ÖNCEKİ"); assertDice(other[1])
        Thread.sleep(1500)

        tap("KAPAT")
        ui.waitUntil(20_000) { games().isNotEmpty() }
        val game = games().single()
        assertEquals("RESIGN", game.winType)
        assertEquals(1, game.finalScore)
        assertEquals(if (p1First) p1 else p2, game.winnerId)
        assertEquals("Izlenen zarlar kullanilmis sayilmamali", 1, game.leftPairsUsed + game.rightPairsUsed)
        assertEquals(1, db.getRematchEncounter(encounter)!!.currentGameIndex)
    }

    @Test
    fun futureDiceAskedAfterResignOnScoreboard() {
        launchRematch()
        val set = playOpening()
        val p1First = set.getFirstPlayer() == 1
        tap("SKOR ▶")
        waitFor("🎲 Zarlar")

        tap("KATLA", if (p1First) 0 else 1)
        tap("PES")
        tap("Evet, Göster")
        tapLast("Z\nA\nR\n\nA\nT")
        assertDice((if (p1First) set.player1Dice else set.player2Dice)[0])
        tap("KAPAT")

        tap("Atla (pip=0)")
        val game = games().single()
        assertEquals("RESIGN", game.winType)
        assertEquals(if (p1First) p1 else p2, game.winnerId)

        // Yeni elde zar ekrani henuz kullanilmadi: soru cikmaz
        tap("KATLA"); tap("PES")
        waitFor("Atla (pip=0)")
        assertFalse(shown("İleriki zarları"))
    }

    // === TEKLI MAC: SAKLI ZAR SETLERI ===

    private fun dice(gameIndex: Int = 0) = db.getMatchDiceGame(match().id, gameIndex)!!
    private fun waitDice(condition: (MatchDiceGame) -> Boolean) = ui.waitUntil(20_000) { condition(dice()) }

    /** Acilisi yapar ve ilk hamleyi (acilis zarlariyla) oynatir; ilk oyuncuyu dondurur */
    private fun singleOpening(): Int {
        tap("ZARLAR")
        tap("İLK HAMLE")
        waitDice { it.turn != 0 }
        assertEquals(dice().set.getFirstPlayer(), dice().turn)
        return dice().turn
    }

    @Test
    fun singleMatchUsesStoredDiceInOrder() {
        launch(3) { putExtra("use_dice_roller", true) }
        assertEquals("Hedef 3 icin 2x3-1 oyun", 5, db.getMatchDiceUsage(match().id).size)
        val set = dice().set
        assertEquals(200, set.player1Dice.size)

        val first = singleOpening()
        val second = 3 - first
        tap("HAMLEYİ TAMAMLA")
        waitDice { it.turn == second && !it.rolled }

        tap("BEKLİYOR") // sirasi olmayan basarsa zar atilmaz
        Thread.sleep(500)
        assertEquals(0, dice().p1Used + dice().p2Used)

        val roll = ui.onNode(hasText("ZAR AT") and hasClickAction())
        roll.performClick(); roll.performClick() // cift basis tek zar harcar
        waitDice { it.turn == first && !it.rolled }
        assertEquals(1, if (second == 1) dice().p1Used else dice().p2Used)
        assertEquals(0, if (first == 1) dice().p1Used else dice().p2Used)
        assertEquals("Set degismemeli", set, dice().set)

        // Siradaki oyuncu katlar, rakip pes eder: kalan zarlar sakli setten gelir
        tap("KATLA", first - 1); tap("PES"); tap("Evet, Göster")
        val offerer = if (first == 1) set.player1Dice else set.player2Dice
        val other = if (first == 1) set.player2Dice else set.player1Dice
        val rollLabel = "Z\nA\nR\n\nA\nT"
        tapLast(rollLabel); assertDice(offerer[0])
        tapLast(rollLabel); assertDice(other[1])
        tapLast("KAPAT")
        ui.waitUntil(20_000) { rounds().isNotEmpty() }
        assertEquals(if (first == 1) p1 else p2, rounds().single().winnerId)
        assertEquals("Izlenen zarlar sayilmamali", 1, dice().p1Used + dice().p2Used)
        assertEquals("Sonraki oyun baslamamis olmali", 0, dice(1).turn)
    }

    @Test
    fun singleMatchResumesAndUndoRestoresDice() {
        launch(5) { putExtra("use_dice_roller", true) }
        singleOpening()
        tap("KAPAT")
        tap("Zar At")
        waitFor("HAMLEYİ TAMAMLA") // acilis tekrar edilmez
        assertFalse(shown("ZARLAR"))
        tap("HAMLEYİ TAMAMLA"); tap("ZAR AT")
        waitDice { it.p1Used + it.p2Used == 1 && !it.rolled }
        tap("KAPAT")
        waitFor("Geri Al")
        tap("📋 Zar Setleri")
        waitFor("Ali ${dice().p1Used} • ")
        assertTrue(shown("Ali ${dice().p1Used} • Veli ${dice().p2Used} zar"))
        assertTrue("Sonraki oyunlar listede olmali", shown("kullanılmadı"))
        Thread.sleep(1500)
        tapLast("Kapat")

        tapSingle()
        db.updateMatchDiceProgress(match().id, 1, 4, 3, 1, false)
        tap("Geri Al")
        assertEquals("Donulen oyun kaldigi yerden surmeli", 1, dice().p1Used + dice().p2Used)
        assertEquals("Sonraki oyunun zarlari basa donmeli", 0, dice(1).p1Used + dice(1).turn)
    }

    @Test
    fun singleMatchClockRunsInBothButtonModes() {
        for (singleButton in listOf(true, false)) {
            launch { putExtra("use_timer", true); putExtra("use_single_button_for_timer_and_dice", singleButton) }
            val first = singleOpening()
            tap(if (singleButton) "ZAR+SÜRE" else "BİTİŞ BEKLENİYOR")
            waitDice { it.turn == 3 - first }
            ui.waitUntil(15_000) { shown("9s") || shown("8s") }
            scenario?.close()
            db.deleteMatches(db.getMatchesBetweenPlayers(p1, p2).map { it.id })
        }
    }

    // === ROVANS: SAAT VE TARAF DEGISTIRME ===

    @Test
    fun rematchTimeExpiryGivesOnePointToOpponentWhenSwapped() {
        launchRematch {
            putExtra("use_timer", true)
            putExtra("reserve_time", 4)
            putExtra("delay_time", 4)
        }
        val firstIsP1 = db.getDiceSetForGame(encounter, 0, 0, 1)!!.getFirstPlayer() == 1
        // Kup x2 iken sure bitse de 1 puan yazilir
        tap("KATLA"); tap("KABUL")
        tap("🎲 Zarlar")
        tap("A\nÇ\nI\nL\nI\nŞ\n\nZ\nA\nR")
        tap("⇄")
        ui.waitUntil(40_000) { shown("SURE BITTI!") }
        tap("TAMAM")
        ui.waitUntil(20_000) { games().isNotEmpty() }
        val game = games().single()
        assertEquals(1, game.finalScore)
        assertEquals("Suresi dolan ilk oyuncu kaybeder", if (firstIsP1) p2 else p1, game.winnerId)
    }

    @Test
    fun rematchFutureDiceAfterSwap() {
        launchRematch()
        val set = playOpening()
        tap("⇄")
        val p1First = set.getFirstPlayer() == 1
        tap("KATLA", if (p1First) 1 else 0) // oyuncular taraf degistirdi
        tap("PES"); tap("Evet, Göster")
        val roll = "Z\nA\nR\n\nA\nT"
        tapLast(roll); assertDice((if (p1First) set.player1Dice else set.player2Dice)[0])
        tapLast(roll); assertDice((if (p1First) set.player2Dice else set.player1Dice)[1])
        tap("KAPAT")
        ui.waitUntil(20_000) { games().isNotEmpty() }
        assertEquals(if (p1First) p1 else p2, games().single().winnerId)
    }

    @Test
    fun traditionalMatchUsesStoredDice() {
        launch(5) { putExtra("use_dice_roller", true); putExtra("game_type", "Geleneksel") }
        tap("ZARLAR")
        waitDice { it.turn != 0 }
        val first = dice().turn
        tap("ZAR AT")
        waitDice { it.turn == 3 - first && !it.rolled }
        assertEquals(1, if (first == 1) dice().p1Used else dice().p2Used)
    }

    @Test
    fun historyShowsPartyNameAndDiceUsage() {
        val m = db.startNewMatch(p1, p2, "Modern", 3)
        db.generateMatchDiceSets(m, 3)
        db.addRound(m, 1, p1, "SINGLE", false, 1)
        db.updateMatchDiceProgress(m, 0, 12, 11, 1, false)
        encounter = db.createRematchEncounter(p1, p2, 2, 5)

        ActivityScenario.launch<GameHistoryActivity>(Intent(context, GameHistoryActivity::class.java)).use {
            waitFor("partisi")
            Thread.sleep(2000)
        }
        ActivityScenario.launch<MatchDetailActivity>(
            Intent(context, MatchDetailActivity::class.java).putExtra("match_id", m)
        ).use {
            waitFor("partisi")
            ui.onNode(hasScrollAction()).performScrollToNode(hasText("Kullanılan zar seti", substring = true))
            assertTrue(shown(" 12 • "))
            Thread.sleep(1000)
        }
        db.deleteMatch(m)
        assertEquals("Mac silinince zar setleri de silinmeli", 0, db.getMatchDiceUsage(m).size)
    }
}
