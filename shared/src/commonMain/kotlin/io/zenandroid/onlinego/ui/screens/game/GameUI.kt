package io.zenandroid.onlinego.ui.screens.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.Icons.Outlined
import androidx.compose.material.icons.Icons.Rounded
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.Position
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.local.Game
import io.zenandroid.onlinego.data.model.local.Score
import io.zenandroid.onlinego.gamelogic.Util
import io.zenandroid.onlinego.resources.Res
import io.zenandroid.onlinego.resources.game_cancel_dialog_confirm
import io.zenandroid.onlinego.resources.game_cancel_dialog_dismiss
import io.zenandroid.onlinego.resources.game_cancel_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_change_reply_dialog_confirm
import io.zenandroid.onlinego.resources.game_conditional_change_reply_dialog_dismiss
import io.zenandroid.onlinego.resources.game_conditional_change_reply_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_change_own_move_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_change_reply_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_closed_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_closed_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_discard_dialog_confirm
import io.zenandroid.onlinego.resources.game_conditional_discard_dialog_dismiss
import io.zenandroid.onlinego.resources.game_conditional_discard_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_discard_dialog_message_own_move
import io.zenandroid.onlinego.resources.game_conditional_discard_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_remove_dialog_confirm
import io.zenandroid.onlinego.resources.game_conditional_remove_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_remove_dialog_message_shared
import io.zenandroid.onlinego.resources.game_conditional_remove_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_save_failed_dialog_message
import io.zenandroid.onlinego.resources.game_conditional_save_failed_dialog_title
import io.zenandroid.onlinego.resources.game_conditional_title
import io.zenandroid.onlinego.resources.game_confirm_dialog_title
import io.zenandroid.onlinego.resources.game_dialog_cancel
import io.zenandroid.onlinego.resources.game_info_ranked
import io.zenandroid.onlinego.resources.game_info_score
import io.zenandroid.onlinego.resources.game_info_score_handicap
import io.zenandroid.onlinego.resources.game_info_score_komi
import io.zenandroid.onlinego.resources.game_info_score_prisoners
import io.zenandroid.onlinego.resources.game_info_score_stones
import io.zenandroid.onlinego.resources.game_info_score_territory
import io.zenandroid.onlinego.resources.game_info_score_total
import io.zenandroid.onlinego.resources.game_info_time
import io.zenandroid.onlinego.resources.game_info_unranked
import io.zenandroid.onlinego.resources.game_info_versus_separator
import io.zenandroid.onlinego.resources.game_menu_accept_undo
import io.zenandroid.onlinego.resources.game_menu_download_sgf
import io.zenandroid.onlinego.resources.game_menu_open_in_browser
import io.zenandroid.onlinego.resources.game_opponent_undo_dialog_accept
import io.zenandroid.onlinego.resources.game_opponent_undo_dialog_ignore
import io.zenandroid.onlinego.resources.game_opponent_undo_dialog_message
import io.zenandroid.onlinego.resources.game_opponent_undo_dialog_title
import io.zenandroid.onlinego.resources.game_over_cancellation
import io.zenandroid.onlinego.resources.game_over_cancelled
import io.zenandroid.onlinego.resources.game_over_disconnection
import io.zenandroid.onlinego.resources.game_over_lost
import io.zenandroid.onlinego.resources.game_over_next_game
import io.zenandroid.onlinego.resources.game_over_points
import io.zenandroid.onlinego.resources.game_over_quick_replay
import io.zenandroid.onlinego.resources.game_over_rating_change
import io.zenandroid.onlinego.resources.game_over_rating_now
import io.zenandroid.onlinego.resources.game_over_rating_updating
import io.zenandroid.onlinego.resources.game_over_resignation
import io.zenandroid.onlinego.resources.game_over_timeout
import io.zenandroid.onlinego.resources.game_over_unknown_result
import io.zenandroid.onlinego.resources.game_over_view_board
import io.zenandroid.onlinego.resources.game_over_won
import io.zenandroid.onlinego.resources.game_pass_dialog_confirm
import io.zenandroid.onlinego.resources.game_pass_dialog_message
import io.zenandroid.onlinego.resources.game_player_points
import io.zenandroid.onlinego.resources.game_request_undo_dialog_confirm
import io.zenandroid.onlinego.resources.game_request_undo_dialog_message
import io.zenandroid.onlinego.resources.game_request_undo_dialog_title
import io.zenandroid.onlinego.resources.game_resign_dialog_confirm
import io.zenandroid.onlinego.resources.game_resign_dialog_message
import io.zenandroid.onlinego.resources.game_retry_dialog_confirm
import io.zenandroid.onlinego.resources.game_retry_dialog_message
import io.zenandroid.onlinego.resources.game_retry_dialog_title
import io.zenandroid.onlinego.resources.game_status_first_move_timer
import io.zenandroid.onlinego.resources.game_submitting_move
import io.zenandroid.onlinego.resources.game_title_black_to_move
import io.zenandroid.onlinego.resources.illegal_ko_move
import io.zenandroid.onlinego.resources.ko_explanation
import io.zenandroid.onlinego.resources.loading
import io.zenandroid.onlinego.resources.ok
import io.zenandroid.onlinego.ui.composables.BackHandler
import io.zenandroid.onlinego.ui.composables.Board
import io.zenandroid.onlinego.ui.composables.BottomBar
import io.zenandroid.onlinego.ui.composables.MoreMenuItem
import io.zenandroid.onlinego.ui.composables.TextResource
import io.zenandroid.onlinego.ui.composables.TitleBar
import io.zenandroid.onlinego.ui.composables.clockPeriodText
import io.zenandroid.onlinego.ui.composables.clockText
import io.zenandroid.onlinego.ui.composables.isLandscape
import io.zenandroid.onlinego.ui.composables.resolve
import io.zenandroid.onlinego.ui.composables.resolveOrNull
import io.zenandroid.onlinego.ui.composables.screenSize
import io.zenandroid.onlinego.ui.composables.textResource
import io.zenandroid.onlinego.ui.screens.game.Button.Analyze
import io.zenandroid.onlinego.ui.screens.game.Button.Chat
import io.zenandroid.onlinego.ui.screens.game.Button.ConfirmMove
import io.zenandroid.onlinego.ui.screens.game.Button.Remove
import io.zenandroid.onlinego.ui.screens.game.Button.DiscardChanges
import io.zenandroid.onlinego.ui.screens.game.Button.DiscardMove
import io.zenandroid.onlinego.ui.screens.game.Button.Estimate
import io.zenandroid.onlinego.ui.screens.game.Button.ExitAnalysis
import io.zenandroid.onlinego.ui.screens.game.Button.Next
import io.zenandroid.onlinego.ui.screens.game.Button.NextGame
import io.zenandroid.onlinego.ui.screens.game.Button.Pass
import io.zenandroid.onlinego.ui.screens.game.Button.Previous
import io.zenandroid.onlinego.ui.screens.game.Button.Resign
import io.zenandroid.onlinego.ui.screens.game.Button.SavePlan
import io.zenandroid.onlinego.ui.screens.game.Event.NavigateToGame
import io.zenandroid.onlinego.ui.screens.game.Event.OpenURL
import io.zenandroid.onlinego.ui.screens.game.UserAction.BlackPlayerClicked
import io.zenandroid.onlinego.ui.screens.game.UserAction.BoardCellDragged
import io.zenandroid.onlinego.ui.screens.game.UserAction.BoardCellTapUp
import io.zenandroid.onlinego.ui.screens.game.UserAction.BottomButtonPressed
import io.zenandroid.onlinego.ui.screens.game.UserAction.CancelDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.CancelDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.ChatDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.ChatSend
import io.zenandroid.onlinego.ui.screens.game.UserAction.ConditionalCurrentPositionSelected
import io.zenandroid.onlinego.ui.screens.game.UserAction.ConditionalMoveSelected
import io.zenandroid.onlinego.ui.screens.game.UserAction.ConditionalMovesUnfolded
import io.zenandroid.onlinego.ui.screens.game.UserAction.DiscardChangesDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.DiscardChangesDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.DownloadSGF
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameInfoClick
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameInfoDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameOverDialogAnalyze
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameOverDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameOverDialogNextGame
import io.zenandroid.onlinego.ui.screens.game.UserAction.GameOverDialogQuickReplay
import io.zenandroid.onlinego.ui.screens.game.UserAction.KOMoveDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.OpenInBrowser
import io.zenandroid.onlinego.ui.screens.game.UserAction.OpponentUndoRequestAccepted
import io.zenandroid.onlinego.ui.screens.game.UserAction.OpponentUndoRequestRejected
import io.zenandroid.onlinego.ui.screens.game.UserAction.PassDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.PassDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.PlayerDetailsDialogDismissed
import io.zenandroid.onlinego.ui.screens.game.UserAction.PlannerClosedDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.PlannerExit
import io.zenandroid.onlinego.ui.screens.game.UserAction.RemovalDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.RemovalDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.ReplyChangeDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.ReplyChangeDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.ResignDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.ResignDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.RetryDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.RetryDialogRetry
import io.zenandroid.onlinego.ui.screens.game.UserAction.SaveFailedDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.UserUndoDialogConfirm
import io.zenandroid.onlinego.ui.screens.game.UserAction.UserUndoDialogDismiss
import io.zenandroid.onlinego.ui.screens.game.UserAction.WhitePlayerClicked
import io.zenandroid.onlinego.ui.screens.game.composables.ChatDialog
import io.zenandroid.onlinego.ui.screens.game.composables.ConditionalMovesTree
import io.zenandroid.onlinego.ui.screens.game.composables.ConditionalMovesPrompt
import io.zenandroid.onlinego.ui.screens.game.composables.PlayerCard
import io.zenandroid.onlinego.ui.screens.game.composables.PlayerDetailsDialog
import io.zenandroid.onlinego.ui.screens.game.composables.moveLabel
import io.zenandroid.onlinego.ui.theme.LocalThemeSettings
import io.zenandroid.onlinego.ui.theme.OnlineGoPreviewTheme
import io.zenandroid.onlinego.usecases.RepoResult
import io.zenandroid.onlinego.utils.ClockPeriod
import io.zenandroid.onlinego.utils.CrashReporter
import io.zenandroid.onlinego.utils.LocalReviewRequester
import io.zenandroid.onlinego.utils.PlayerClock
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GameScreen(
  viewModel: GameViewModel = koinViewModel(),
  onNavigateBack: () -> Unit,
  onNavigateToGameScreen: (Game) -> Unit,
) {
  val playStoneSound by rememberUpdatedState(rememberStoneSound())
  val uriHandler = LocalUriHandler.current

  val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        viewModel.onPause()
      }
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
      }
    }

    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Spacer(Modifier.keepScreenOn())

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        Event.PlayStoneSound -> playStoneSound()
        is NavigateToGame -> onNavigateToGameScreen(event.game)
        is OpenURL -> uriHandler.openUri(event.url)

        null -> {}
      }
    }
  }

  val state by viewModel.state.collectAsStateWithLifecycle()

  val reviewRequester = LocalReviewRequester.current
  LaunchedEffect(state.shouldShowReviewPrompt) {
    if (state.shouldShowReviewPrompt && viewModel.consumeReviewPrompt()) {
      try {
        reviewRequester.requestReview()
      } catch (e: Exception) {
        CrashReporter.recordException(e)
      }
    }
  }

  if (!state.loading) {
    GameContent(
      state = state,
      onBack = onNavigateBack,
      onUserAction = viewModel::onUserAction
    )
  }

}

@Composable
fun GameContent(
  state: GameState,
  onUserAction: ((UserAction) -> Unit),
  onBack: (() -> Unit),
) {
  val planner = state.planner
  val onHeaderBack = if (planner != null) ({ onUserAction(PlannerExit) }) else onBack
  BackHandler(enabled = planner != null) { onUserAction(PlannerExit) }
  Column(
    Modifier
      .background(MaterialTheme.colorScheme.surfaceContainerLowest)
      .systemBarsPadding()
  ) {
    if (!isLandscape()) {
      Header(
        title = state.title.resolve(),
        opponentRequestedUndo = state.opponentRequestedUndo,
        onBack = onHeaderBack,
        onUserAction = onUserAction
      )
      if (state.showAnalysisPanel) {
        Spacer(modifier = Modifier.weight(1f)) // Placeholder
      }
      planner?.let { ConditionalMovesPrompt(it) }
      if (state.showPlayers) {
        BlackPlayerCard(
          state, onUserAction,
          modifier = Modifier
            .weight(.5f)
            .fillMaxWidth()
        )
      }
      ExtraStatusField(
        text = extraStatusText(state.blackExtraStatus.takeIf { planner == null }, state.timerDetails?.blackStartTimer),
        modifier = Modifier
          .background(Color(0xFF867484))
          .fillMaxWidth()
          .padding(4.dp)
          .align(CenterHorizontally),
      )
      Board(
        state = state,
        onUserAction = onUserAction,
        modifier = Modifier
          .heightIn(0.dp, screenSize().height * .6f)
          .align(CenterHorizontally)
      )
      ExtraStatusField(
        text = extraStatusText(state.whiteExtraStatus.takeIf { planner == null }, state.timerDetails?.whiteStartTimer),
        modifier = Modifier
          .background(Color(0xFF867484))
          .fillMaxWidth()
          .padding(4.dp)
          .align(CenterHorizontally),
      )
      if (state.showPlayers) {
        WhitePlayerCard(
          state, onUserAction,
          modifier = Modifier
            .weight(.5f)
            .fillMaxWidth()
        )
      }
      planner?.let {
        ConditionalMovesTree(
          planner = it,
          boardHeight = state.gameHeight,
          onCurrentPositionSelected = { onUserAction(ConditionalCurrentPositionSelected) },
          onMoveSelected = { path -> onUserAction(ConditionalMoveSelected(path)) },
          onUnfold = { path -> onUserAction(ConditionalMovesUnfolded(path)) },
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        )
      }
      BottomBar(
        buttons = state.buttons,
        bottomText = state.bottomText.resolveOrNull(),
        onButtonPressed = { onUserAction(BottomButtonPressed(it as Button)) },
      )
    } else {
      Row {
        Column(
          Modifier
            .width(0.dp)
            .weight(1f)
        ) {
          Header(
            title = state.title.resolve(),
            opponentRequestedUndo = state.opponentRequestedUndo,
            onBack = onHeaderBack,
            onUserAction = onUserAction
          )
          ExtraStatusField(
            text = extraStatusText(state.blackExtraStatus.takeIf { planner == null }, state.timerDetails?.blackStartTimer),
            modifier = Modifier
              .background(Color(0xFF867484))
              .fillMaxWidth()
              .padding(4.dp)
              .align(CenterHorizontally),
          )
          if (state.showPlayers) {
            BlackPlayerCard(
              state, onUserAction,
              modifier = Modifier
                .weight(.5f)
                .fillMaxWidth()
            )
            WhitePlayerCard(
              state, onUserAction,
              modifier = Modifier
                .weight(.5f)
                .fillMaxWidth()
            )
          }
          ExtraStatusField(
            text = extraStatusText(state.whiteExtraStatus.takeIf { planner == null }, state.timerDetails?.whiteStartTimer),
            modifier = Modifier
              .background(Color(0xFF867484))
              .fillMaxWidth()
              .padding(4.dp)
              .align(CenterHorizontally),
          )
          planner?.let {
            ConditionalMovesPrompt(it)
            ConditionalMovesTree(
              planner = it,
              boardHeight = state.gameHeight,
              onCurrentPositionSelected = { onUserAction(ConditionalCurrentPositionSelected) },
              onMoveSelected = { path -> onUserAction(ConditionalMoveSelected(path)) },
              onUnfold = { path -> onUserAction(ConditionalMovesUnfolded(path)) },
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
            )
          }
          BottomBar(
            buttons = state.buttons,
            bottomText = state.bottomText.resolveOrNull(),
            onButtonPressed = { onUserAction(BottomButtonPressed(it as Button)) },
          )
        }
        Board(
          state = state,
          onUserAction = onUserAction,
          modifier = Modifier
            .widthIn(0.dp, screenSize().width * .6f)
            .align(CenterVertically)
        )
      }
    }
  }
  if (state.chatDialogShowing) {
    ChatDialog(
      messages = state.messages,
      onDialogDismiss = { onUserAction(ChatDialogDismiss) },
      onSendMessage = { onUserAction(ChatSend(it)) }
    )
  }
  if (state.retryMoveDialogShowing) {
    RetryMoveDialog(onUserAction)
  }
  AnimatedVisibility(state.gameInfoDialogShowing, enter = fadeIn(), exit = fadeOut()) {
    GameInfoDialog(state, onUserAction)
  }
  if (state.koMoveDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(KOMoveDialogDismiss) },
      confirmButton = {
        TextButton(onClick = { onUserAction(KOMoveDialogDismiss) }) {
          Text(stringResource(Res.string.ok))
        }
      },
      text = { Text(stringResource(Res.string.ko_explanation)) },
      title = {
        Text(
          text = stringResource(Res.string.illegal_ko_move),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  if (state.opponentRequestedUndoDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(OpponentUndoRequestRejected) },
      dismissButton = {
        TextButton(onClick = { onUserAction(OpponentUndoRequestRejected) }) {
          Text(stringResource(Res.string.game_opponent_undo_dialog_ignore))
        }
      },
      confirmButton = {
        TextButton(onClick = { onUserAction(OpponentUndoRequestAccepted) }) {
          Text(stringResource(Res.string.game_opponent_undo_dialog_accept))
        }
      },
      text = { Text(stringResource(Res.string.game_opponent_undo_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.game_opponent_undo_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  if (state.requestUndoDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(UserUndoDialogDismiss) },
      dismissButton = {
        TextButton(onClick = { onUserAction(UserUndoDialogDismiss) }) {
          Text(stringResource(Res.string.game_dialog_cancel))
        }
      },
      confirmButton = {
        TextButton(onClick = { onUserAction(UserUndoDialogConfirm) }) {
          Text(stringResource(Res.string.game_request_undo_dialog_confirm))
        }
      },
      text = { Text(stringResource(Res.string.game_request_undo_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.game_request_undo_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  if (state.passDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(PassDialogDismiss) },
      dismissButton = {
        TextButton(onClick = { onUserAction(PassDialogDismiss) }) {
          Text(stringResource(Res.string.game_dialog_cancel))
        }
      },
      confirmButton = {
        TextButton(onClick = { onUserAction(PassDialogConfirm) }) {
          Text(stringResource(Res.string.game_pass_dialog_confirm))
        }
      },
      text = { Text(stringResource(Res.string.game_pass_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.game_confirm_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  if (state.resignDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(ResignDialogDismiss) },
      dismissButton = {
        TextButton(onClick = { onUserAction(ResignDialogDismiss) }) {
          Text(stringResource(Res.string.game_dialog_cancel))
        }
      },
      confirmButton = {
        TextButton(onClick = { onUserAction(ResignDialogConfirm) }) {
          Text(stringResource(Res.string.game_resign_dialog_confirm))
        }
      },
      text = { Text(stringResource(Res.string.game_resign_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.game_confirm_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  if (state.cancelDialogShowing) {
    AlertDialog(
      onDismissRequest = { onUserAction(CancelDialogDismiss) },
      dismissButton = {
        TextButton(onClick = { onUserAction(CancelDialogDismiss) }) {
          Text(stringResource(Res.string.game_cancel_dialog_dismiss))
        }
      },
      confirmButton = {
        TextButton(onClick = { onUserAction(CancelDialogConfirm) }) {
          Text(stringResource(Res.string.game_cancel_dialog_confirm))
        }
      },
      text = { Text(stringResource(Res.string.game_cancel_dialog_message)) },
      title = {
        Text(
          text = stringResource(Res.string.game_confirm_dialog_title),
          style = MaterialTheme.typography.titleLarge
        )
      },
    )
  }
  planner?.replyChange?.let { change ->
    val currentReply = moveLabel(change.from, state.gameHeight)
    ConditionalMovesDialog(
      title = stringResource(
        if (planner.isBeforeOwnMove) Res.string.game_conditional_change_own_move_dialog_title
        else Res.string.game_conditional_change_reply_dialog_title
      ),
      message = stringResource(
        Res.string.game_conditional_change_reply_dialog_message,
        currentReply,
        moveLabel(change.to, state.gameHeight)
      ),
      confirm = stringResource(Res.string.game_conditional_change_reply_dialog_confirm),
      onConfirm = { onUserAction(ReplyChangeDialogConfirm) },
      dismiss = stringResource(Res.string.game_conditional_change_reply_dialog_dismiss, currentReply),
      onDismiss = { onUserAction(ReplyChangeDialogDismiss) },
    )
  }
  planner?.shownMoves?.lastOrNull()?.takeIf { planner.confirmingRemoval }?.let {
    val move = moveLabel(it, state.gameHeight)
    ConditionalMovesDialog(
      title = stringResource(Res.string.game_conditional_remove_dialog_title, move),
      message = if (planner.linesAffectedByRemoval > 1) {
        stringResource(
          Res.string.game_conditional_remove_dialog_message_shared,
          planner.linesAffectedByRemoval
        )
      } else {
        stringResource(Res.string.game_conditional_remove_dialog_message)
      },
      confirm = stringResource(Res.string.game_conditional_remove_dialog_confirm),
      onConfirm = { onUserAction(RemovalDialogConfirm) },
      dismiss = stringResource(Res.string.game_conditional_change_reply_dialog_dismiss, move),
      onDismiss = { onUserAction(RemovalDialogDismiss) },
    )
  }
  if (planner?.confirmingDiscard == true) {
    ConditionalMovesDialog(
      title = stringResource(Res.string.game_conditional_discard_dialog_title),
      message = stringResource(
        if (planner.startsWithOwnMove) Res.string.game_conditional_discard_dialog_message_own_move
        else Res.string.game_conditional_discard_dialog_message
      ),
      confirm = stringResource(Res.string.game_conditional_discard_dialog_confirm),
      onConfirm = { onUserAction(DiscardChangesDialogConfirm) },
      dismiss = stringResource(Res.string.game_conditional_discard_dialog_dismiss),
      onDismiss = { onUserAction(DiscardChangesDialogDismiss) },
    )
  }
  if (planner?.saveFailed == true) {
    ConditionalMovesDialog(
      title = stringResource(Res.string.game_conditional_save_failed_dialog_title),
      message = stringResource(Res.string.game_conditional_save_failed_dialog_message),
      confirm = stringResource(Res.string.ok),
      onConfirm = { onUserAction(SaveFailedDialogDismiss) },
      onDismiss = { onUserAction(SaveFailedDialogDismiss) },
    )
  }
  state.plannerClosedByMove?.let { move ->
    ConditionalMovesDialog(
      title = stringResource(Res.string.game_conditional_closed_dialog_title),
      message = stringResource(
        Res.string.game_conditional_closed_dialog_message,
        moveLabel(move, state.gameHeight)
      ),
      confirm = stringResource(Res.string.ok),
      onConfirm = { onUserAction(PlannerClosedDialogDismiss) },
      onDismiss = { onUserAction(PlannerClosedDialogDismiss) },
    )
  }
  state.gameOverDialogShowing?.let { dialog ->
    GameOverDialog(onUserAction, dialog)
  }
  state.playerDetailsDialogShowing?.let {
    PlayerDetailsDialog(
      { onUserAction(PlayerDetailsDialogDismissed) },
      it,
      state.playerStats,
      state.versusStats,
      state.versusStatsHidden
    )
  }
}

@Composable
private fun ConditionalMovesDialog(
  title: String,
  message: String,
  confirm: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  dismiss: String? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    dismissButton = dismiss?.let {
      { TextButton(onClick = onDismiss) { Text(it) } }
    },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
    text = { Text(message) },
    title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
  )
}

@Composable
private fun extraStatusText(status: TextResource?, startTimer: Long?): String? =
  status.resolveOrNull()
    ?: startTimer?.let { stringResource(Res.string.game_status_first_move_timer, clockText(it)) }

@Composable
private fun BlackPlayerCard(
  state: GameState,
  onUserAction: ((UserAction) -> Unit),
  modifier: Modifier = Modifier
) {
  PlayerCard(
    player = state.blackPlayer,
    timerMain = state.timerDetails?.blackClock?.let { clockText(it.timeLeft) } ?: "",
    timerExtra = state.timerDetails?.blackClock?.period?.let { clockPeriodText(it) } ?: "",
    timerPercent = state.timerDetails?.blackPercentage ?: 0,
    timerFaded = state.timerDetails?.blackFaded ?: true,
    timerShown = state.showTimers,
    onUserClicked = { onUserAction(BlackPlayerClicked) },
    onGameDetailsClicked = { onUserAction(GameInfoClick) },
    modifier = modifier
  )
}

@Composable
private fun WhitePlayerCard(
  state: GameState,
  onUserAction: ((UserAction) -> Unit),
  modifier: Modifier = Modifier
) {
  PlayerCard(
    player = state.whitePlayer,
    timerMain = state.timerDetails?.whiteClock?.let { clockText(it.timeLeft) } ?: "",
    timerExtra = state.timerDetails?.whiteClock?.period?.let { clockPeriodText(it) } ?: "",
    timerPercent = state.timerDetails?.whitePercentage ?: 0,
    timerFaded = state.timerDetails?.whiteFaded ?: true,
    timerShown = state.showTimers,
    onUserClicked = { onUserAction(WhitePlayerClicked) },
    onGameDetailsClicked = { onUserAction(GameInfoClick) },
    modifier = modifier
  )
}

@Composable
private fun Board(
  state: GameState,
  onUserAction: ((UserAction) -> Unit),
  modifier: Modifier = Modifier
) {
  Board(
    boardWidth = state.gameWidth,
    boardHeight = state.gameHeight,
    position = state.position,
    interactive = state.boardInteractive,
    drawTerritory = state.drawTerritory,
    drawLastMove = state.showLastMove,
    drawCoordinates = state.planner != null || LocalThemeSettings.current.showCoordinates,
    lastMoveMarker = state.lastMoveMarker,
    fadeOutRemovedStones = state.fadeOutRemovedStones,
    candidateMove = state.candidateMove,
    candidateMoveType = state.position?.nextToMove,
    onTapMove = { onUserAction(BoardCellDragged(it)) },
    onTapUp = { onUserAction(BoardCellTapUp(it)) },
    modifier = modifier
      .shadow(1.dp, MaterialTheme.shapes.medium)
      .clip(MaterialTheme.shapes.medium)
  )
}

@Composable
private fun GameInfoDialog(state: GameState, onUserAction: (UserAction) -> Unit) {
  BackHandler { onUserAction(GameInfoDismiss) }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0x88000000))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
      ) { onUserAction(GameInfoDismiss) }
      .systemBarsPadding()
  ) {
    Column(
      horizontalAlignment = CenterHorizontally,
      modifier = Modifier
        .padding(vertical = 80.dp)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null
        ) { }
        .fillMaxWidth(.9f)
        .fillMaxHeight()
        .align(Alignment.Center)
        .shadow(4.dp)
        .background(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(10.dp)
        )
        .padding(16.dp)
    ) {
      Spacer(modifier = Modifier.height(100.dp))
      Text(
        text = stringResource(if (state.ranked) Res.string.game_info_ranked else Res.string.game_info_unranked),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      val versusSeparator = stringResource(Res.string.game_info_versus_separator)
      Text(
        text = buildAnnotatedString {
          pushStyle(SpanStyle(fontWeight = Bold))
          append(state.blackPlayer?.name ?: "?")
          pop()
          append("      $versusSeparator      ")
          pushStyle(SpanStyle(fontWeight = Bold))
          append(state.whitePlayer?.name ?: "?")
          pop()
        },
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(Res.string.game_info_score),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
      )
      ScoreRow(
        state.blackScore.komi?.toString(),
        state.whiteScore.komi?.toString(),
        Res.string.game_info_score_komi
      )
      ScoreRow(
        state.blackScore.handicap?.toString(),
        state.whiteScore.handicap?.toString(),
        Res.string.game_info_score_handicap
      )
      ScoreRow(
        state.blackScore.prisoners?.toString(),
        state.whiteScore.prisoners?.toString(),
        Res.string.game_info_score_prisoners
      )
      ScoreRow(
        state.blackScore.stones?.toString(),
        state.whiteScore.stones?.toString(),
        Res.string.game_info_score_stones
      )
      ScoreRow(
        state.blackScore.territory?.toString(),
        state.whiteScore.territory?.toString(),
        Res.string.game_info_score_territory
      )
      ScoreRow(
        state.blackScore.total?.toInt()?.toString(),
        state.whiteScore.total?.toString(),
        Res.string.game_info_score_total
      )
      Text(
        text = stringResource(Res.string.game_info_time),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
      )
      Row {
        Text(
          text = state.timeControl?.let { timeControlDescription(it) } ?: "",
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .width(0.dp)
            .weight(1f),
        )
      }
    }
    Board(
      boardWidth = state.gameWidth,
      boardHeight = state.gameHeight,
      position = state.position,
      interactive = false,
      drawTerritory = false,
      drawLastMove = false,
      drawCoordinates = false,
      fadeOutRemovedStones = false,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 29.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.colorScheme.surface)
        .padding(4.dp)
        .size(124.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null
        ) { }
    )
  }
}

@Composable
private fun ScoreRow(whiteScore: String?, blackScore: String?, title: StringResource) {
  if (whiteScore != null || blackScore != null) {
    Row {
      Text(
        text = whiteScore ?: "",
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
          .width(0.dp)
          .weight(1f),
      )
      Text(
        text = stringResource(title),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
          .width(0.dp)
          .weight(1f),
      )
      Text(
        text = blackScore ?: "",
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
          .width(0.dp)
          .weight(1f),
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
fun GameInfoPreview() {
  OnlineGoPreviewTheme {
    GameInfoDialog(GameState.DEFAULT, {})
  }
}

@Composable
private fun GameOverDialog(
  onUserAction: (UserAction) -> Unit,
  dialog: GameOverDialogDetails
) {
  Dialog(onDismissRequest = { onUserAction(GameOverDialogDismiss) }) {
    Column(
      horizontalAlignment = CenterHorizontally,
      modifier = Modifier
        .shadow(4.dp)
        .background(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(10.dp)
        )
        .padding(16.dp)
    ) {
      val text = when {
        dialog.gameCancelled -> stringResource(Res.string.game_over_cancelled)
        dialog.playerWon -> stringResource(Res.string.game_over_won)
        else -> stringResource(Res.string.game_over_lost)
      }
      val icon = when {
        dialog.gameCancelled -> Rounded.Cancel
        dialog.playerWon -> Rounded.ThumbUp
        else -> Rounded.ThumbDown
      }
      Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Image(
        painter = rememberVectorPainter(image = icon),
        contentDescription = "",
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
        modifier = Modifier
          .padding(vertical = 24.dp)
          .size(128.dp)
      )
      Text(
        text = dialog.detailsText(),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(28.dp))
      FilledTonalButton(
        onClick = { onUserAction(GameOverDialogAnalyze) },
      ) {
        Text(
          text = stringResource(Res.string.game_over_view_board),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
      TextButton(
        colors = ButtonDefaults.textButtonColors(
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = { onUserAction(GameOverDialogNextGame) },
      ) {
        Text(
          text = stringResource(Res.string.game_over_next_game),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
      TextButton(
        colors = ButtonDefaults.textButtonColors(
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = { onUserAction(GameOverDialogQuickReplay) },
      ) {
        Text(
          text = stringResource(Res.string.game_over_quick_replay),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

/** The sentence describing how the game ended, followed by the rating change when there is one. */
@Composable
private fun GameOverDialogDetails.detailsText(): AnnotatedString {
  val outcomeText = outcome.text()
  val ratingText = ratingChange?.text()
  return if (ratingText == null) outcomeText else outcomeText + AnnotatedString("\n") + ratingText
}

@Composable
private fun GameOutcome.text(): AnnotatedString = when (this) {
  is GameOutcome.Resignation -> emphasisedText(Res.string.game_over_resignation, loser, moveNo)
  is GameOutcome.Points -> emphasisedText(Res.string.game_over_points, winner, points)
  is GameOutcome.Timeout -> emphasisedText(Res.string.game_over_timeout, loser)
  is GameOutcome.Cancellation -> emphasisedText(Res.string.game_over_cancellation, loser)
  is GameOutcome.Disconnection -> emphasisedText(Res.string.game_over_disconnection, loser)
  is GameOutcome.Unknown -> AnnotatedString(
    stringResource(Res.string.game_over_unknown_result, outcome)
  )
}

@Composable
private fun RatingChange.text(): AnnotatedString = when (this) {
  RatingChange.BeingUpdated -> AnnotatedString(stringResource(Res.string.game_over_rating_updating))
  is RatingChange.NewRating -> {
    val newRating = emphasisedText(Res.string.game_over_rating_now, rank, rating)
    val change = difference?.let {
      styledText(Res.string.game_over_rating_change, it, SpanStyle(fontStyle = FontStyle.Italic))
    }
    if (change == null) newRating else newRating + AnnotatedString(" ") + change
  }
}

/** Formats [resId] and renders [emphasised] - which is always its first argument - in bold. */
@Composable
private fun emphasisedText(
  resId: StringResource,
  emphasised: String,
  vararg args: Any,
): AnnotatedString = styledText(resId, emphasised, SpanStyle(fontWeight = Bold), *args)

/**
 * Formats [resId] with [styled] as its first argument and the remaining [args] after it, applying
 * [style] to the part of the result that [styled] ended up in. Formatting first and styling after
 * keeps translations free to move the placeholder around.
 */
@Composable
private fun styledText(
  resId: StringResource,
  styled: String,
  style: SpanStyle,
  vararg args: Any,
): AnnotatedString {
  val text = stringResource(resId, styled, *args)
  return buildAnnotatedString {
    append(text)
    val start = text.indexOf(styled)
    if (start >= 0) {
      addStyle(style, start, start + styled.length)
    }
  }
}

@Composable
private fun RetryMoveDialog(onUserAction: (UserAction) -> Unit) {
  Dialog(onDismissRequest = { onUserAction(RetryDialogDismiss) }) {
    Column(
      horizontalAlignment = CenterHorizontally,
      modifier = Modifier
        .shadow(4.dp)
        .background(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(10.dp)
        )
        .padding(16.dp)
    ) {
      Text(
        text = stringResource(Res.string.game_retry_dialog_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(Res.string.game_retry_dialog_message),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(vertical = 36.dp)
      )
      TextButton(
        colors = ButtonDefaults.textButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = ButtonDefaults.buttonElevation(
          defaultElevation = 8.dp,
          pressedElevation = 4.dp,
        ),
        onClick = { onUserAction(RetryDialogRetry) },
      ) {
        Text(
          text = stringResource(Res.string.game_retry_dialog_confirm),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
      TextButton(
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        onClick = { onUserAction(RetryDialogDismiss) },
      ) {
        Text(
          text = stringResource(Res.string.game_dialog_cancel),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
private fun Header(
  title: String,
  opponentRequestedUndo: Boolean,
  onBack: () -> Unit,
  onUserAction: (UserAction) -> Unit
) {
  val openInBrowserLabel = stringResource(Res.string.game_menu_open_in_browser)
  val downloadSGFLabel = stringResource(Res.string.game_menu_download_sgf)
  val acceptUndoLabel = stringResource(Res.string.game_menu_accept_undo)
  val items = remember(
    opponentRequestedUndo,
    openInBrowserLabel,
    downloadSGFLabel,
    acceptUndoLabel
  ) {
    val items = mutableListOf(
      MoreMenuItem(openInBrowserLabel, Rounded.OpenInBrowser) { onUserAction(OpenInBrowser) },
      MoreMenuItem(downloadSGFLabel, Rounded.Download) { onUserAction(DownloadSGF) },
    )
    if (opponentRequestedUndo) {
      items.add(MoreMenuItem(acceptUndoLabel, Icons.AutoMirrored.Rounded.Undo) {
        onUserAction(
          OpponentUndoRequestAccepted
        )
      })
    }
    items
  }
  TitleBar(
    title = title,
    titleIcon = Outlined.Info,
    onTitleClicked = { onUserAction(GameInfoClick) },
    onBack = onBack,
    moreMenuItems = items,
  )
}

@Preview(showBackground = true)
@Composable
private fun Preview() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        buttons = listOf(Analyze(), Pass, Resign, Chat(), NextGame()),
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
      ),
      {}, {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun Preview1() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        requestUndoDialogShowing = false,
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        buttons = listOf(ConfirmMove, DiscardMove),
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
      ),
      {}, {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun Preview2() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
        bottomText = TextResource(Res.string.game_submitting_move),
      ),
      {}, {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun Preview3() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
        bottomText = TextResource(Res.string.game_submitting_move),
        retryMoveDialogShowing = true,
      ),
      {}, {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun Preview4() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        buttons = listOf(ExitAnalysis, Estimate, Previous, Next),
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
        showPlayers = false,
        showAnalysisPanel = true,
      ),
      {}, {},
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun Preview5() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState.DEFAULT.copy(
        position = Position(
          19,
          19,
          whiteStones = setOf(Cell(3, 3)),
          blackStones = setOf(Cell(15, 15))
        ),
        loading = false,
        buttons = listOf(ExitAnalysis, Estimate, Previous, Next),
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = PlayerData(
          name = "MrAlex-test",
          details = textResource(Res.string.game_player_points, "+ 5.5"),
          rank = "13k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.WHITE,
        ),
        blackPlayer = PlayerData(
          name = "MrAlex",
          details = null,
          rank = "9k",
          flagCode = "\uD83C\uDDEC\uD83C\uDDE7",
          iconURL = "https://secure.gravatar.com/avatar/d740835c39d6dd7c60977b244ac821db?s=64&d=retro",
          color = StoneType.BLACK,
        ),
        timerDetails = TimerDetails(
          whiteClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          whitePercentage = 80,
          whiteFaded = true,
          blackClock = PlayerClock(266_000, ClockPeriod.ByoYomi(3, 60_000)),
          blackPercentage = 15,
          blackFaded = false,
          whiteStartTimer = null,
          blackStartTimer = null,
          timeLeft = 1000,
        ),
        showPlayers = false,
        showAnalysisPanel = true,
        gameOverDialogShowing = GameOverDialogDetails(
          gameCancelled = false,
          playerWon = false,
          outcome = GameOutcome.Resignation(loser = "MrAlex", moveNo = 132),
          ratingChange = null,
        ),
      ),
      {}, {},
    )
  }
}

@Composable
@Preview
private fun PreviewLoading() {
  OnlineGoPreviewTheme {
    GameContent(
      state = GameState(
        loading = true,
        buttons = emptyList(),
        title = textResource(Res.string.game_title_black_to_move, 132, "Chinese"),
        whitePlayer = null,
        blackPlayer = null,
        position = null,
        gameWidth = 19,
        gameHeight = 19,
        candidateMove = null,
        boardInteractive = false,
        drawTerritory = false,
        fadeOutRemovedStones = false,
        showLastMove = false,
        lastMoveMarker = "#",
        whiteScore = Score(),
        blackScore = Score(),
        whiteExtraStatus = null,
        blackExtraStatus = null,
        timerDetails = null,
        timeControl = null,
        ranked = false,
        bottomText = TextResource(Res.string.loading),
        retryMoveDialogShowing = false,
        koMoveDialogShowing = false,
        showPlayers = true,
        showTimers = false,
        showAnalysisPanel = false,
        passDialogShowing = false,
        resignDialogShowing = false,
        cancelDialogShowing = false,
        messages = emptyMap(),
        chatDialogShowing = false,
        gameOverDialogShowing = null,
        gameInfoDialogShowing = false,
        playerDetailsDialogShowing = null,
        opponentRequestedUndo = false,
        opponentRequestedUndoDialogShowing = false,
        requestUndoDialogShowing = false,
        playerStats = RepoResult.Loading(),
        versusStats = RepoResult.Loading(),
        versusStatsHidden = true,
        shouldShowReviewPrompt = false,
      ),
      {}, {},
    )
  }
}

@Composable
private fun ConditionalPlannerPreviewContent() {
  val lines = listOf("ci hc hd id", "pn dj ci di cj ck dk el fk")
    .map { line -> line.split(" ").map { Util.getCoordinatesFromSGF(it) } }
  val tree = lines.fold(ConditionalMoveTree.EMPTY) { tree, line ->
    line.indices.fold(tree) { acc, i -> acc.play(line.take(i), line[i]) }
  }
  GameContent(
    state = GameState.DEFAULT.copy(
      requestUndoDialogShowing = false,
      position = Position(
        19,
        19,
        whiteStones = setOf(Cell(3, 3), Cell(7, 2)),
        blackStones = setOf(Cell(15, 15), Cell(2, 8)),
        variation = lines.first().take(2),
      ),
      loading = false,
      showPlayers = false,
      showLastMove = false,
      buttons = listOf(DiscardChanges, Remove("H17"), Previous, Next, SavePlan()),
      title = textResource(Res.string.game_conditional_title),
      planner = ConditionalPlanner(
        rootMoveNumber = 44,
        opponentColor = StoneType.BLACK,
        saved = ConditionalMoveTree.EMPTY,
        draft = tree,
        path = lines.first().take(2),
        foldedMoves = tree.movesToFold(),
      ),
    ),
    {}, {},
  )
}

@Preview(showBackground = true)
@Composable
private fun PreviewPlanner() {
  OnlineGoPreviewTheme { ConditionalPlannerPreviewContent() }
}

@Preview(showBackground = true)
@Composable
private fun PreviewPlannerDark() {
  OnlineGoPreviewTheme(darkTheme = true) { ConditionalPlannerPreviewContent() }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 380)
@Composable
private fun PreviewPlannerLandscape() {
  OnlineGoPreviewTheme { ConditionalPlannerPreviewContent() }
}
