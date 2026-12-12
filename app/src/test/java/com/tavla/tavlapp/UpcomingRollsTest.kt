package com.tavla.tavlapp

import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingRollsTest {
    @Test
    fun alternatesStartingWithFirst() {
        assertEquals(
            listOf(1 to 1, 2 to 2, 3 to 3, 4 to 4),
            upcomingRolls(listOf(1 to 1, 3 to 3), listOf(2 to 2, 4 to 4))
        )
    }

    @Test
    fun stopsWhenASideRunsOut() {
        assertEquals(listOf(1 to 1, 2 to 2, 3 to 3), upcomingRolls(listOf(1 to 1, 3 to 3), listOf(2 to 2)))
        assertEquals(emptyList<Pair<Int, Int>>(), upcomingRolls(emptyList(), listOf(2 to 2)))
    }
}
