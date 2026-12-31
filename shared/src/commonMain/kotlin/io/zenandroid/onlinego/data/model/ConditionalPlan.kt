package io.zenandroid.onlinego.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class ConditionalPlan(
  val moveNumber: Int = 0,
  val tree: ConditionalMoveTree = ConditionalMoveTree.EMPTY,
  val previous: Previous? = null,
  val playedReply: PlayedReply? = null,
) {
  @Immutable
  data class Previous(val moveNumber: Int, val tree: ConditionalMoveTree)

  @Immutable
  data class PlayedReply(val moveNumber: Int, val move: Cell) {
    fun isLastOf(moves: List<Cell>): Boolean = moves.size == moveNumber && moves.last() == move
  }

  val automaticReplyNumber: Int?
    get() = playedReply?.moveNumber ?: moveNumber.takeIf { it - 2 == previous?.moveNumber }

  fun afterMove(number: Int, move: Cell): ConditionalPlan = when {
    number == playedReply?.moveNumber ->
      if (move == playedReply.move) this else ConditionalPlan()

    number == moveNumber + 1 -> tree.branches[move]?.let { branch ->
      branch.reply?.let { ConditionalPlan(number + 1, branch.next, playedReply = PlayedReply(number + 1, it)) }
    } ?: ConditionalPlan()

    number - 1 == previous?.moveNumber -> copy(
      previous = null,
      playedReply = previous.tree.branches[move]?.reply?.let { PlayedReply(number + 1, it) },
    )

    number > moveNumber -> ConditionalPlan()
    else -> this
  }

  fun updatedFromServer(moveNumber: Int, tree: ConditionalMoveTree): ConditionalPlan = copy(
    moveNumber = moveNumber,
    tree = tree,
    previous = if (moveNumber == this.moveNumber) previous
    else Previous(this.moveNumber, this.tree).takeUnless { it.tree.isEmpty },
    playedReply = playedReply.takeIf { moveNumber == this.moveNumber },
  )

  fun treeFor(moves: List<Cell>): ConditionalMoveTree =
    if (moves.size == moveNumber && (playedReply == null || replyWasPlayedIn(moves))) tree
    else ConditionalMoveTree.EMPTY

  fun replyWasPlayedIn(moves: List<Cell>): Boolean =
    playedReply?.isLastOf(moves) == true
}
