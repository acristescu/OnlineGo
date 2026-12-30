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
  private val f = Cell(3, 9)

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
  fun `stepping back from an unanswered move and playing elsewhere replaces it`() {
    val planner = open().playAll(a, b, c).previous().play(e)
    assertEquals(listOf(listOf(a, b, e)), planner.lines)
    assertEquals(listOf(a, b, e), planner.path)
    assertEquals(listOf(listOf(e)), open().play(a).previous().play(e).lines)
  }

  @Test
  fun `replacing an unanswered move keeps the other lines and their order`() {
    val saved = open().playAll(a, b, c).draft.play(listOf(a, b), d).play(listOf(a, b, d), e)
    val planner = open(saved).showMove(listOf(a, b, c)).previous().play(f)
    assertEquals(listOf(listOf(a, b, f), listOf(a, b, d, e)), planner.lines)
  }

  @Test
  fun `going to a move that is already planned keeps the unanswered one`() {
    val planner = open().playAll(a, b, c, d).previous().previous().play(e).previous()
    assertEquals(planner.lines, planner.play(c).lines)
    assertEquals(planner.lines, planner.play(e).lines)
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
    val planner = open().playAll(a, b, c, d).showMove(listOf(a, b))
    assertEquals(listOf(a, b), planner.path)
    assertEquals(listOf(a, b, c, d), planner.selectedLine)
    assertEquals(listOf(a, b, c), planner.next().path)
    assertEquals(listOf(listOf(a, b, c, d), listOf(a, b, e)), planner.play(e).lines)
  }

  @Test
  fun `changing a reply asks first only when moves would be lost`() {
    val planner = open().playAll(a, b, c, d)
      .previous().previous().previous()
    val asking = planner.play(e)
    assertEquals(ReplyChange(b, e), asking.replyChange)
    assertEquals(planner.draft, asking.draft)
    assertEquals(listOf(listOf(a, e)), asking.confirmReplyChange().lines)
    assertEquals(planner, asking.dismissReplyChange())
    assertNull(open().playAll(a, b).previous().play(e).replyChange)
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
    assertEquals(1, asking.linesAffectedByRemoval)
    assertEquals(planner.draft, asking.draft)
    assertEquals(planner, asking.dismissRemoval())
    val removed = asking.confirmRemoval()
    assertEquals(listOf(listOf(a)), removed.lines)
    assertEquals(listOf(a), removed.path)
    assertFalse(removed.isBlocked)
  }

  @Test
  fun `removing a move shared with another line says so`() {
    val planner = open().playAll(a, b, c, d).previous().previous().play(e).previous().removeShownMove()
    assertTrue(planner.confirmingRemoval)
    assertEquals(2, planner.linesAffectedByRemoval)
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
  fun `an explored line never replaces a saved unanswered move`() {
    val saved = open().play(a).draft
    assertEquals(listOf(listOf(a), listOf(e)), open(saved, Variation(10, listOf(e)), shown = 11).lines)
  }

  @Test
  fun `an explored line never overwrites a saved reply`() {
    val saved = open().playAll(a, b, c, d).draft
    val planner = open(saved, Variation(10, listOf(a, e, c)), shown = 13)
    assertFalse(planner.hasChanges)
    assertEquals(listOf(a), planner.path)
  }

  @Test
  fun `showing a move on another line selects that line`() {
    val planner = open().playAll(a, b, c, d).previous().previous().playAll(e, f)
    val shown = planner.showMove(listOf(a, b, c))
    assertEquals(listOf(a, b, c, d), shown.selectedLine)
    assertEquals(listOf(a, b, c, d), shown.next().path)
  }

  @Test
  fun `going back to the current position keeps the selected line`() {
    val planner = open().playAll(a, b, c, d).previous().previous().playAll(e, f).showMove(emptyList())
    assertEquals(emptyList(), planner.path)
    assertEquals(listOf(a, b, e, f), planner.next().next().next().next().path)
  }

  @Test
  fun `only moves already there when the planner opens are folded`() {
    val saved = open().playAll(a, b, c, d, e, f).draft
    assertTrue(open().playAll(a, b, c, d, e, f).foldedMoves.isEmpty())
    assertEquals(4, open(saved).foldedMoves.size)
  }

  @Test
  fun `stepping into folded moves unfolds them for good`() {
    val planner = open(open().playAll(a, b, c, d, e, f).draft)
    assertEquals(4, planner.next().foldedMoves.size)
    val inside = planner.next().next()
    assertTrue(inside.foldedMoves.isEmpty())
    assertTrue(inside.previous().previous().foldedMoves.isEmpty())
  }

  @Test
  fun `unfolding keeps the shown move`() {
    val planner = open(open().playAll(a, b, c, d, e, f).draft)
    val unfolded = planner.unfold(listOf(a, b, c))
    assertTrue(unfolded.foldedMoves.isEmpty())
    assertEquals(planner.path, unfolded.path)
  }

  @Test
  fun `opening inside a long stretch shows it unfolded`() {
    val saved = open().playAll(a, b, c, d, e, f).draft
    assertTrue(open(saved, Variation(10, listOf(a, b, c)), shown = 13).foldedMoves.isEmpty())
  }
}
