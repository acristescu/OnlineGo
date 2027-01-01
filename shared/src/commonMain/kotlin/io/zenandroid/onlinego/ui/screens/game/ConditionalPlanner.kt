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
  val startsWithOwnMove: Boolean = false,
  val ownMove: Cell? = null,
  val isOwnMoveShown: Boolean = false,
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

  sealed interface GameUpdate {
    data class Continue(val planner: ConditionalPlanner) : GameUpdate
    data class Close(val opponentMove: Cell?) : GameUpdate
  }

  val lines: List<List<Cell>> = draft.lines
  val hasChanges: Boolean get() = draft != saved || ownMove != null
  val isBeforeOwnMove: Boolean get() = startsWithOwnMove && !isOwnMoveShown
  val isReplyNext: Boolean get() = path.size % 2 == 1
  val canGoBack: Boolean get() = shownMoves.isNotEmpty()
  val canGoForward: Boolean
    get() = if (isBeforeOwnMove) ownMove != null else path.size < selectedLine.size
  val isBlocked: Boolean get() = saving || saveFailed || confirmingDiscard || confirmingRemoval || replyChange != null
  val linesAffectedByRemoval: Int get() = draft.linesThrough(path).size
  private val removalAffectsLaterMoves: Boolean
    get() = canGoBack && draft.linesThrough(path).any { it.size > path.size }
  private val isBeforeUnansweredMove: Boolean
    get() = !isReplyNext && selectedLine.size == path.size + 1
  val shownMoves: List<Cell> get() = listOfNotNull(ownMove.takeIf { isOwnMoveShown }) + path
  val nextPlannedMoves: Set<Cell>
    get() = if (isBeforeOwnMove) setOfNotNull(ownMove) else draft.plannedMovesAfter(path)
  val nextMoveLabels: Map<Cell, String>
    get() = nextPlannedMoves.singleOrNull()?.let { mapOf(it to "X") }
      ?: nextPlannedMoves.withIndex().associate { (index, move) -> move to "ABCDEFGH"[index % 8].toString() }
  val variation: Variation get() = Variation(rootMoveNumber, shownMoves)

  fun play(move: Cell): ConditionalPlanner = when {
    !isBeforeOwnMove -> playPlanned(move)
    ownMove != null && ownMove != move && !draft.isEmpty -> copy(replyChange = ReplyChange(ownMove, move))
    else -> copy(ownMove = move, isOwnMoveShown = true)
  }

  private fun playPlanned(move: Cell): ConditionalPlanner {
    val lostReply = draft.replyLostByPlaying(path, move)
    return when {
      lostReply != null -> copy(replyChange = ReplyChange(lostReply, move))
      isBeforeUnansweredMove && move !in draft.plannedMovesAfter(path) ->
        withDraft(draft.replaceLastMove(selectedLine, move), path + move)
      else -> playNow(move)
    }
  }

  fun confirmReplyChange(): ConditionalPlanner = when {
    replyChange == null -> this
    isBeforeOwnMove -> withOwnMove(replyChange.to)
    else -> playNow(replyChange.to)
  }

  fun dismissReplyChange() = copy(replyChange = null)

  fun previous() = if (path.isEmpty()) showCurrentPosition() else showing(path.dropLast(1))

  fun next() = if (isBeforeOwnMove) copy(isOwnMoveShown = true) else showing(selectedLine.take(path.size + 1))

  fun showCurrentPosition() = showing(emptyList()).copy(isOwnMoveShown = false)

  fun showMove(path: List<Cell>) = showing(path).copy(
    selectedLine = if (selectedLine.take(path.size) == path) selectedLine else draft.lineThrough(path)
  )

  fun unfold(path: List<Cell>) = copy(foldedMoves = foldedMoves.unfoldedAt(path))

  fun removeShownMove(): ConditionalPlanner = when {
    !canGoBack -> this
    removalAffectsLaterMoves -> copy(confirmingRemoval = true)
    else -> removeNow()
  }

  fun confirmRemoval(): ConditionalPlanner = if (confirmingRemoval) removeNow() else this

  fun dismissRemoval() = copy(confirmingRemoval = false)

  fun afterMoves(moves: List<Cell>): GameUpdate {
    var current = this
    var opponentMove: Cell? = null
    moves.drop(rootMoveNumber).forEach { move ->
      if (!current.startsWithOwnMove) opponentMove = move
      current = current.afterMove(move)
        ?: return GameUpdate.Close(opponentMove.takeUnless { saving && current.isFinished })
    }
    return if (saving && current.isFinished) GameUpdate.Close(null) else GameUpdate.Continue(current)
  }

  private val isFinished: Boolean get() = ownMove == null && draft.isEmpty

  private fun afterMove(move: Cell): ConditionalPlanner? = when {
    !startsWithOwnMove -> draft.branches[move]?.let { afterExpectedMove(move, it) }
    move == ownMove -> withoutDialogs().copy(
      rootMoveNumber = rootMoveNumber + 1,
      startsWithOwnMove = false,
      ownMove = null,
      isOwnMoveShown = false,
    )
    else -> null
  }

  private fun afterExpectedMove(move: Cell, branch: ConditionalMoveTree.Branch): ConditionalPlanner {
    val played = listOfNotNull(move, branch.reply)
    val isReplyShown = path.size > 1 && path.first() == move
    return withoutDialogs().copy(
      rootMoveNumber = rootMoveNumber + 1,
      saved = saved.branches[move]?.takeIf { it.reply == branch.reply }?.next ?: ConditionalMoveTree.EMPTY,
      startsWithOwnMove = true,
      ownMove = branch.reply,
      isOwnMoveShown = isReplyShown,
      draft = branch.next,
      path = if (isReplyShown) path.drop(2) else emptyList(),
      selectedLine = if (selectedLine.take(played.size) == played) selectedLine.drop(2)
      else branch.next.lineThrough(emptyList()),
      foldedMoves = foldedMoves.filter { it.size > 2 && it.first() == move }.map { it.drop(2) }.toSet(),
    )
  }

  private fun withoutDialogs() = copy(
    replyChange = null,
    confirmingRemoval = false,
    confirmingDiscard = false,
    saveFailed = false,
  )

  private fun removeNow() =
    if (path.isEmpty()) withOwnMove(null) else withDraft(draft.removeMoveAt(path), path.dropLast(1))

  private fun withOwnMove(move: Cell?) =
    withDraft(ConditionalMoveTree.EMPTY, emptyList()).copy(ownMove = move, isOwnMoveShown = move != null)

  private fun playNow(move: Cell) = withDraft(draft.play(path, move), path + move)

  private fun showing(path: List<Cell>) = unfold(path).copy(path = path, isOwnMoveShown = ownMove != null)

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
      startsWithOwnMove: Boolean = false,
    ): ConditionalPlanner {
      val exploredMoves = explored?.takeIf { it.rootMoveNo == rootMoveNumber }?.moves.orEmpty()
      val ownMove = exploredMoves.firstOrNull()?.takeIf { startsWithOwnMove }
      val planner = ConditionalPlanner(
        rootMoveNumber = rootMoveNumber,
        opponentColor = opponentColor,
        saved = saved,
        startsWithOwnMove = startsWithOwnMove,
        ownMove = ownMove,
        isOwnMoveShown = ownMove != null,
      )
      val moves = if (ownMove != null) exploredMoves.drop(1) else exploredMoves
      val firstConflict = moves.indices.firstOrNull { index ->
        val plannedReply = saved.replyTo(moves.take(index))
        plannedReply != null && plannedReply != moves[index]
      } ?: moves.size
      val merged = moves.take(firstConflict).fold(planner) { current, move -> current.playNow(move) }
      val shownMovesCount = (shownMoveNumber - rootMoveNumber).coerceAtLeast(0)
      val folded = merged.copy(foldedMoves = merged.draft.movesToFold())
      return if (shownMovesCount == 0) folded.showCurrentPosition()
      else folded.showing(merged.path.take(if (ownMove != null) shownMovesCount - 1 else shownMovesCount))
    }
  }
}
