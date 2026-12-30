package io.zenandroid.onlinego.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class ConditionalPlan(
  val moveNumber: Int = 0,
  val tree: ConditionalMoveTree = ConditionalMoveTree.EMPTY,
  val playedReply: Cell? = null,
) {
  fun afterMove(number: Int, move: Cell): ConditionalPlan = when {
    number == moveNumber && playedReply != null && playedReply != move -> ConditionalPlan()
    number <= moveNumber -> this
    number == moveNumber + 1 -> tree.branches[move]?.reply?.let { reply ->
      ConditionalPlan(
        moveNumber = number + 1,
        tree = tree.branches.getValue(move).next,
        playedReply = reply,
      )
    } ?: ConditionalPlan()

    else -> ConditionalPlan()
  }

  fun updatedFromServer(moveNumber: Int, tree: ConditionalMoveTree) = ConditionalPlan(
    moveNumber = moveNumber,
    tree = tree,
    playedReply = playedReply.takeIf { moveNumber == this.moveNumber },
  )

  fun treeFor(moves: List<Cell>): ConditionalMoveTree =
    if (matches(moves)) tree else ConditionalMoveTree.EMPTY

  fun replyWasPlayedIn(moves: List<Cell>): Boolean = playedReply != null && matches(moves)

  private fun matches(moves: List<Cell>) =
    moves.size == moveNumber && (playedReply == null || moves.lastOrNull() == playedReply)
}
