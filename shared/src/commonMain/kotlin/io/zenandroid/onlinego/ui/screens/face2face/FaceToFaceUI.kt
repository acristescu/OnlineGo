@file:OptIn(ExperimentalMaterial3Api::class)

package io.zenandroid.onlinego.ui.screens.face2face

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.zenandroid.onlinego.data.model.Position
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.StoneType.BLACK
import io.zenandroid.onlinego.data.model.StoneType.WHITE
import io.zenandroid.onlinego.resources.Res
import io.zenandroid.onlinego.resources.black_shield
import io.zenandroid.onlinego.resources.face_to_face_avatar_content_description
import io.zenandroid.onlinego.resources.face_to_face_ko_dialog_message
import io.zenandroid.onlinego.resources.face_to_face_ko_dialog_title
import io.zenandroid.onlinego.resources.face_to_face_new_game_size
import io.zenandroid.onlinego.resources.face_to_face_new_game_title
import io.zenandroid.onlinego.resources.face_to_face_player_1
import io.zenandroid.onlinego.resources.face_to_face_player_2
import io.zenandroid.onlinego.resources.face_to_face_score_captures
import io.zenandroid.onlinego.resources.face_to_face_score_dead
import io.zenandroid.onlinego.resources.face_to_face_score_komi
import io.zenandroid.onlinego.resources.face_to_face_score_territory
import io.zenandroid.onlinego.resources.face_to_face_score_total
import io.zenandroid.onlinego.resources.face_to_face_start_new_game
import io.zenandroid.onlinego.resources.handicap
import io.zenandroid.onlinego.resources.ok
import io.zenandroid.onlinego.resources.placeholder
import io.zenandroid.onlinego.resources.white_shield
import io.zenandroid.onlinego.ui.composables.Board
import io.zenandroid.onlinego.ui.composables.BottomBar
import io.zenandroid.onlinego.ui.composables.TitleBar
import io.zenandroid.onlinego.ui.composables.isLandscape
import io.zenandroid.onlinego.ui.screens.face2face.Action.BoardCellDragged
import io.zenandroid.onlinego.ui.screens.face2face.Action.BoardCellTapUp
import io.zenandroid.onlinego.ui.screens.face2face.Action.BottomButtonPressed
import io.zenandroid.onlinego.ui.screens.face2face.Action.KOMoveDialogDismiss
import io.zenandroid.onlinego.ui.screens.face2face.Action.NewGameDialogDismiss
import io.zenandroid.onlinego.ui.screens.face2face.Action.StartNewGame
import io.zenandroid.onlinego.ui.screens.face2face.Button.Estimate
import io.zenandroid.onlinego.ui.screens.face2face.Button.GameSettings
import io.zenandroid.onlinego.ui.screens.face2face.Button.Next
import io.zenandroid.onlinego.ui.screens.face2face.Button.Previous
import io.zenandroid.onlinego.ui.screens.game.ExtraStatusField
import io.zenandroid.onlinego.ui.theme.OnlineGoPreviewTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.max

@Composable
fun FaceToFaceScreen(
  viewModel: FaceToFaceViewModel = koinViewModel(),
  onNavigateBack: () -> Unit,
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  FaceToFaceContent(state, viewModel::onAction, onNavigateBack)
}

@Composable
private fun FaceToFaceContent(
  state: FaceToFaceState,
  onUserAction: (Action) -> Unit,
  onBackPressed: () -> Unit,
) {
  if (!isLandscape()) {
    Column(
      Modifier
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .systemBarsPadding()
        .fillMaxSize()
    ) {
      TitleBar(
        title = stringResource(state.titleResId),
        titleIcon = null,
        onTitleClicked = null,
        onBack = onBackPressed,
        moreMenuItems = emptyList(),
      )

      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .padding(horizontal = 16.dp)
          .padding(top = 16.dp, bottom = 16.dp)
          .fillMaxWidth()
      ) {
        Column {
          UserImage(BLACK)
          Text(
            text = stringResource(Res.string.face_to_face_player_1),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(84.dp)
          )
        }
        state.position?.let { ScoreSheet(it) } ?: Spacer(modifier = Modifier.weight(1f))
        Column {
          UserImage(WHITE, Modifier.padding(start = 4.dp))
          Text(
            text = stringResource(Res.string.face_to_face_player_2),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(84.dp)
          )
        }
      }
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        Board(
          boardWidth = state.position?.boardWidth ?: 19,
          boardHeight = state.position?.boardHeight ?: 19,
          position = state.position,
          interactive = state.boardInteractive,
          drawTerritory = state.drawTerritory,
          drawLastMove = state.showLastMove,
          fadeOutRemovedStones = state.fadeOutRemovedStones,
          candidateMove = state.candidateMove,
          candidateMoveType = state.position?.nextToMove,
          onTapMove = { onUserAction(BoardCellDragged(it)) },
          onTapUp = { onUserAction(BoardCellTapUp(it)) },
          modifier = Modifier
            .weight(1f, fill = false)
            .shadow(1.dp, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
        )
        ExtraStatusField(
          text = state.extraStatusResId?.let { stringResource(it) },
          modifier = Modifier
            .background(Color(0xFF867484))
            .fillMaxWidth()
            .padding(4.dp),
        )
      }
      BottomBar(
        buttons = state.buttons,
        bottomText = state.bottomTextResId?.let { stringResource(it) },
        onButtonPressed = { onUserAction(BottomButtonPressed(it as Button)) }
      )
    }
  } else {
    Row(
      Modifier
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .fillMaxSize()
        .systemBarsPadding()
    ) {
      Column(
        Modifier
          .width(0.dp)
          .weight(1f)
      ) {
        TitleBar(
          title = stringResource(state.titleResId),
          titleIcon = null,
          onTitleClicked = null,
          onBack = onBackPressed,
          moreMenuItems = emptyList(),
        )

        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp, bottom = 16.dp)
            .fillMaxWidth()
        ) {
          Column {
            UserImage(BLACK)
            Text(
              text = stringResource(Res.string.face_to_face_player_1),
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurface,
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.width(84.dp)
            )
          }
          state.position?.let { ScoreSheet(it) } ?: Spacer(modifier = Modifier.weight(1f))
          Column {
            UserImage(WHITE, Modifier.padding(start = 4.dp))
            Text(
              text = stringResource(Res.string.face_to_face_player_2),
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurface,
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.width(84.dp)
            )
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        BottomBar(
          buttons = state.buttons,
          bottomText = state.bottomTextResId?.let { stringResource(it) },
          onButtonPressed = { onUserAction(BottomButtonPressed(it as Button)) }
        )
      }
      Board(
        boardWidth = state.position?.boardWidth ?: 19,
        boardHeight = state.position?.boardHeight ?: 19,
        position = state.position,
        interactive = state.boardInteractive,
        drawTerritory = state.drawTerritory,
        drawLastMove = state.showLastMove,
        fadeOutRemovedStones = state.fadeOutRemovedStones,
        candidateMove = state.candidateMove,
        candidateMoveType = state.position?.nextToMove,
        onTapMove = { onUserAction(BoardCellDragged(it)) },
        onTapUp = { onUserAction(BoardCellTapUp(it)) },
        modifier = Modifier
          .shadow(1.dp, MaterialTheme.shapes.medium)
          .clip(MaterialTheme.shapes.medium)
      )
    }
  }

  if (state.koMoveDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(KOMoveDialogDismiss) },
      confirmButton = {
        TextButton(onClick = { onUserAction(KOMoveDialogDismiss) }) {
          Text(stringResource(Res.string.ok))
        }
      },
      text = { Text(stringResource(Res.string.face_to_face_ko_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.face_to_face_ko_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }

  if (state.newGameDialogShowing) {
    NewGameDialog(onUserAction, state.newGameParameters)
  }
}

@Composable
private fun ScoreSheet(pos: Position) {
  CompositionLocalProvider(
    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
  ) {
    val hasDeadStones =
      pos.blackDeadStones.isNotEmpty() || pos.whiteDeadStones.isNotEmpty()
    val hasTerritory =
      pos.blackTerritory.isNotEmpty() || pos.whiteTerritory.isNotEmpty()
    val whiteScore =
      (pos.komi ?: 0f) + pos.whiteTerritory.size + pos.whiteCaptureCount + pos.blackDeadStones.size
    val blackScore = pos.blackTerritory.size + pos.blackCaptureCount + pos.whiteDeadStones.size

    val maxWhite = max(whiteScore, pos.whiteCaptureCount.toFloat())
    val padding = when {
      maxWhite >= 100 -> 3
      maxWhite >= 10 -> 2
      else -> 1
    }
    Column(
      horizontalAlignment = Alignment.End,
    ) {
      Text(
        text = "0".padStart(padding + 2, ' '),
      )
      Text(text = pos.blackCaptureCount.toString())
      if (hasDeadStones) {
        Text(text = pos.whiteDeadStones.size.toString())
      }
      if (hasTerritory) {
        Text(text = pos.blackTerritory.size.toString())
        Text(text = blackScore.toString())
      }
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 8.dp)
    ) {
      Text(text = stringResource(Res.string.face_to_face_score_komi))
      Text(text = stringResource(Res.string.face_to_face_score_captures))
      if (hasDeadStones) {
        Text(text = stringResource(Res.string.face_to_face_score_dead))
      }
      if (hasTerritory) {
        Text(text = stringResource(Res.string.face_to_face_score_territory))
        Text(text = stringResource(Res.string.face_to_face_score_total))
      }
    }
    Column {
      Text(text = (pos.komi ?: 0f).toString().padStart(padding + 2, ' '))
      Text(text = pos.whiteCaptureCount.toString().padStart(padding, ' '))
      if (hasDeadStones) {
        Text(text = pos.blackDeadStones.size.toString().padStart(padding, ' '))
      }
      if (hasTerritory) {
        Text(text = pos.whiteTerritory.size.toString().padStart(padding, ' '))
        Text(text = whiteScore.toString().padStart(padding, ' '))
      }
    }
  }
}

@Composable
private fun NewGameDialog(onUserAction: (Action) -> Unit, newGameParameters: GameParameters) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0x88000000))
  )
  Dialog(onDismissRequest = { onUserAction(NewGameDialogDismiss) }) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .background(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(10.dp)
        )
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Text(
        text = stringResource(Res.string.face_to_face_new_game_title),
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .padding(bottom = 16.dp),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.headlineLarge,
      )
      SettingsRow(
        label = stringResource(Res.string.face_to_face_new_game_size),
        options = BoardSize.entries,
        selected = newGameParameters.size,
        onSelectionChanged = {
          onUserAction(Action.NewGameParametersChanged(newGameParameters.copy(size = it)))
        }
      )
      SettingsRow(
        label = stringResource(Res.string.handicap),
        options = (0..9).toList(),
        selected = newGameParameters.handicap,
        onSelectionChanged = {
          onUserAction(Action.NewGameParametersChanged(newGameParameters.copy(handicap = it)))
        }
      )
      Button(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 32.dp),
        onClick = { onUserAction(StartNewGame) }
      ) {
        Text(text = stringResource(Res.string.face_to_face_start_new_game))
      }
    }
  }
}

@Composable
private fun <T> SettingsRow(
  label: String,
  options: List<T>,
  selected: T,
  onSelectionChanged: (T) -> Unit
) {
  Row {
    Text(
      text = label,
      modifier = Modifier.align(CenterVertically),
      color = MaterialTheme.colorScheme.onSurface,
      style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(modifier = Modifier.weight(1f))
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
      expanded = expanded,
      onExpandedChange = { expanded = it },
      modifier = Modifier.width(130.dp)
    ) {
      TextField(
        readOnly = true,
        value = selected.toString(),
        onValueChange = { },
        trailingIcon = {
          ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        },
        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.menuAnchor()
      )
      ExposedDropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false }
      ) {
        options.forEach { selectionOption ->
          DropdownMenuItem(
            onClick = {
              onSelectionChanged(selectionOption)
              expanded = false
            },
            text = {
              Text(text = selectionOption.toString())
            }
          )
        }
      }
    }
  }
}

@Composable
private fun UserImage(
  color: StoneType,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .size(84.dp)
      .aspectRatio(1f, true)
  ) {
    val shape = RoundedCornerShape(14.dp)
    Image(
      painter = painterResource(Res.drawable.placeholder),
      contentDescription = stringResource(Res.string.face_to_face_avatar_content_description),
      modifier = Modifier
        .size(84.dp)
        .fillMaxSize()
        .padding(bottom = 4.dp, end = 4.dp)
        .shadow(2.dp, shape)
        .clip(shape)
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 4.dp)
    ) {
      val shield =
        if (color == BLACK) Res.drawable.black_shield else Res.drawable.white_shield
      Image(
        painter = painterResource(shield),
        contentDescription = null,
      )
    }
  }
}

@Preview
@Composable
fun Preview() {
  OnlineGoPreviewTheme {
    FaceToFaceContent(
      state = FaceToFaceState.INITIAL.copy(
        buttons = listOf(GameSettings, Estimate, Previous(false), Next(false))
      ),
      onUserAction = {},
      onBackPressed = {},
    )
  }
}

@Preview
@Composable
fun PreviewKODialog() {
  OnlineGoPreviewTheme {
    FaceToFaceContent(
      state = FaceToFaceState.INITIAL.copy(
        koMoveDialogShowing = true,
        buttons = listOf(GameSettings, Estimate, Previous(false), Next(false))
      ),
      onUserAction = {},
      onBackPressed = {},
    )
  }
}

@Preview
@Composable
fun PreviewNewGameDialog() {
  OnlineGoPreviewTheme {
    FaceToFaceContent(
      state = FaceToFaceState.INITIAL.copy(
        newGameDialogShowing = true,
        buttons = listOf(GameSettings, Estimate, Previous(false), Next(false))
      ),
      onUserAction = {},
      onBackPressed = {},
    )
  }
}

@Preview(
  device = "spec:parent=pixel_5,orientation=landscape",
  showBackground = true,
  showSystemUi = true
)
@Composable
fun PreviewLandscape() {
  OnlineGoPreviewTheme {
    FaceToFaceContent(
      state = FaceToFaceState.INITIAL.copy(
        buttons = listOf(GameSettings, Estimate, Previous(false), Next(false))
      ),
      onUserAction = {},
      onBackPressed = {},
    )
  }
}