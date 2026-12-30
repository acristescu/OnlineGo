package io.zenandroid.onlinego.data.model

import androidx.compose.runtime.Immutable
import io.zenandroid.onlinego.gamelogic.Util
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Immutable
data class ConditionalMoveTree(val branches: Map<Cell, Branch> = emptyMap()) {

  @Immutable
  data class Branch(
    val reply: Cell? = null,
    val next: ConditionalMoveTree = EMPTY,
  )

  val isEmpty: Boolean
    get() = branches.isEmpty()

  val lines: List<List<Cell>>
    get() = branches.flatMap { (expected, branch) ->
      val moves = listOfNotNull(expected, branch.reply)
      if (branch.next.isEmpty) listOf(moves) else branch.next.lines.map { moves + it }
    }

  fun play(path: List<Cell>, move: Cell): ConditionalMoveTree {
    val expected = path.firstOrNull() ?: move
    val branch = branches[expected] ?: Branch()
    val updated = when {
      path.isEmpty() || (path.size == 1 && branch.reply == move) -> branch
      path.size == 1 -> Branch(reply = move)
      else -> branch.copy(next = branch.next.play(path.drop(2), move))
    }
    return ConditionalMoveTree(branches + (expected to updated))
  }

  fun lineThrough(path: List<Cell>): List<Cell> =
    lines.firstOrNull { it.take(path.size) == path } ?: path

  fun plannedMovesAfter(path: List<Cell>): Set<Cell> = when {
    path.size % 2 == 1 -> setOfNotNull(replyTo(path))
    path.isEmpty() -> branches.keys
    else -> branches[path.first()]?.next?.plannedMovesAfter(path.drop(2)).orEmpty()
  }

  fun replyTo(path: List<Cell>): Cell? = branchAt(path)?.reply

  fun replyLostByPlaying(path: List<Cell>, move: Cell): Cell? =
    branchAt(path)?.takeUnless { it.next.isEmpty }?.reply?.takeIf { it != move }

  private fun branchAt(path: List<Cell>): Branch? {
    val branch = path.firstOrNull()?.let { branches[it] }
    return when {
      path.size % 2 == 0 -> null
      path.size == 1 -> branch
      else -> branch?.next?.branchAt(path.drop(2))
    }
  }

  fun deleteLine(line: List<Cell>): ConditionalMoveTree {
    val expected = line.firstOrNull() ?: return this
    val branch = branches[expected] ?: return this
    val remaining = line.drop(2)
    val next = if (remaining.isEmpty()) EMPTY else branch.next.deleteLine(remaining)
    return ConditionalMoveTree(
      if (next.isEmpty) branches - expected else branches + (expected to branch.copy(next = next))
    )
  }

  fun linesThrough(path: List<Cell>): List<List<Cell>> =
    lines.filter { it.take(path.size) == path }

  fun removeMoveAt(path: List<Cell>): ConditionalMoveTree {
    val expected = path.firstOrNull() ?: return this
    val branch = branches[expected] ?: return this
    return ConditionalMoveTree(
      when (path.size) {
        1 -> branches - expected
        2 -> branches + (expected to Branch())
        else -> branches + (expected to branch.copy(next = branch.next.removeMoveAt(path.drop(2))))
      }
    )
  }

  fun encode(): JsonArray = encode(reply = null)

  private fun encode(reply: Cell?): JsonArray = JsonArray(
    listOf(
      reply?.let { JsonPrimitive(Util.getSGFCoordinates(it)) } ?: JsonNull,
      JsonObject(
        branches.entries.associate { (expected, branch) ->
          Util.getSGFCoordinates(expected) to branch.next.encode(branch.reply)
        }
      )
    )
  )

  companion object {
    val EMPTY = ConditionalMoveTree()

    fun decode(json: JsonElement?): ConditionalMoveTree = decodeBranch(json).next

    private fun decodeBranch(json: JsonElement?): Branch {
      val node = json as? JsonArray
      val children = node?.getOrNull(1) as? JsonObject
      return Branch(
        reply = (node?.getOrNull(0) as? JsonPrimitive)?.contentOrNull?.toCell(),
        next = ConditionalMoveTree(
          children.orEmpty().entries.mapNotNull { (key, child) ->
            key.toCell()?.let { expected ->
              val branch = decodeBranch(child)
              expected to if (branch.reply == null) Branch() else branch
            }
          }.toMap()
        ),
      )
    }

    private fun String.toCell(): Cell? = when {
      this == ".." -> Cell.PASS
      length == 2 && all { it in 'a'..'z' } -> Util.getCoordinatesFromSGF(this)
      else -> null
    }
  }
}
