package io.zenandroid.onlinego.ui.screens.game.composables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.gamelogic.Util
import io.zenandroid.onlinego.resources.Res
import io.zenandroid.onlinego.resources.game_conditional_empty
import io.zenandroid.onlinego.resources.game_conditional_pass
import io.zenandroid.onlinego.resources.game_conditional_prompt_first_move
import io.zenandroid.onlinego.resources.game_conditional_prompt_next_move
import io.zenandroid.onlinego.resources.game_conditional_prompt_reply
import io.zenandroid.onlinego.resources.game_conditional_remove_move
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner
import org.jetbrains.compose.resources.stringResource

private const val SHARED_MOVE_ALPHA = .62f
private val LINE_HEIGHT = 52.dp
private val MOVE_SPACING = 5.dp
private val REMOVABLE_MOVE_SIZE = 40.dp
private val EARLIER_MOVES_FADE = 72.dp
private val LATER_MOVES_FADE = 48.dp
private val blackStoneBrush = Brush.verticalGradient(listOf(Color(0xFF757575), Color(0xFF1C1C1C)))
private val whiteStoneBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFD9DBE6)))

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
      color = if (planner.isReplyNext) planner.opponentColor.opponent else planner.opponentColor,
      size = 28.dp
    )
    Text(
      text = stringResource(
        when {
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
fun ConditionalMovesList(
  planner: ConditionalPlanner,
  boardHeight: Int,
  onLineSelected: (List<Cell>) -> Unit,
  onMoveSelected: (Int) -> Unit,
  onMoveRemoved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (planner.lines.isEmpty()) {
    Text(
      text = stringResource(Res.string.game_conditional_empty),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = modifier.padding(16.dp)
    )
    return
  }
  val listState = rememberLazyListState()
  val selectedIndex = planner.lines.indexOf(planner.selectedLine)
  LaunchedEffect(selectedIndex, planner.lines.size) {
    if (selectedIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == selectedIndex }) {
      listState.animateScrollToItem(selectedIndex)
    }
  }
  LazyColumn(state = listState, modifier = modifier) {
    itemsIndexed(planner.lines) { index, line ->
      val previous = planner.lines.getOrNull(index - 1).orEmpty()
      ConditionalLine(
        line = line,
        sharedMovesCount = line.zip(previous).takeWhile { (move, other) -> move == other }.size,
        shownMovesCount = if (index == selectedIndex) planner.path.size else 0,
        selected = index == selectedIndex,
        opponentColor = planner.opponentColor,
        boardHeight = boardHeight,
        onClick = { if (index != selectedIndex) onLineSelected(line) },
        onMoveSelected = onMoveSelected,
        onMoveRemoved = onMoveRemoved,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
private fun ConditionalLine(
  line: List<Cell>,
  sharedMovesCount: Int,
  shownMovesCount: Int,
  selected: Boolean,
  opponentColor: StoneType,
  boardHeight: Int,
  onClick: () -> Unit,
  onMoveSelected: (Int) -> Unit,
  onMoveRemoved: () -> Unit,
) {
  val scrollState = rememberScrollState()
  var shownMoveBounds by remember(shownMovesCount) { mutableStateOf<Rect?>(null) }
  val density = LocalDensity.current
  val earlierMovesFade = with(density) { EARLIER_MOVES_FADE.toPx() }
  val laterMovesFade = with(density) { LATER_MOVES_FADE.toPx() }

  LaunchedEffect(shownMovesCount, shownMoveBounds, scrollState.maxValue, scrollState.viewportSize) {
    if (shownMovesCount in 1 until line.size) {
      shownMoveBounds?.let {
        scrollState.scrollTo(
          scrollState.value
            .coerceAtMost((it.left - earlierMovesFade).toInt())
            .coerceAtLeast((it.right + laterMovesFade - scrollState.viewportSize).toInt())
        )
      }
    } else {
      scrollState.scrollTo(scrollState.maxValue)
    }
  }

  Box(
    contentAlignment = Alignment.CenterStart,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = LINE_HEIGHT)
      .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
      .selectable(selected = selected, onClick = onClick)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fadingEdges(
          start = { minOf(scrollState.value.toFloat(), EARLIER_MOVES_FADE.toPx()) },
          end = { minOf((scrollState.maxValue - scrollState.value).toFloat(), LATER_MOVES_FADE.toPx()) },
        )
        .horizontalScroll(scrollState, overscrollEffect = null)
        .padding(horizontal = 16.dp - MOVE_SPACING)
    ) {
      line.forEachIndexed { index, move ->
        val color = if (index % 2 == 0) opponentColor else opponentColor.opponent
        if (index == shownMovesCount - 1) {
          RemovableMove(
            move = move,
            color = color,
            boardHeight = boardHeight,
            onRemove = onMoveRemoved,
            modifier = Modifier
              .padding(horizontal = MOVE_SPACING)
              .onPlaced { shownMoveBounds = it.boundsInParent() }
          )
        } else {
          PlannedMove(
            move = move,
            color = color,
            selected = selected,
            boardHeight = boardHeight,
            modifier = Modifier
              .alpha(if (index < sharedMovesCount) SHARED_MOVE_ALPHA else 1f)
              .then(
                if (selected) {
                  Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onMoveSelected(index) }
                } else {
                  Modifier
                }
              )
              .heightIn(min = LINE_HEIGHT)
              .padding(horizontal = MOVE_SPACING)
          )
        }
      }
    }
  }
}

@Composable
private fun RemovableMove(
  move: Cell,
  color: StoneType,
  boardHeight: Int,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
  Surface(
    modifier = modifier.height(REMOVABLE_MOVE_SIZE),
    shape = RoundedCornerShape(8.dp),
    color = contentColor.copy(alpha = .12f),
    contentColor = contentColor,
    border = BorderStroke(1.dp, contentColor.copy(alpha = .4f)),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PlannedMove(
        move = move,
        color = color,
        selected = true,
        boardHeight = boardHeight,
        modifier = Modifier.padding(horizontal = 8.dp)
      )
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxHeight()
          .width(REMOVABLE_MOVE_SIZE)
          .background(contentColor.copy(alpha = .2f))
          .clickable(onClick = onRemove)
      ) {
        Icon(
          imageVector = Icons.Default.Clear,
          contentDescription = stringResource(
            Res.string.game_conditional_remove_move,
            moveLabel(move, boardHeight)
          ),
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun PlannedMove(
  move: Cell,
  color: StoneType,
  selected: Boolean,
  boardHeight: Int,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    modifier = modifier
  ) {
    Stone(color = color, size = 14.dp)
    Text(
      text = moveLabel(move, boardHeight),
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
    )
  }
}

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

private fun Modifier.fadingEdges(
  start: Density.() -> Float,
  end: Density.() -> Float,
): Modifier = this
  .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
  .drawWithContent {
    drawContent()
    val startWidth = start()
    val endWidth = end()
    if (startWidth > 0f) {
      drawRect(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, startWidth),
        blendMode = BlendMode.DstIn
      )
    }
    if (endWidth > 0f) {
      drawRect(
        brush = Brush.horizontalGradient(
          listOf(Color.Black, Color.Transparent),
          size.width - endWidth,
          size.width
        ),
        blendMode = BlendMode.DstIn
      )
    }
  }
