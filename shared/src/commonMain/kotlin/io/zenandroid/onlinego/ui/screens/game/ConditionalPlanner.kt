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
  val canDeleteLine: Boolean get() = selectedLine in lines
  val isBlocked: Boolean get() = saving || saveFailed || confirmingDiscard || confirmingRemoval || replyChange != null
  val removalAffectsOtherLines: Boolean get() = draft.linesThrough(path).size > 1
  private val removalAffectsLaterMoves: Boolean
    get() = path.isNotEmpty() && draft.linesThrough(path).any { it.size > path.size }
  val variation: Variation get() = Variation(rootMoveNumber, path)

  fun play(move: Cell): ConditionalPlanner {
    val lostReply = draft.replyLostByPlaying(path, move)
    return if (lostReply != null) copy(replyChange = ReplyChange(lostReply, move)) else playNow(move)
  }

  fun confirmReplyChange(): ConditionalPlanner =
    replyChange?.let { playNow(it.to) } ?: this

  fun dismissReplyChange() = copy(replyChange = null)

  fun previous() = copy(path = path.dropLast(1))

  fun next() = copy(path = selectedLine.take(path.size + 1))

  fun select(line: List<Cell>) = copy(selectedLine = line, path = line)

  fun showMove(index: Int) = copy(path = selectedLine.take(index + 1))

  fun deleteSelectedLine() = withDraft(draft.deleteLine(selectedLine), emptyList())

  fun removeShownMove(): ConditionalPlanner =
    if (removalAffectsLaterMoves) copy(confirmingRemoval = true) else removeNow()

  fun confirmRemoval(): ConditionalPlanner = if (confirmingRemoval) removeNow() else this

  fun dismissRemoval() = copy(confirmingRemoval = false)

  private fun removeNow() = withDraft(draft.removeMoveAt(path), path.dropLast(1))

  private fun playNow(move: Cell) = withDraft(draft.play(path, move), path + move)

  private fun withDraft(draft: ConditionalMoveTree, path: List<Cell>) = copy(
    draft = draft,
    path = path,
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
      return merged.copy(path = merged.path.take((shownMoveNumber - rootMoveNumber).coerceAtLeast(0)))
    }
  }
}
