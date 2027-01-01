package io.zenandroid.onlinego.ui.screens.game

import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConditionalTreeLayoutTest {
  private fun line(moves: String) = moves.split(" ").map { Cell(it[0] - 'A', it.drop(1).toInt()) }

  private fun treeOf(vararg lines: String) = lines.map(::line).fold(ConditionalMoveTree.EMPTY) { tree, line ->
    line.indices.fold(tree) { acc, i -> acc.play(line.take(i), line[i]) }
  }

  private fun ConditionalTreeLayout.describe() = items.map { item ->
    val name = if (item.isFold) "+${item.foldedMoves}" else item.path.last().let { "${'A' + it.x}${it.y}" }
    "$name ${item.column},${item.row}"
  }

  private val trunk = "D8 H7 E3 D4 D5 C5"
  private val branched = treeOf(
    "$trunk D6 C6 C7",
    "$trunk C6 D6 E5 C4 B6",
    "$trunk C6 D6 E5 C4 E6 D7 C7 E7 F7 E8 E9 F8",
    "$trunk C6 D6 E5 C4 E6 D7 C7 E7 F7 E8 F8 E9",
  )

  @Test
  fun `every move is drawn once and forks start a new row`() {
    val layout = ConditionalTreeLayout.of(branched)
    assertEquals(24, layout.items.size)
    assertEquals(4, layout.rowCount)
    assertEquals(18, layout.columnCount)
    val fork = layout.items.single { it.path == line("$trunk C6") }
    assertEquals(line(trunk), fork.parent?.path)
    assertEquals(6 to 1, fork.column to fork.row)
  }

  @Test
  fun `long stretches fold between their first and last move`() {
    val layout = ConditionalTreeLayout.of(branched, branched.movesToFold())
    assertEquals(
      listOf(
        "D8 0,0", "+4 1,0", "C5 2,0", "D6 3,0", "C6 4,0", "C7 5,0",
        "C6 3,1", "D6 4,1", "E5 5,1", "C4 6,1", "B6 7,1",
        "E6 7,2", "+4 8,2", "E8 9,2", "E9 10,2", "F8 11,2",
        "F8 10,3", "E9 11,3",
      ),
      layout.describe()
    )
  }

  @Test
  fun `no two items share a place`() {
    listOf(emptySet(), branched.movesToFold()).forEach { folded ->
      val places = ConditionalTreeLayout.of(branched, folded).items.map { it.column to it.row }
      assertEquals(places.distinct(), places)
    }
  }

  @Test
  fun `forks at the current position have no parent`() {
    val layout = ConditionalTreeLayout.of(treeOf("A1 B1", "C1 D1"))
    assertEquals(listOf("A1 0,0", "B1 1,0", "C1 0,1", "D1 1,1"), layout.describe())
    assertEquals(listOf(null, null), layout.items.filter { it.column == 0 }.map { it.parent })
  }

  @Test
  fun `stretches of four moves stay open`() {
    assertTrue(treeOf("A1 B1 C1 D1").movesToFold().isEmpty())
    assertEquals(3, treeOf("A1 B1 C1 D1 E1").movesToFold().size)
  }

  @Test
  fun `nothing folds while every line fits`() {
    val sixMoves = treeOf("A1 B1 C1 D1 E1 F1")
    assertTrue(sixMoves.movesToFold(columns = 6).isEmpty())
    assertEquals(4, sixMoves.movesToFold(columns = 5).size)
    assertTrue(branched.movesToFold(columns = 18).isEmpty())
  }

  @Test
  fun `only as much folds as the width needs`() {
    val deepFold = line("$trunk C6 D6 E5 C4 E6 D7 C7")
    val widths = (9..18).associateWith { branched.movesToFold(it) }
    assertEquals(branched.movesToFold(), widths[12])
    assertEquals(branched.movesToFold(), widths[9])
    assertEquals(4, widths.getValue(15).size)
    assertTrue(deepFold !in widths.getValue(15) || line("D8 H7") !in widths.getValue(15))
  }

  @Test
  fun `short lines stay open next to a long one`() {
    val tree = treeOf("A1 B1 C1 D1 E1 F1", "A2 B2 C2 D2 E2 F2 G2 H2 I2")
    assertTrue(tree.movesToFold(columns = 7).all { it.first() == Cell(0, 2) })
    assertEquals(7, tree.movesToFold(columns = 7).size)
  }

  @Test
  fun `unfolding opens only the fold it is in`() {
    val remaining = branched.movesToFold().unfoldedAt(line("D8 H7 E3"))
    assertEquals(4, remaining.size)
    assertTrue(remaining.all { it.size > 11 })
  }

  @Test
  fun `an empty plan has no items`() {
    val layout = ConditionalTreeLayout.of(ConditionalMoveTree.EMPTY)
    assertEquals(listOf(0, 0, 0), listOf(layout.items.size, layout.columnCount, layout.rowCount))
  }

  @Test
  fun `your own move comes before every line`() {
    val layout = ConditionalTreeLayout.of(treeOf("A1 B1", "C1 D1"), startsWithOwnMove = true)
    val ownMove = layout.items.first()
    assertEquals(emptyList(), ownMove.path)
    assertTrue(ownMove.isReply)
    assertEquals(listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1, 2 to 1), layout.items.map { it.column to it.row })
    assertEquals(listOf(ownMove, ownMove), layout.items.filter { it.column == 1 }.map { it.parent })
  }
}
