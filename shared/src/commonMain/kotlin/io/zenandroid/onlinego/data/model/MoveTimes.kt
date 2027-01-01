package io.zenandroid.onlinego.data.model

import androidx.compose.runtime.Immutable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val AUTOMATIC_MOVE_LIMIT = 1.seconds

@Immutable
data class MoveTimes(private val times: Map<Int, Duration> = emptyMap()) {

  fun withMove(number: Int, move: List<Any?>): MoveTimes =
    MoveTimes(timeOf(move)?.let { times + (number to it) } ?: (times - number))

  fun isAutomatic(number: Int): Boolean =
    number > 1 && times[number]?.let { it < AUTOMATIC_MOVE_LIMIT } == true

  fun automaticMovesEndingAt(number: Int): Set<Int> =
    generateSequence(number) { it - 2 }.takeWhile(::isAutomatic).toSet()

  fun movesPlayedSince(start: Long, lastMoveAt: Long, moveCount: Int): List<Int> {
    var playedAt = lastMoveAt
    return (moveCount downTo 1).takeWhile { number ->
      val isPlayedSinceStart = playedAt >= start
      playedAt -= times[number]?.inWholeMilliseconds ?: Long.MAX_VALUE / 2
      isPlayedSinceStart
    }.reversed()
  }

  companion object {
    fun of(moves: List<List<Any?>>): MoveTimes = MoveTimes(
      moves.withIndex().mapNotNull { (index, move) -> timeOf(move)?.let { index + 1 to it } }.toMap()
    )

    private fun timeOf(move: List<Any?>): Duration? =
      (move.getOrNull(2) as? Number)?.toDouble()?.milliseconds
  }
}

fun Set<Int>.withWatchedMove(number: Int, moveTimes: MoveTimes): Set<Int> =
  if (moveTimes.isAutomatic(number)) {
    intersect(moveTimes.automaticMovesEndingAt(number) + moveTimes.automaticMovesEndingAt(number - 1)) + number
  } else this
