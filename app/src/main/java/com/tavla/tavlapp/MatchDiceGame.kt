package com.tavla.tavlapp

/**
 * Tekli macta bir oyunun sakli zar seti ve nerede kalindigi.
 * Mac basinda hedef X icin 2X-1 oyunluk set uretilir (rovansla ayni: oyuncu basina 200 cift zar).
 */
data class MatchDiceGame(
    val gameIndex: Int,         // 0'dan baslar
    val set: RematchDiceSet,
    val p1Used: Int,            // Oyuncu 1'in kullandigi zar sayisi
    val p2Used: Int,
    val turn: Int,              // Sirasi gelen oyuncu (1/2); 0 = acilis henuz yapilmadi
    val rolled: Boolean         // Sirasi gelen oyuncu zarini atti, hamlesini tamamlamadi
) {
    /** Ekranda acik duran zar; ilk hamle acilis zarlariyla oynanir */
    val openRoll: Pair<Int, Int>?
        get() {
            if (!rolled) return null
            val used = if (turn == 1) p1Used else p2Used
            val dice = if (turn == 1) set.player1Dice else set.player2Dice
            return if (used == 0) set.startingDicePlayer1 to set.startingDicePlayer2 else dice.getOrNull(used - 1)
        }

    /** Pes edilmeseydi [player]'a gelecek zarlar. Katlayan [offerer] atip oynamadiysa o zar da dahildir. */
    fun upcomingDice(player: Int, offerer: Int): List<Pair<Int, Int>> {
        val used = if (player == 1) p1Used else p2Used
        val replayLast = player == offerer && player == turn && rolled && used > 0
        return (if (player == 1) set.player1Dice else set.player2Dice).drop(if (replayLast) used - 1 else used)
    }
}

/** Bir oyunda kimin kac zar kullandigi */
data class MatchDiceUsage(val gameIndex: Int, val p1Used: Int, val p2Used: Int)
