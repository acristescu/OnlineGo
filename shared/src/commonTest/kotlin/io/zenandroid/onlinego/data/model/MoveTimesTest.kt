package io.zenandroid.onlinego.data.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MoveTimesTest {
  private fun timesOf(vararg millis: Number?) =
    MoveTimes.of(millis.map { listOf(3.0, 4.0, it) })

  private val playedWhileAway = timesOf(28_763_600.0, 10_439_000.0, 24_802_500.0, 300.0, 2_600.0, 300.0, 5_100.0)

  @Test
  fun `replies played while away are found even after the opponent answered`() {
    assertEquals(setOf(6, 4), playedWhileAway.automaticMovesEndingAt(6))
  }

  @Test
  fun `your own next move clears the replies before it`() {
    val moved = playedWhileAway.withMove(8, listOf(3.0, 4.0, 60_000.0))
    assertEquals(emptySet(), moved.automaticMovesEndingAt(8))
  }

  @Test
  fun `slow moves and unknown times are not automatic`() {
    val times = timesOf(100, 1_000, 999, null)
    assertFalse(times.isAutomatic(1))
    assertFalse(times.isAutomatic(2))
    assertTrue(times.isAutomatic(3))
    assertFalse(times.isAutomatic(4))
    assertFalse(times.isAutomatic(5))
    assertEquals(emptySet(), timesOf().automaticMovesEndingAt(-1))
  }

  @Test
  fun `a replayed move number replaces the old time`() {
    assertFalse(timesOf(5_000, 200).withMove(2, listOf(3.0, 4.0, 9_000.0)).isAutomatic(2))
    assertFalse(timesOf(5_000, 200).withMove(2, listOf(3.0, 4.0)).isAutomatic(2))
  }

  @Test
  fun `watching one reply does not hide an earlier missed one`() {
    val watched = emptySet<Int>().withWatchedMove(6, playedWhileAway)
    assertEquals(setOf(4), playedWhileAway.automaticMovesEndingAt(6) - watched)
  }

  @Test
  fun `watched replies stay watched when the opponent also answers instantly`() {
    val times = timesOf(60_000, 300, 400, 300, 500)
    val watched = (1..5).fold(emptySet<Int>()) { watched, number -> watched.withWatchedMove(number, times) }
    assertEquals(emptySet(), times.automaticMovesEndingAt(4) - watched)
  }

  @Test
  fun `watched replies from earlier in the game are forgotten`() {
    val times = timesOf(60_000, 300, 60_000, 60_000, 60_000, 300)
    assertEquals(setOf(6), setOf(2).withWatchedMove(6, times))
  }

  @Test
  fun `a move you think about changes nothing`() {
    assertEquals(setOf(4), setOf(4).withWatchedMove(5, playedWhileAway))
  }

  @Test
  fun `only moves played after the board was opened count as seen`() {
    val lastMoveAt = 1_800_000_000_000
    assertEquals(emptyList(), playedWhileAway.movesPlayedSince(lastMoveAt + 1, lastMoveAt, 7))
    assertEquals(listOf(7), playedWhileAway.movesPlayedSince(lastMoveAt - 5_000, lastMoveAt, 7))
    assertEquals(listOf(4, 5, 6, 7), playedWhileAway.movesPlayedSince(lastMoveAt - 8_100, lastMoveAt, 7))
  }

  @Test
  fun `unknown times stop the search for seen moves`() {
    assertEquals(listOf(3), timesOf(100, 100, null).movesPlayedSince(0, 1_000, 3))
  }
}
