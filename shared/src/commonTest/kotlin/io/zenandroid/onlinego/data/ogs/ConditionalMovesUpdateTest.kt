package io.zenandroid.onlinego.data.ogs

import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.utils.appJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConditionalMovesUpdateTest {
  private val lines = listOf(listOf(Cell(15, 3), Cell(3, 15), Cell(3, 3)))

  @Test
  fun `decodes the message sent by the server`() {
    val update = appJson.decodeFromString<ConditionalMovesUpdate>(
      """{"player_id":3056,"move_number":4,"moves":[null,{"pd":["dp",{"dd":[null,{}]}]}]}"""
    )
    assertEquals(3056, update.player_id)
    assertEquals(4, update.move_number)
    assertEquals(lines, update.tree.lines)
  }

  @Test
  fun `accepts the field name documented in the protocol`() {
    val update = appJson.decodeFromString<ConditionalMovesUpdate>(
      """{"game_id":1,"move_number":4,"conditional_moves":[null,{"pd":["dp",{"dd":[null,{}]}]}]}"""
    )
    assertEquals(lines, update.tree.lines)
  }

  @Test
  fun `a cleared plan decodes as empty`() {
    val update = appJson.decodeFromString<ConditionalMovesUpdate>("""{"move_number":4,"moves":null}""")
    assertTrue(update.tree.isEmpty)
  }
}
