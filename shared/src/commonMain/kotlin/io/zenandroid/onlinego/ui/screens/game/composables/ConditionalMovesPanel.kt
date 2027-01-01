package io.zenandroid.onlinego.ui.screens.game.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.gamelogic.Util
import io.zenandroid.onlinego.resources.Res
import io.zenandroid.onlinego.resources.game_conditional_empty
import io.zenandroid.onlinego.resources.game_conditional_empty_own_move
import io.zenandroid.onlinego.resources.game_conditional_pass
import io.zenandroid.onlinego.resources.game_conditional_prompt_first_move
import io.zenandroid.onlinego.resources.game_conditional_prompt_next_move
import io.zenandroid.onlinego.resources.game_conditional_prompt_own_move
import io.zenandroid.onlinego.resources.game_conditional_prompt_reply
import io.zenandroid.onlinego.resources.game_conditional_show_current_position
import io.zenandroid.onlinego.resources.game_conditional_show_folded_moves
import io.zenandroid.onlinego.resources.game_conditional_show_move
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner
import io.zenandroid.onlinego.ui.screens.game.ConditionalTreeLayout
import io.zenandroid.onlinego.ui.screens.game.ConditionalTreeLayout.Item
import io.zenandroid.onlinego.ui.screens.game.movesToFold
import org.jetbrains.compose.resources.stringResource

private val CELL_SIZE = 48.dp
private val ROOT_WIDTH = 34.dp
private val ROOT_CENTER = 16.dp
private val ROOT_SIZE = 14.dp
private val TREE_PADDING = 6.dp
private val STONE_SIZE = 36.dp
private val EXPECTED_MOVE_CENTER = 26.dp
private val REPLY_CENTER = 22.dp
private val FORK_CORNER = 12.dp
private val blackStoneBrush = Brush.verticalGradient(listOf(Color(0xFF757575), Color(0xFF1C1C1C)))
private val whiteStoneBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFD9DBE6)))

private val Item?.top: Dp get() = CELL_SIZE * (this?.row ?: 0) + TREE_PADDING
private val Item?.left: Dp get() = if (this == null) 0.dp else ROOT_WIDTH + CELL_SIZE * column
private val Item?.width: Dp get() = if (this == null) ROOT_WIDTH else CELL_SIZE
private val Item?.centerX: Dp
  get() = left + when {
    this == null -> ROOT_CENTER
    isFold -> CELL_SIZE / 2
    isReply -> REPLY_CENTER
    else -> EXPECTED_MOVE_CENTER
  }
private val Item?.centerY: Dp get() = top + CELL_SIZE / 2

@Composable
fun ConditionalMovesPrompt(planner: ConditionalPlanner, modifier: Modifier = Modifier) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier
      .fillMaxWidth()
      .height(64.dp)
      .padding(horizontal = 16.dp)
  ) {
    Stone(
      color = if (planner.isReplyNext || planner.isBeforeOwnMove) planner.opponentColor.opponent else planner.opponentColor,
      size = 28.dp
    )
    Text(
      text = stringResource(
        when {
          planner.isBeforeOwnMove -> Res.string.game_conditional_prompt_own_move
          planner.isReplyNext -> Res.string.game_conditional_prompt_reply
          planner.path.isEmpty() -> Res.string.game_conditional_prompt_first_move
          else -> Res.string.game_conditional_prompt_next_move
        }
      ),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun ConditionalMovesTree(
  planner: ConditionalPlanner,
  boardHeight: Int,
  onCurrentPositionSelected: () -> Unit,
  onMoveSelected: (List<Cell>) -> Unit,
  onUnfold: (List<Cell>) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (planner.draft.isEmpty && planner.ownMove == null) {
    Text(
      text = stringResource(
        if (planner.startsWithOwnMove) Res.string.game_conditional_empty_own_move
        else Res.string.game_conditional_empty
      ),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = modifier.padding(16.dp)
    )
    return
  }
  BoxWithConstraints(modifier) {
    val columns = ((maxWidth - ROOT_WIDTH - TREE_PADDING) / CELL_SIZE).toInt()
    val movesToFold = remember(planner.rootMoveNumber, planner.startsWithOwnMove, columns) {
      planner.draft.movesToFold(if (planner.startsWithOwnMove) columns - 1 else columns)
    }
    val layout = remember(planner.draft, planner.foldedMoves, planner.startsWithOwnMove, movesToFold) {
      ConditionalTreeLayout.of(planner.draft, planner.foldedMoves intersect movesToFold, planner.startsWithOwnMove)
    }
    ScrollableTree(planner, layout, boardHeight, onCurrentPositionSelected, onMoveSelected, onUnfold)
  }
}

@Composable
private fun ScrollableTree(
  planner: ConditionalPlanner,
  layout: ConditionalTreeLayout,
  boardHeight: Int,
  onCurrentPositionSelected: () -> Unit,
  onMoveSelected: (List<Cell>) -> Unit,
  onUnfold: (List<Cell>) -> Unit,
) {
  val shownItem = layout.items.firstOrNull { planner.canGoBack && it.path == planner.path }
  val horizontalScroll = rememberScrollState()
  val verticalScroll = rememberScrollState()
  val density = LocalDensity.current

  LaunchedEffect(planner.shownMoves) {
    withFrameNanos {}
    with(density) {
      val left = (shownItem.left - CELL_SIZE).roundToPx()
      val right = (shownItem.left + shownItem.width + CELL_SIZE).roundToPx()
      val top = (shownItem.top - TREE_PADDING).roundToPx()
      val bottom = (shownItem.top + CELL_SIZE + TREE_PADDING).roundToPx()
      horizontalScroll.scrollTo(
        horizontalScroll.value.coerceAtLeast(right - horizontalScroll.viewportSize).coerceAtMost(left)
      )
      verticalScroll.scrollTo(
        verticalScroll.value.coerceAtLeast(bottom - verticalScroll.viewportSize).coerceAtMost(top)
      )
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(verticalScroll, overscrollEffect = null)
        .horizontalScroll(horizontalScroll, overscrollEffect = null)
    ) {
      val pathColor = MaterialTheme.colorScheme.primary
      val linkColor = MaterialTheme.colorScheme.outlineVariant
      Box(
        Modifier
          .size(
            width = ROOT_WIDTH + CELL_SIZE * layout.columnCount + TREE_PADDING,
            height = CELL_SIZE * layout.rowCount + TREE_PADDING * 2,
          )
          .drawBehind {
            val (onPath, others) = layout.items.partition { planner.canGoBack && planner.path.startsWith(it.path) }
            others.forEach { drawLink(it, linkColor, 2.dp) }
            onPath.forEach { drawLink(it, pathColor, 3.5.dp) }
          }
      ) {
        CurrentPosition(
          shown = !planner.canGoBack,
          onClick = onCurrentPositionSelected,
        )
        layout.items.forEach { item ->
          if (item.isFold) {
            FoldedMoves(
              item = item,
              onPath = planner.path.startsWith(item.path),
              onClick = { onUnfold(item.path) },
            )
          } else {
            PlannedMove(
              item = item,
              move = item.path.lastOrNull() ?: planner.ownMove ?: return@forEach,
              number = item.path.size + if (planner.startsWithOwnMove) 1 else 0,
              color = if (item.isReply) planner.opponentColor.opponent else planner.opponentColor,
              shown = item === shownItem,
              onSelectedLine = planner.selectedLine.startsWith(item.path),
              boardHeight = boardHeight,
              onClick = { onMoveSelected(item.path) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CurrentPosition(shown: Boolean, onClick: () -> Unit) {
  val color = MaterialTheme.colorScheme.primary
  TreeCell(
    item = null,
    description = stringResource(Res.string.game_conditional_show_current_position),
    selected = shown,
    onClick = onClick,
  ) {
    Box(
      Modifier
        .offset(x = ROOT_CENTER - ROOT_SIZE / 2)
        .size(ROOT_SIZE)
        .shownRing(shown)
        .background(color, CircleShape)
    )
  }
}

@Composable
private fun FoldedMoves(item: Item, onPath: Boolean, onClick: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  TreeCell(
    item = item,
    description = stringResource(Res.string.game_conditional_show_folded_moves, item.foldedMoves),
    selected = false,
    onClick = onClick,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .align(Alignment.Center)
        .height(28.dp)
        .widthIn(min = 38.dp)
        .background(
          if (onPath) colors.primaryContainer else colors.surfaceContainerHighest,
          CircleShape
        )
    ) {
      CellText(
        text = "+${item.foldedMoves}",
        color = if (onPath) colors.onPrimaryContainer else colors.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PlannedMove(
  item: Item,
  move: Cell,
  number: Int,
  color: StoneType,
  shown: Boolean,
  onSelectedLine: Boolean,
  boardHeight: Int,
  onClick: () -> Unit,
) {
  val label = moveLabel(move, boardHeight)
  val stone = stoneColors(color, onSelectedLine)
  TreeCell(
    item = item,
    description = stringResource(Res.string.game_conditional_show_move, label, number),
    selected = shown,
    onClick = onClick,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .offset(x = item.centerX - item.left - STONE_SIZE / 2)
        .size(STONE_SIZE)
        .shownRing(shown)
        .background(stone.fill, CircleShape)
        .border(1.dp, stone.border, CircleShape)
    ) {
      CellText(text = label, color = stone.text)
    }
  }
}

@Composable
private fun TreeCell(
  item: Item?,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    contentAlignment = Alignment.CenterStart,
    modifier = Modifier
      .offset(x = item.left, y = item.top)
      .width(item.width)
      .height(CELL_SIZE)
      .selectable(
        selected = selected,
        interactionSource = null,
        indication = ripple(bounded = false, radius = CELL_SIZE / 2),
        role = Role.Button,
        onClick = onClick,
      )
      .semantics { contentDescription = description },
    content = content,
  )
}

@Composable
private fun CellText(text: String, color: Color) {
  Text(
    text = text,
    color = color,
    fontSize = with(LocalDensity.current) { 12.dp.toSp() },
    fontWeight = FontWeight.Bold,
    maxLines = 1,
    softWrap = false,
    modifier = Modifier.clearAndSetSemantics {},
  )
}

private class StoneColors(val fill: Brush, val border: Color, val text: Color)

@Composable
private fun stoneColors(color: StoneType, onSelectedLine: Boolean): StoneColors {
  val outline = MaterialTheme.colorScheme.outline
  val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
  return when {
    onSelectedLine && color == StoneType.BLACK -> StoneColors(blackStoneBrush, outline, Color.White)
    onSelectedLine -> StoneColors(whiteStoneBrush, outline, Color(0xFF1C1B1F))
    color == StoneType.BLACK && dark -> StoneColors(SolidColor(Color(0xFF29272D)), Color(0xFF605C66), Color(0xFFA9A4B0))
    color == StoneType.BLACK -> StoneColors(SolidColor(Color(0xFF85818C)), Color(0xFF85818C), Color.White)
    dark -> StoneColors(SolidColor(Color(0xFF8A8690)), Color(0xFF8A8690), Color(0xFF141318))
    else -> StoneColors(SolidColor(Color.White), Color(0xFFBDB8C3), Color(0xFF6B6672))
  }
}

@Composable
private fun Modifier.shownRing(shown: Boolean): Modifier {
  if (!shown) return this
  val ringColor = MaterialTheme.colorScheme.primary
  val gapColor = MaterialTheme.colorScheme.surface
  return drawBehind {
    val radius = size.minDimension / 2
    drawCircle(gapColor, radius + 2.5.dp.toPx())
    drawCircle(ringColor, radius + 4.dp.toPx(), style = Stroke(3.dp.toPx()))
  }
}

private fun DrawScope.drawLink(item: Item, color: Color, width: Dp) {
  val start = Offset(item.parent.centerX.toPx(), item.parent.centerY.toPx())
  val end = Offset(item.centerX.toPx(), item.centerY.toPx())
  val corner = FORK_CORNER.toPx()
  val path = Path().apply {
    moveTo(start.x, start.y)
    if (start.y != end.y) {
      lineTo(start.x, end.y - corner)
      quadraticTo(start.x, end.y, start.x + corner, end.y)
    }
    lineTo(end.x, end.y)
  }
  drawPath(path, color, style = Stroke(width.toPx()))
}

private fun List<Cell>.startsWith(path: List<Cell>) = take(path.size) == path

@Composable
fun moveLabel(move: Cell, boardHeight: Int): String =
  if (move.isPass) stringResource(Res.string.game_conditional_pass)
  else Util.getGTPCoordinates(move, boardHeight)

@Composable
private fun Stone(color: StoneType, size: Dp) {
  Box(
    Modifier
      .size(size)
      .background(if (color == StoneType.BLACK) blackStoneBrush else whiteStoneBrush, CircleShape)
      .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
  )
}
