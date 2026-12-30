package io.zenandroid.onlinego.ui.screens.game

import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.Variation
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner.ReplyChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConditionalPlannerTest {
  private val a = Cell(2, 8)
  private val b = Cell(7, 2)
  private val c = Cell(7, 3)
  private val d = Cell(8, 3)
  private val e = Cell(15, 13)

  private fun open(
    saved: ConditionalMoveTree = ConditionalMoveTree.EMPTY,
    explored: Variation? = null,
    shown: Int = 10,
  ) = ConditionalPlanner.open(10, StoneType.BLACK, saved, explored, shown)

  private fun ConditionalPlanner.playAll(vararg moves: Cell) =
    moves.fold(this) { planner, move -> planner.play(move) }

  @Test
  fun `building a line alternates expected moves and replies`() {
    val planner = open().play(a)
    assertTrue(planner.isReplyNext)
    assertTrue(planner.hasChanges)
    assertFalse(planner.play(b).isReplyNext)
    assertEquals(listOf(listOf(a, b)), planner.play(b).lines)
  }

  @Test
  fun `stepping back and playing elsewhere adds a second line`() {
    val planner = open().playAll(a, b, c, d).previous().previous().play(e)
    assertEquals(listOf(listOf(a, b, c, d), listOf(a, b, e)), planner.lines)
    assertEquals(listOf(a, b, e), planner.selectedLine)
  }

  @Test
  fun `next follows the selected line`() {
    val planner = open().playAll(a, b).previous()
    assertTrue(planner.canGoForward)
    assertEquals(listOf(a, b), planner.next().path)
    assertFalse(planner.next().canGoForward)
  }

  @Test
  fun `showing a move jumps to it and keeps the line selected`() {
    val planner = open().playAll(a, b, c, d).showMove(1)
    assertEquals(listOf(a, b), planner.path)
    assertEquals(listOf(a, b, c, d), planner.selectedLine)
    assertEquals(listOf(a, b, c), planner.next().path)
    assertEquals(listOf(listOf(a, b, c, d), listOf(a, b, e)), planner.play(e).lines)
  }

  @Test
  fun `changing a reply asks first only when moves would be lost`() {
    val planner = open().playAll(a, b, c, d).select(listOf(a, b, c, d))
      .previous().previous().previous()
    val asking = planner.play(e)
    assertEquals(ReplyChange(b, e), asking.replyChange)
    assertEquals(planner.draft, asking.draft)
    assertEquals(listOf(listOf(a, e)), asking.confirmReplyChange().lines)
    assertEquals(planner, asking.dismissReplyChange())
    assertNull(open().playAll(a, b).previous().play(e).replyChange)
  }

  @Test
  fun `deleting the selected line returns to the first remaining one`() {
    val planner = open().playAll(a, b).previous().previous().playAll(e, d).deleteSelectedLine()
    assertEquals(listOf(listOf(a, b)), planner.lines)
    assertEquals(listOf(a, b), planner.selectedLine)
    assertEquals(emptyList(), planner.path)
    val empty = planner.deleteSelectedLine()
    assertTrue(empty.lines.isEmpty())
    assertFalse(empty.canDeleteLine)
  }

  @Test
  fun `removing moves one by one walks back to an empty plan`() {
    val shorter = open().playAll(a, b, c).removeShownMove()
    assertEquals(listOf(listOf(a, b)), shorter.lines)
    assertEquals(listOf(a, b), shorter.path)
    assertTrue(shorter.removeShownMove().isReplyNext)
    val empty = shorter.removeShownMove().removeShownMove()
    assertTrue(empty.lines.isEmpty())
    assertEquals(emptyList(), empty.path)
    assertFalse(empty.hasChanges)
  }

  @Test
  fun `removing an earlier move asks first and then removes the moves after it`() {
    val planner = open().playAll(a, b, c, d).previous().previous()
    val asking = planner.removeShownMove()
    assertTrue(asking.confirmingRemoval)
    assertTrue(asking.isBlocked)
    assertFalse(asking.removalAffectsOtherLines)
    assertEquals(planner.draft, asking.draft)
    assertEquals(planner, asking.dismissRemoval())
    val removed = asking.confirmRemoval()
    assertEquals(listOf(listOf(a)), removed.lines)
    assertEquals(listOf(a), removed.path)
    assertFalse(removed.isBlocked)
  }

  @Test
  fun `removing a move shared with another line says so`() {
    val planner = open().playAll(a, b, c).previous().play(e).previous().removeShownMove()
    assertTrue(planner.confirmingRemoval)
    assertTrue(planner.removalAffectsOtherLines)
    assertEquals(listOf(listOf(a)), planner.confirmRemoval().lines)
  }

  @Test
  fun `there is nothing to remove before the first move`() {
    val planner = open().playAll(a, b).previous().previous()
    assertEquals(planner, planner.removeShownMove())
  }

  @Test
  fun `removing the move that set a line apart selects the line it came from`() {
    val planner = open().playAll(a, b, c, d).previous().previous().play(e).removeShownMove()
    assertEquals(listOf(listOf(a, b, c, d)), planner.lines)
    assertEquals(listOf(a, b, c, d), planner.selectedLine)
    assertEquals(listOf(a, b), planner.path)
  }

  @Test
  fun `undoing every edit leaves nothing to save`() {
    assertFalse(open().playAll(a, b).deleteSelectedLine().hasChanges)
  }

  @Test
  fun `an explored line from the current position becomes a draft line`() {
    val planner = open(explored = Variation(10, listOf(a, b, c)), shown = 12)
    assertEquals(listOf(listOf(a, b, c)), planner.lines)
    assertEquals(listOf(a, b), planner.path)
    assertTrue(planner.canGoForward)
  }

  @Test
  fun `an explored line from an earlier position is left out`() {
    assertTrue(open(explored = Variation(8, listOf(a, b)), shown = 10).lines.isEmpty())
  }

  @Test
  fun `an explored line never overwrites a saved reply`() {
    val saved = open().playAll(a, b, c, d).draft
    val planner = open(saved, Variation(10, listOf(a, e, c)), shown = 13)
    assertFalse(planner.hasChanges)
    assertEquals(listOf(a), planner.path)
  }
}
