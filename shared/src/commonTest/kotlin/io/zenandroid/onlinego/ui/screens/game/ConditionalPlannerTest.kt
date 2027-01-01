package io.zenandroid.onlinego.ui.screens.game

import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.Variation
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner.GameUpdate
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner.ReplyChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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

  private fun openOnOwnTurn(explored: Variation? = null, shown: Int = 10) =
    ConditionalPlanner.open(10, StoneType.BLACK, ConditionalMoveTree.EMPTY, explored, shown, startsWithOwnMove = true)

  @Test
  fun `on your turn the first move is yours and the plan follows it`() {
    val start = openOnOwnTurn()
    assertTrue(start.isBeforeOwnMove)
    assertFalse(start.hasChanges)
    val planner = start.playAll(a, b, c)
    assertEquals(a, planner.ownMove)
    assertEquals(listOf(listOf(b, c)), planner.lines)
    assertEquals(Variation(10, listOf(a, b, c)), planner.variation)
    assertFalse(planner.isReplyNext)
  }

  @Test
  fun `stepping goes through your own move to the current position and back`() {
    val planner = openOnOwnTurn().playAll(a, b, c)
    val ownMove = planner.previous().previous()
    assertEquals(listOf(a), ownMove.shownMoves)
    assertEquals(setOf(b), ownMove.nextPlannedMoves)
    val start = ownMove.previous()
    assertTrue(start.isBeforeOwnMove)
    assertFalse(start.canGoBack)
    assertEquals(setOf(a), start.nextPlannedMoves)
    assertEquals(start, start.previous())
    assertEquals(planner, start.next().next().next())
    assertEquals(listOf(a, b, c), start.showMove(listOf(b, c)).shownMoves)
    assertEquals(start, planner.showCurrentPosition())
  }

  @Test
  fun `changing your own move asks first only when a plan follows it`() {
    assertEquals(d, openOnOwnTurn().play(a).previous().play(d).ownMove)
    val planner = openOnOwnTurn().playAll(a, b, c).showCurrentPosition()
    assertEquals(planner.next(), planner.play(a))
    val asking = planner.play(d)
    assertEquals(ReplyChange(a, d), asking.replyChange)
    assertEquals(planner, asking.dismissReplyChange())
    val changed = asking.confirmReplyChange()
    assertEquals(listOf(d), changed.shownMoves)
    assertTrue(changed.draft.isEmpty)
    assertFalse(changed.isBlocked)
  }

  @Test
  fun `removing your own move also removes the plan after it`() {
    val asking = openOnOwnTurn().playAll(a, b, c).showMove(emptyList()).removeShownMove()
    assertTrue(asking.confirmingRemoval)
    val removed = asking.confirmRemoval()
    assertNull(removed.ownMove)
    assertFalse(removed.hasChanges)
    assertTrue(removed.isBeforeOwnMove)
    assertFalse(openOnOwnTurn().play(a).removeShownMove().hasChanges)
  }

  @Test
  fun `there is nothing to remove before your own move`() {
    val planner = openOnOwnTurn().playAll(a, b, c).showCurrentPosition()
    assertEquals(planner, planner.removeShownMove())
  }

  private val movesBefore = List(10) { Cell(it, 18) }

  private fun ConditionalPlanner.after(vararg moves: Cell) = afterMoves(movesBefore + moves)

  private fun ConditionalPlanner.continuedAfter(vararg moves: Cell) =
    assertIs<GameUpdate.Continue>(after(*moves)).planner

  @Test
  fun `a single next move is marked with an X and a choice with letters`() {
    val single = open().playAll(a, b).showCurrentPosition()
    assertEquals(mapOf(a to "X"), single.nextMoveLabels)
    assertEquals(mapOf(b to "X"), single.next().nextMoveLabels)
    assertEquals(emptyMap(), single.next().next().nextMoveLabels)
    val choice = single.playAll(c, d).showCurrentPosition()
    assertEquals(mapOf(a to "A", c to "B"), choice.nextMoveLabels)
    assertEquals(mapOf(d to "X"), choice.showMove(listOf(c)).nextMoveLabels)
  }

  @Test
  fun `your own next move is always marked with an X`() {
    val planner = openOnOwnTurn().playAll(a, b, c).showMove(emptyList()).playAll(d, e).showCurrentPosition()
    assertEquals(mapOf(a to "X"), planner.nextMoveLabels)
    assertEquals(mapOf(b to "A", d to "B"), planner.next().nextMoveLabels)
  }

  @Test
  fun `once your own move is played the rest becomes a normal plan`() {
    val played = openOnOwnTurn().playAll(a, b, c).continuedAfter(a)
    assertEquals(open(shown = 11).copy(rootMoveNumber = 11).playAll(b, c), played)
    assertTrue(played.hasChanges)
    assertEquals(played, played.continuedAfter(a))
  }

  @Test
  fun `the plan is still waiting to be saved after your own move lands`() {
    val saving = openOnOwnTurn().playAll(a, b, c).copy(saving = true)
    assertEquals(saving, saving.continuedAfter())
    val played = saving.continuedAfter(a)
    assertTrue(played.saving)
    assertEquals(listOf(listOf(b, c)), played.lines)
    assertEquals(11, played.rootMoveNumber)
  }

  @Test
  fun `playing only your own move closes the planner quietly`() {
    val saving = openOnOwnTurn().play(a).copy(saving = true)
    assertEquals(GameUpdate.Close(null), saving.after(a))
    assertEquals(GameUpdate.Close(null), saving.after(a, b))
  }

  @Test
  fun `an instant answer from the plan makes your reply the next move to play`() {
    val saving = openOnOwnTurn().playAll(a, b, c, d, e).copy(saving = true)
    val answered = saving.continuedAfter(a, b)
    assertEquals(saving.continuedAfter(a).continuedAfter(a, b), answered)
    assertTrue(answered.saving)
    assertTrue(answered.startsWithOwnMove)
    assertEquals(c, answered.ownMove)
    assertEquals(12, answered.rootMoveNumber)
    assertEquals(listOf(listOf(d, e)), answered.lines)
    val replied = answered.continuedAfter(a, b, c)
    assertEquals(listOf(listOf(d, e)), replied.lines)
    assertEquals(13, replied.rootMoveNumber)
    assertFalse(replied.startsWithOwnMove)
  }

  @Test
  fun `a plan played to its end closes the planner quietly`() {
    val saving = openOnOwnTurn().playAll(a, b, c).copy(saving = true)
    assertEquals(GameUpdate.Close(null), saving.after(a, b, c))
    assertEquals(GameUpdate.Close(null), saving.after(a, b, c, d))
  }

  @Test
  fun `an instant answer without a planned reply leaves the turn to you`() {
    val saving = openOnOwnTurn().playAll(a, b).copy(saving = true)
    assertEquals(GameUpdate.Close(null), saving.after(a, b))
  }

  @Test
  fun `an answer outside the plan ends it`() {
    val saving = openOnOwnTurn().playAll(a, b, c, d, e).copy(saving = true)
    assertEquals(GameUpdate.Close(f), saving.after(a, f))
    assertEquals(GameUpdate.Close(f), saving.after(a, b, c, f))
    assertEquals(GameUpdate.Close(d), open().playAll(a, b).after(d))
  }

  @Test
  fun `playing a different move elsewhere closes the planner without blaming the opponent`() {
    assertEquals(GameUpdate.Close(null), openOnOwnTurn().playAll(a, b, c).after(d))
  }

  @Test
  fun `a draft survives an expected move with its reply ready but not played`() {
    val draft = open().playAll(a, b, c, d).showMove(listOf(a, b)).play(e).showCurrentPosition()
    val answered = draft.continuedAfter(a)
    assertFalse(answered.saving)
    assertTrue(answered.isBeforeOwnMove)
    assertEquals(b, answered.ownMove)
    assertEquals(listOf(listOf(c, d), listOf(e)), answered.lines)
    assertEquals(listOf(b, e), answered.next().next().shownMoves)
  }

  @Test
  fun `a draft keeps showing the same position after an expected move`() {
    val draft = open().playAll(a, b, c, d)
    assertEquals(listOf(b, c, d), draft.continuedAfter(a).shownMoves)
    assertEquals(listOf(b), draft.showMove(listOf(a, b)).continuedAfter(a).shownMoves)
    assertEquals(emptyList(), draft.showMove(listOf(a)).continuedAfter(a).shownMoves)
  }

  @Test
  fun `a saved plan the server is already playing has no changes afterwards`() {
    val planner = open(open().playAll(a, b, c, d).draft)
    assertFalse(planner.hasChanges)
    val played = planner.continuedAfter(a, b)
    assertEquals(listOf(listOf(c, d)), played.lines)
    assertFalse(played.hasChanges)
    assertTrue(planner.showMove(listOf(a, b, c, d)).play(e).continuedAfter(a, b).hasChanges)
  }

  @Test
  fun `an edited reply loses to the one the server already played`() {
    val edited = open(open().playAll(a, b).draft).showMove(listOf(a)).play(d)
    assertEquals(GameUpdate.Close(a), edited.after(a, b))
  }

  @Test
  fun `folds stay closed as the game moves along the plan`() {
    val planner = open(open().playAll(a, b, c, d, e, f).draft)
    assertEquals(setOf(listOf(c), listOf(c, d), listOf(c, d, e)), planner.continuedAfter(a).foldedMoves)
  }

  @Test
  fun `saving plays out the whole plan against an opponent who always answers instantly`() {
    val line = listOf(a, b, c, d, e, f)
    var planner = openOnOwnTurn().playAll(*line.toTypedArray()).copy(saving = true)
    val game = movesBefore.toMutableList()
    val submitted = mutableListOf<Cell>()
    while (true) {
      planner.ownMove?.let {
        submitted += it
        game += it
      }
      line.getOrNull(game.size - movesBefore.size)?.let { game += it }
      planner = when (val update = planner.afterMoves(game)) {
        is GameUpdate.Continue -> update.planner
        is GameUpdate.Close -> break
      }
    }
    assertEquals(listOf(a, c, e), submitted)
    assertEquals(movesBefore + line, game)
  }

  @Test
  fun `an explored line on your turn starts with your own move`() {
    val explored = Variation(10, listOf(a, b, c))
    val planner = openOnOwnTurn(explored, shown = 12)
    assertEquals(a, planner.ownMove)
    assertEquals(listOf(listOf(b, c)), planner.lines)
    assertEquals(listOf(a, b), planner.shownMoves)
    assertTrue(openOnOwnTurn(explored, shown = 10).isBeforeOwnMove)
    assertEquals(listOf(a), openOnOwnTurn(explored, shown = 11).shownMoves)
  }
}
