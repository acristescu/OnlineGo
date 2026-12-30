package io.zenandroid.onlinego.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConditionalMoveTreeTest {
  private val a = Cell(2, 8)
  private val b = Cell(7, 2)
  private val c = Cell(7, 3)
  private val d = Cell(8, 3)
  private val e = Cell(15, 13)
  private val f = Cell(3, 9)

  private val webJson = """[null,{"ci":["hc",{"hd":["id",{}]}],"pn":["dj",{}]}]"""

  private fun treeOf(vararg lines: List<Cell>) = lines.fold(ConditionalMoveTree.EMPTY) { tree, line ->
    line.indices.fold(tree) { acc, i -> acc.play(line.take(i), line[i]) }
  }

  @Test
  fun `encodes the same json as the website`() {
    assertEquals(webJson, treeOf(listOf(a, b, c, d), listOf(e, f)).encode().toString())
  }

  @Test
  fun `decodes the json produced by the website`() {
    val tree = ConditionalMoveTree.decode(Json.parseToJsonElement(webJson))
    assertEquals(listOf(listOf(a, b, c, d), listOf(e, f)), tree.lines)
    assertEquals(webJson, tree.encode().toString())
  }

  @Test
  fun `round trips passes and moves without a reply`() {
    val json = """[null,{"..":["dj",{}],"ci":["..",{}],"pn":[null,{}]}]"""
    val tree = ConditionalMoveTree.decode(Json.parseToJsonElement(json))
    assertEquals(listOf(listOf(Cell.PASS, f), listOf(a, Cell.PASS), listOf(e)), tree.lines)
    assertEquals(json, tree.encode().toString())
  }

  @Test
  fun `decodes missing and malformed plans as empty`() {
    listOf(null, JsonNull, Json.parseToJsonElement("{}"), Json.parseToJsonElement("[null]"))
      .forEach { assertTrue(ConditionalMoveTree.decode(it).isEmpty) }
  }

  @Test
  fun `an empty plan encodes to an empty tree`() {
    assertEquals("[null,{}]", ConditionalMoveTree.EMPTY.encode().toString())
  }

  @Test
  fun `branching keeps the shared moves in both lines`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(a, b, e, f))
    assertEquals(listOf(listOf(a, b, c, d), listOf(a, b, e, f)), tree.lines)
    assertEquals(setOf(c, e), tree.plannedMovesAfter(listOf(a, b)))
    assertEquals(setOf(b), tree.plannedMovesAfter(listOf(a)))
    assertEquals(setOf(f), tree.plannedMovesAfter(listOf(a, b, e)))
    assertEquals(emptySet(), treeOf(listOf(a)).plannedMovesAfter(listOf(a)))
  }

  @Test
  fun `removing a last move shortens only that line`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(a, b, e, f))
    val withoutReply = tree.removeMoveAt(listOf(a, b, c, d))
    assertEquals(listOf(listOf(a, b, c), listOf(a, b, e, f)), withoutReply.lines)
    assertEquals(listOf(listOf(a, b, e, f)), withoutReply.removeMoveAt(listOf(a, b, c)).lines)
    assertTrue(treeOf(listOf(a)).removeMoveAt(listOf(a)).isEmpty)
    assertEquals(tree, tree.removeMoveAt(emptyList()))
  }

  @Test
  fun `removing an earlier move removes everything planned after it`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(a, b, e, f), listOf(f, e))
    assertEquals(listOf(listOf(a, b, e, f), listOf(f, e)), tree.removeMoveAt(listOf(a, b, c)).lines)
    assertEquals(listOf(listOf(a), listOf(f, e)), tree.removeMoveAt(listOf(a, b)).lines)
    assertEquals(listOf(listOf(f, e)), tree.removeMoveAt(listOf(a)).lines)
  }

  @Test
  fun `replaying a planned move changes nothing`() {
    val tree = treeOf(listOf(a, b, c, d))
    assertEquals(tree, tree.play(emptyList(), a))
    assertEquals(tree, tree.play(listOf(a), b))
  }

  @Test
  fun `changing a reply drops the moves after it and reports the loss`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(e, f))
    assertEquals(b, tree.replyLostByPlaying(listOf(a), f))
    assertNull(tree.replyLostByPlaying(listOf(a), b))
    assertNull(tree.replyLostByPlaying(listOf(a, b, c), f))
    assertNull(tree.replyLostByPlaying(emptyList(), f))
    assertEquals(listOf(listOf(a, f), listOf(e, f)), tree.play(listOf(a), f).lines)
  }

  @Test
  fun `deleting a line stops at the moves shared with another`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(a, b, e, f))
    assertEquals(listOf(listOf(a, b, e, f)), tree.deleteLine(listOf(a, b, c, d)).lines)
  }

  @Test
  fun `deleting the only line empties the plan`() {
    assertTrue(treeOf(listOf(a, b, c, d)).deleteLine(listOf(a, b, c, d)).isEmpty)
    assertTrue(treeOf(listOf(a)).deleteLine(listOf(a)).isEmpty)
  }

  @Test
  fun `finds the line that continues a path`() {
    val tree = treeOf(listOf(a, b, c, d), listOf(a, b, e, f))
    assertEquals(listOf(a, b, c, d), tree.lineThrough(listOf(a)))
    assertEquals(listOf(a, b, e, f), tree.lineThrough(listOf(a, b, e)))
    assertEquals(listOf(f), tree.lineThrough(listOf(f)))
  }

  @Test
  fun `a planned move keeps its follow ups once the reply lands`() {
    val plan = ConditionalPlan(10, treeOf(listOf(a, b, c, d), listOf(e, f)))
    val before = List(10) { Cell(18, it) }
    val advanced = plan.afterMove(11, a)
    assertTrue(advanced.treeFor(before + a).isEmpty)
    assertEquals(listOf(listOf(c, d)), advanced.treeFor(before + a + b).lines)
    assertTrue(advanced.replyWasPlayedIn(before + a + b))
    assertEquals(advanced, advanced.afterMove(12, b))
  }

  @Test
  fun `the plan ends when the opponent leaves it or no reply was planned`() {
    val plan = ConditionalPlan(10, treeOf(listOf(a, b), listOf(e)))
    assertEquals(ConditionalPlan(), plan.afterMove(11, c))
    assertEquals(ConditionalPlan(), plan.afterMove(11, e))
    assertEquals(ConditionalPlan(), plan.afterMove(14, a))
  }

  @Test
  fun `playing something other than the planned reply ends the plan`() {
    val advanced = ConditionalPlan(10, treeOf(listOf(a, b, c, d))).afterMove(11, a)
    assertEquals(ConditionalPlan(), advanced.afterMove(12, f))
  }

  @Test
  fun `recognises an automatic reply when the server updates the plan before the moves`() {
    val saved = ConditionalPlan().updatedFromServer(0, treeOf(listOf(a, b, c, d, e)))
    assertNull(saved.automaticReplyNumber)

    val updated = saved.updatedFromServer(2, treeOf(listOf(c, d, e)))
    assertEquals(2, updated.automaticReplyNumber)
    assertFalse(updated.replyWasPlayedIn(emptyList()))

    val moved = updated.afterMove(1, a)
    assertEquals(2, moved.automaticReplyNumber)
    assertFalse(moved.replyWasPlayedIn(listOf(a)))

    val replied = moved.afterMove(2, b)
    assertTrue(replied.replyWasPlayedIn(listOf(a, b)))
    assertEquals(listOf(listOf(c, d, e)), replied.treeFor(listOf(a, b)).lines)

    val updatedAgain = replied.updatedFromServer(4, treeOf(listOf(e)))
    assertEquals(4, updatedAgain.automaticReplyNumber)
    val repliedAgain = updatedAgain.afterMove(3, c).afterMove(4, d)
    assertFalse(repliedAgain.replyWasPlayedIn(listOf(a, b, c)))
    assertTrue(repliedAgain.replyWasPlayedIn(listOf(a, b, c, d)))
    assertEquals(listOf(listOf(e)), repliedAgain.treeFor(listOf(a, b, c, d)).lines)
  }

  @Test
  fun `recognises the last automatic reply when the server clears the plan`() {
    listOf(0, 12).forEach { clearedAt ->
      val replied = ConditionalPlan(10, treeOf(listOf(a, b)))
        .updatedFromServer(clearedAt, ConditionalMoveTree.EMPTY)
        .afterMove(11, a)
        .afterMove(12, b)
      assertTrue(replied.replyWasPlayedIn(List(10) { Cell(18, it) } + a + b))
    }
  }

  @Test
  fun `receiving a saved plan on connect is not an automatic reply`() {
    assertNull(ConditionalPlan().updatedFromServer(2, treeOf(listOf(a, b))).automaticReplyNumber)
  }

  @Test
  fun `saving a new plan is not an automatic reply`() {
    val saved = ConditionalPlan(10, treeOf(listOf(a, b))).updatedFromServer(10, treeOf(listOf(c, d)))
    assertNull(saved.automaticReplyNumber)
  }
}
