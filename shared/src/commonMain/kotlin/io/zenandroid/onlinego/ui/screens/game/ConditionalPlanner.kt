package io.zenandroid.onlinego.ui.screens.game

import androidx.compose.runtime.Immutable
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.Variation

@Immutable
data class ConditionalPlanner(
  val rootMoveNumber: Int,
  val opponentColor: StoneType,
  val saved: ConditionalMoveTree,
  val draft: ConditionalMoveTree = saved,
  val path: List<Cell> = emptyList(),
  val selectedLine: List<Cell> = draft.lines.firstOrNull().orEmpty(),
  val foldedMoves: Set<List<Cell>> = emptySet(),
  val replyChange: ReplyChange? = null,
  val confirmingRemoval: Boolean = false,
  val confirmingDiscard: Boolean = false,
  val saving: Boolean = false,
  val saveFailed: Boolean = false,
) {
  @Immutable
  data class ReplyChange(val from: Cell, val to: Cell)

  val lines: List<List<Cell>> = draft.lines
  val hasChanges: Boolean get() = draft != saved
  val isReplyNext: Boolean get() = path.size % 2 == 1
  val canGoBack: Boolean get() = path.isNotEmpty()
  val canGoForward: Boolean get() = path.size < selectedLine.size
  val isBlocked: Boolean get() = saving || saveFailed || confirmingDiscard || confirmingRemoval || replyChange != null
  val linesAffectedByRemoval: Int get() = draft.linesThrough(path).size
  private val removalAffectsLaterMoves: Boolean
    get() = path.isNotEmpty() && draft.linesThrough(path).any { it.size > path.size }
  private val isBeforeUnansweredMove: Boolean
    get() = !isReplyNext && selectedLine.size == path.size + 1
  val variation: Variation get() = Variation(rootMoveNumber, path)

  fun play(move: Cell): ConditionalPlanner {
    val lostReply = draft.replyLostByPlaying(path, move)
    return when {
      lostReply != null -> copy(replyChange = ReplyChange(lostReply, move))
      isBeforeUnansweredMove && move !in draft.plannedMovesAfter(path) ->
        withDraft(draft.replaceLastMove(selectedLine, move), path + move)
      else -> playNow(move)
    }
  }

  fun confirmReplyChange(): ConditionalPlanner =
    replyChange?.let { playNow(it.to) } ?: this

  fun dismissReplyChange() = copy(replyChange = null)

  fun previous() = showing(path.dropLast(1))

  fun next() = showing(selectedLine.take(path.size + 1))

  fun showMove(path: List<Cell>) = showing(path).copy(
    selectedLine = if (selectedLine.take(path.size) == path) selectedLine else draft.lineThrough(path)
  )

  fun unfold(path: List<Cell>) = copy(foldedMoves = foldedMoves.unfoldedAt(path))

  fun removeShownMove(): ConditionalPlanner =
    if (removalAffectsLaterMoves) copy(confirmingRemoval = true) else removeNow()

  fun confirmRemoval(): ConditionalPlanner = if (confirmingRemoval) removeNow() else this

  fun dismissRemoval() = copy(confirmingRemoval = false)

  private fun removeNow() = withDraft(draft.removeMoveAt(path), path.dropLast(1))

  private fun playNow(move: Cell) = withDraft(draft.play(path, move), path + move)

  private fun showing(path: List<Cell>) = unfold(path).copy(path = path)

  private fun withDraft(draft: ConditionalMoveTree, path: List<Cell>) = showing(path).copy(
    draft = draft,
    selectedLine = draft.lineThrough(path),
    replyChange = null,
    confirmingRemoval = false,
  )

  companion object {
    fun open(
      rootMoveNumber: Int,
      opponentColor: StoneType,
      saved: ConditionalMoveTree,
      explored: Variation?,
      shownMoveNumber: Int,
    ): ConditionalPlanner {
      val planner = ConditionalPlanner(rootMoveNumber, opponentColor, saved)
      val moves = explored?.takeIf { it.rootMoveNo == rootMoveNumber }?.moves.orEmpty()
      val firstConflict = moves.indices.firstOrNull { index ->
        val plannedReply = saved.replyTo(moves.take(index))
        plannedReply != null && plannedReply != moves[index]
      } ?: moves.size
      val merged = moves.take(firstConflict).fold(planner) { current, move -> current.playNow(move) }
      return merged.copy(foldedMoves = merged.draft.movesToFold())
        .showing(merged.path.take((shownMoveNumber - rootMoveNumber).coerceAtLeast(0)))
    }
  }
}
