package io.zenandroid.onlinego.ui.screens.game

import androidx.compose.runtime.Immutable
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree

private const val MIN_FOLDED_MOVES = 3

@Immutable
class ConditionalTreeLayout private constructor(val items: List<Item>) {

  @Immutable
  class Item(
    val path: List<Cell>,
    val column: Int,
    val row: Int,
    val parent: Item?,
    val foldedMoves: Int = 0,
  ) {
    val isFold: Boolean get() = foldedMoves > 0
    val isReply: Boolean get() = path.size % 2 == 0
  }

  val columnCount: Int = items.maxOfOrNull { it.column + 1 } ?: 0
  val rowCount: Int = items.maxOfOrNull { it.row + 1 } ?: 0

  companion object {
    fun of(
      tree: ConditionalMoveTree,
      foldedMoves: Set<List<Cell>> = emptySet(),
      startsWithOwnMove: Boolean = false,
    ) = ConditionalTreeLayout(
      buildList {
        val ownMove = if (startsWithOwnMove) Item(emptyList(), column = 0, row = 0, parent = null) else null
        ownMove?.let(::add)
        addBranches(tree, path = emptyList(), parent = ownMove, foldedMoves)
      }
    )

    private fun MutableList<Item>.addBranches(
      tree: ConditionalMoveTree,
      path: List<Cell>,
      parent: Item?,
      foldedMoves: Set<List<Cell>>,
    ) {
      tree.branches.entries.forEachIndexed { index, (expected, branch) ->
        val row = if (index == 0) parent?.row ?: 0 else last().row + 1
        var branchPath = path
        var tip = parent
        listOfNotNull(expected, branch.reply).forEach { move ->
          branchPath = branchPath + move
          tip = addMove(branchPath, row, tip, folded = branchPath in foldedMoves)
        }
        addBranches(branch.next, branchPath, tip, foldedMoves)
      }
    }

    private fun MutableList<Item>.addMove(
      path: List<Cell>,
      row: Int,
      parent: Item?,
      folded: Boolean,
    ): Item {
      val fold = parent?.takeIf { folded && it.isFold && it === last() }
      if (fold != null) removeAt(lastIndex)
      val item = Item(
        path = path,
        column = fold?.column ?: parent?.let { it.column + 1 } ?: 0,
        row = row,
        parent = if (fold != null) fold.parent else parent,
        foldedMoves = if (folded) (fold?.foldedMoves ?: 0) + 1 else 0,
      )
      add(item)
      return item
    }
  }
}

fun ConditionalMoveTree.movesToFold(): Set<List<Cell>> =
  lines.flatMap { foldableStretches(it).flatten() }.toSet()

fun ConditionalMoveTree.movesToFold(columns: Int): Set<List<Cell>> =
  lines.fold(emptySet()) { folded, line ->
    val (alreadyFolded, open) = foldableStretches(line).partition { it.first() in folded }
    var width = line.size - alreadyFolded.sumOf { it.size - 1 }
    folded + open.sortedByDescending { it.size }
      .takeWhile { stretch -> (width > columns).also { width -= stretch.size - 1 } }
      .flatten()
  }

private fun ConditionalMoveTree.foldableStretches(line: List<Cell>): List<List<List<Cell>>> {
  val stretches = mutableListOf(mutableListOf<List<Cell>>())
  line.indices.map { line.take(it + 1) }.forEach { path ->
    if (isInsideStretch(path)) stretches.last() += path else stretches += mutableListOf<List<Cell>>()
  }
  return stretches.filter { it.size >= MIN_FOLDED_MOVES }
}

fun Set<List<Cell>>.unfoldedAt(path: List<Cell>): Set<List<Cell>> =
  if (path !in this) this else filterNot { isInSameFold(it, path) }.toSet()

private fun ConditionalMoveTree.isInsideStretch(path: List<Cell>) =
  path.size > 1 &&
    plannedMovesAfter(path.dropLast(1)).size == 1 &&
    plannedMovesAfter(path).size == 1

private fun Set<List<Cell>>.isInSameFold(a: List<Cell>, b: List<Cell>): Boolean {
  val (shorter, longer) = if (a.size <= b.size) a to b else b to a
  return longer.take(shorter.size) == shorter &&
    (shorter.size..longer.size).all { longer.take(it) in this }
}
