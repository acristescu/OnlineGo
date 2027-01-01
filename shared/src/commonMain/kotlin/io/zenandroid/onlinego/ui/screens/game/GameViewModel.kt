package io.zenandroid.onlinego.ui.screens.game

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NextPlan
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.molecule.RecompositionMode.Immediate
import app.cash.molecule.launchMolecule
import co.touchlab.kermit.Logger
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.ConditionalPlan
import io.zenandroid.onlinego.data.model.MoveTimes
import io.zenandroid.onlinego.data.model.withWatchedMove
import io.zenandroid.onlinego.data.model.Mark
import io.zenandroid.onlinego.data.model.Position
import io.zenandroid.onlinego.data.model.StoneType
import io.zenandroid.onlinego.data.model.Variation
import io.zenandroid.onlinego.data.model.local.Game
import io.zenandroid.onlinego.data.model.local.Message
import io.zenandroid.onlinego.data.model.local.Player
import io.zenandroid.onlinego.data.model.local.Score
import io.zenandroid.onlinego.data.model.local.UserStats
import io.zenandroid.onlinego.data.model.local.isPaused
import io.zenandroid.onlinego.data.model.ogs.Phase
import io.zenandroid.onlinego.data.model.ogs.VersusStats
import io.zenandroid.onlinego.data.ogs.GameConnection
import io.zenandroid.onlinego.data.ogs.OGSWebSocketService
import io.zenandroid.onlinego.data.ogs.OGS_ENVIRONMENT
import io.zenandroid.onlinego.data.ogs.TimeControl
import io.zenandroid.onlinego.data.repositories.ActiveGamesRepository
import io.zenandroid.onlinego.data.repositories.ChatRepository
import io.zenandroid.onlinego.data.repositories.ClockDriftRepository
import io.zenandroid.onlinego.data.repositories.LoginStatus
import io.zenandroid.onlinego.data.repositories.SettingsRepository
import io.zenandroid.onlinego.data.repositories.UserSessionRepository
import io.zenandroid.onlinego.gamelogic.RulesManager
import io.zenandroid.onlinego.gamelogic.RulesManager.isPass
import io.zenandroid.onlinego.gamelogic.Util
import io.zenandroid.onlinego.gamelogic.ScoreEstimator
import io.zenandroid.onlinego.resources.Res
import io.zenandroid.onlinego.resources.game_button_accept
import io.zenandroid.onlinego.resources.game_button_analyze
import io.zenandroid.onlinego.resources.game_button_cancel_game
import io.zenandroid.onlinego.resources.game_button_chat
import io.zenandroid.onlinego.resources.game_button_conditional
import io.zenandroid.onlinego.resources.game_button_confirm_move
import io.zenandroid.onlinego.resources.game_button_play
import io.zenandroid.onlinego.resources.game_button_play_move
import io.zenandroid.onlinego.resources.game_button_remove
import io.zenandroid.onlinego.resources.game_conditional_remove_move
import io.zenandroid.onlinego.resources.game_button_discard_changes
import io.zenandroid.onlinego.resources.game_button_discard_move
import io.zenandroid.onlinego.resources.game_button_estimate
import io.zenandroid.onlinego.resources.game_button_exit_analysis
import io.zenandroid.onlinego.resources.game_button_next
import io.zenandroid.onlinego.resources.game_button_next_game
import io.zenandroid.onlinego.resources.game_button_pass
import io.zenandroid.onlinego.resources.game_button_previous
import io.zenandroid.onlinego.resources.game_button_reject
import io.zenandroid.onlinego.resources.game_button_resign
import io.zenandroid.onlinego.resources.game_button_return
import io.zenandroid.onlinego.resources.game_button_save
import io.zenandroid.onlinego.resources.game_button_undo
import io.zenandroid.onlinego.resources.game_conditional_saving
import io.zenandroid.onlinego.resources.game_conditional_title
import io.zenandroid.onlinego.resources.game_estimating
import io.zenandroid.onlinego.resources.game_player_points
import io.zenandroid.onlinego.resources.game_status_accepted
import io.zenandroid.onlinego.resources.game_status_cancelled_game
import io.zenandroid.onlinego.resources.game_status_conditional_moves_played
import io.zenandroid.onlinego.resources.game_status_player_passed
import io.zenandroid.onlinego.resources.game_status_requested_undo
import io.zenandroid.onlinego.resources.game_status_resigned
import io.zenandroid.onlinego.resources.game_status_timed_out
import io.zenandroid.onlinego.resources.game_submitting_move
import io.zenandroid.onlinego.resources.game_submitting_move_attempt
import io.zenandroid.onlinego.resources.game_title_black_to_move
import io.zenandroid.onlinego.resources.game_title_white_to_move
import io.zenandroid.onlinego.resources.loading
import io.zenandroid.onlinego.ui.composables.BottomBarButton
import io.zenandroid.onlinego.ui.composables.TextResource
import io.zenandroid.onlinego.ui.composables.textResource
import io.zenandroid.onlinego.ui.screens.game.Button.AcceptStoneRemoval
import io.zenandroid.onlinego.ui.screens.game.Button.Analyze
import io.zenandroid.onlinego.ui.screens.game.Button.CancelGame
import io.zenandroid.onlinego.ui.screens.game.Button.Chat
import io.zenandroid.onlinego.ui.screens.game.Button.Conditional
import io.zenandroid.onlinego.ui.screens.game.Button.ConfirmMove
import io.zenandroid.onlinego.ui.screens.game.Button.Remove
import io.zenandroid.onlinego.ui.screens.game.Button.DiscardChanges
import io.zenandroid.onlinego.ui.screens.game.Button.DiscardMove
import io.zenandroid.onlinego.ui.screens.game.Button.Estimate
import io.zenandroid.onlinego.ui.screens.game.Button.EstimateDisabled
import io.zenandroid.onlinego.ui.screens.game.Button.ExitAnalysis
import io.zenandroid.onlinego.ui.screens.game.Button.ExitEstimate
import io.zenandroid.onlinego.ui.screens.game.Button.Next
import io.zenandroid.onlinego.ui.screens.game.Button.NextDisabled
import io.zenandroid.onlinego.ui.screens.game.Button.NextGame
import io.zenandroid.onlinego.ui.screens.game.Button.Pass
import io.zenandroid.onlinego.ui.screens.game.Button.Previous
import io.zenandroid.onlinego.ui.screens.game.Button.PreviousDisabled
import io.zenandroid.onlinego.ui.screens.game.Button.RejectStoneRemoval
import io.zenandroid.onlinego.ui.screens.game.Button.Resign
import io.zenandroid.onlinego.ui.screens.game.Button.PlayAndSavePlan
import io.zenandroid.onlinego.ui.screens.game.ConditionalPlanner.GameUpdate
import io.zenandroid.onlinego.ui.screens.game.Button.SavePlan
import io.zenandroid.onlinego.ui.screens.game.Button.Undo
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
import io.zenandroid.onlinego.usecases.GetUserStatsUseCase
import io.zenandroid.onlinego.usecases.RepoResult
import io.zenandroid.onlinego.usecases.RepoResult.Loading
import io.zenandroid.onlinego.utils.GameNotificationCanceller
import io.zenandroid.onlinego.utils.PlayerClock
import io.zenandroid.onlinego.utils.computeTimeLeft
import io.zenandroid.onlinego.utils.convertCountryCodeToEmojiFlag
import io.zenandroid.onlinego.utils.egfToRank
import io.zenandroid.onlinego.utils.formatRank
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.StringResource
import kotlin.math.roundToInt

private const val MAX_ATTEMPTS = 3
private const val DELAY_BETWEEN_ATTEMPTS = 5000L
private const val SAVE_PLAN_TIMEOUT = 10_000L
private const val SERVER_REPLY_WINDOW = 1_500L
private const val SPEED_CORRESPONDENCE = "correspondence"

private const val OUTCOME_RESIGNATION = "Resignation"
private const val OUTCOME_TIMEOUT = "Timeout"
private const val OUTCOME_CANCELLATION = "Cancellation"
private const val OUTCOME_DISCONNECTION = "Disconnection"
private const val OUTCOME_POINTS_SUFFIX = "points"

class GameViewModel(
  private val activeGamesRepository: ActiveGamesRepository,
  private val userSessionRepository: UserSessionRepository,
  private val clockDriftRepository: ClockDriftRepository,
  private val socketService: OGSWebSocketService,
  private val chatRepository: ChatRepository,
  private val settingsRepository: SettingsRepository,
  private val getUserStatsUseCase: GetUserStatsUseCase,
  private val appCoroutineScope: CoroutineScope,
  private val gameNotificationCanceller: GameNotificationCanceller,
  savedStateHandle: SavedStateHandle
) : ViewModel() {

  private var loading by mutableStateOf(true)
  private lateinit var currentGamePosition: MutableState<Position>
  private var estimatePosition by mutableStateOf<Position?>(null)
  private var analysisPosition by mutableStateOf<Position?>(null)
  private var candidateMove by mutableStateOf<Cell?>(null)
  private lateinit var gameConnection: GameConnection
  private var gameState by mutableStateOf<Game?>(null)
  private var timer by mutableStateOf(
    TimerDetails(null, null, 0, 0, false, false, null, null, 1000000)
  )
  private var pendingMove by mutableStateOf<PendingMove?>(null)
  private var retrySendMoveDialogShowing by mutableStateOf(false)
  private var koMoveDialogShowing by mutableStateOf(false)
  private var analyzeMode by mutableStateOf(false)
  private var estimateMode by mutableStateOf(false)
  private var analysisShownMoveNumber by mutableStateOf(0)
  private var passDialogShowing by mutableStateOf(false)
  private var resignDialogShowing by mutableStateOf(false)
  private var cancelDialogShowing by mutableStateOf(false)
  private var userUndoDialogShowing by mutableStateOf(false)
  private var gameFinished by mutableStateOf<Boolean?>(null)
  private var gameOverDetails by mutableStateOf<GameOverDialogDetails?>(null)
  private var gameOverDialogShowing by mutableStateOf(false)
  private var chatDialogShowing by mutableStateOf(false)
  private var shouldShowReviewPrompt by mutableStateOf(false)
  private var currentVariation by mutableStateOf<Variation?>(null)
  private var unreadMessagesCount by mutableStateOf(0)
  private var gameInfoDialogShowing by mutableStateOf(false)
  private var playerDetailsDialogShowing by mutableStateOf<Player?>(null)
  private var dismissedUndoDialogAtMove by mutableStateOf<Int?>(null)
  private var whitePlayerStats by mutableStateOf<RepoResult<UserStats>>(Loading())
  private var blackPlayerStats by mutableStateOf<RepoResult<UserStats>>(Loading())
  private var whitePlayerVersusStats by mutableStateOf<RepoResult<VersusStats>>(Loading())
  private var blackPlayerVersusStats by mutableStateOf<RepoResult<VersusStats>>(Loading())

  private var conditionalPlan by mutableStateOf(ConditionalPlan())
  private var planner by mutableStateOf<ConditionalPlanner?>(null)
  private var plannerPosition by mutableStateOf<Position?>(null)
  private var moveTimes by mutableStateOf(MoveTimes())
  private var watchedAutomaticMoves by mutableStateOf<Set<Int>?>(null)
  private var boardOpenSince: Long? = null
  private var plannerClosedByMove by mutableStateOf<Cell?>(null)

  private var isInBackground = false

  private var timerJob: Job? = null

  lateinit var state: StateFlow<GameState>
  private val _events = MutableSharedFlow<Event?>(
    extraBufferCapacity = 1,
    onBufferOverflow = BufferOverflow.DROP_OLDEST,
  )
  val events = _events.asSharedFlow()

  init {
    initialize(
      gameId = savedStateHandle["gameId"] ?: error("Missing argument: gameId"),
      gameWidth = savedStateHandle["gameWidth"] ?: 19,
      gameHeight = savedStateHandle["gameHeight"] ?: 19
    )
  }

  fun initialize(gameId: Long, gameWidth: Int, gameHeight: Int) {
    val gameFlow = activeGamesRepository.monitorGame(gameId).distinctUntilChanged()
    currentGamePosition = mutableStateOf(Position(gameWidth, gameHeight))

    viewModelScope.launch(Dispatchers.IO) {
      socketService.resendAuth()
      gameConnection = socketService.connectToGame(gameId, true)
      watchForAutomaticMoves(gameId)
      gameConnection.conditionalPlan.collect { conditionalPlan = it }
    }

    val messagesFlow = combine(
      chatRepository.monitorGameChat(gameId),
      userSessionRepository.loginStatus,
    ) { messages, loggedInStatus ->
      unreadMessagesCount = messages.count { !it.seen }
      messages.map {
        ChatMessage(
          fromUser = if (loggedInStatus is LoginStatus.LoggedIn) it.playerId == loggedInStatus.userId else false,
          message = it,
        )
      }.filter { it.fromUser || it.message.type == Message.Type.MAIN || gameFinished == true }
        .groupBy { it.message.moveNumber ?: 0 }
    }

    state = viewModelScope.launchMolecule(mode = Immediate) {
      val game by gameFlow.collectAsState(initial = null)
      val messages by messagesFlow.collectAsState(emptyMap())
      val soundEnabled by settingsRepository.soundFlow.collectAsState(false)
      val showRanks by settingsRepository.showRanksFlow.collectAsState(false)
      val myTurnGamesList by activeGamesRepository.myTurnGames.collectAsState(emptyList())
      val userId by userSessionRepository.loginStatus
        .map { if (it is LoginStatus.LoggedIn) it.userId else null }
        .collectAsState(null)

      LaunchedEffect(game?.moves) {
        if (!loading && !game?.moves.isNullOrEmpty() && soundEnabled) {
          _events.emit(Event.PlayStoneSound)
        }
      }
      LaunchedEffect(game, userId) {
        game?.let { onGameChanged(it, userId) }
      }
      if (analyzeMode && game != null) {
        LaunchedEffect(analysisShownMoveNumber) {
          game?.let { calculateAnalysisPosition(it) }
        }
      }
      planner?.let { currentPlanner ->
        LaunchedEffect(currentPlanner.variation, currentPlanner.nextPlannedMoves) {
          game?.let { plannerPosition = calculatePlannerPosition(it, currentPlanner) }
        }
      }
      if (estimateMode && game != null) {
        LaunchedEffect(analysisPosition, currentGamePosition) {
          withContext(Dispatchers.Default) {
            game?.let {
              val basePosition =
                if (analyzeMode && analysisPosition != null) analysisPosition!! else currentGamePosition.value
              estimatePosition =
                ScoreEstimator.determineTerritory(basePosition, it.scoreStones == true)
            }
          }
        }
      }
      if (playerDetailsDialogShowing != null) {
        if ((playerDetailsDialogShowing == game?.whitePlayer)) {
          if (whitePlayerStats is Loading) {
            LaunchedEffect(playerDetailsDialogShowing) {
              whitePlayerStats = playerDetailsDialogShowing?.id?.let {
                getUserStatsUseCase.getPlayerStatsAsync(it)
              } ?: Loading()
            }
          }
          if (whitePlayerVersusStats is Loading && game?.blackPlayer?.id == userId) {
            LaunchedEffect(playerDetailsDialogShowing) {
              whitePlayerVersusStats = playerDetailsDialogShowing?.id?.let {
                getUserStatsUseCase.getVSStats(it)
              } ?: Loading()
            }
          }
        }
        if ((playerDetailsDialogShowing == game?.blackPlayer)) {
          if (blackPlayerStats is Loading) {
            LaunchedEffect(playerDetailsDialogShowing) {
              blackPlayerStats = playerDetailsDialogShowing?.id?.let {
                getUserStatsUseCase.getPlayerStatsAsync(it)
              } ?: Loading()
            }
          }
          if (blackPlayerVersusStats is Loading && game?.whitePlayer?.id == userId) {
            LaunchedEffect(playerDetailsDialogShowing) {
              blackPlayerVersusStats = playerDetailsDialogShowing?.id?.let {
                getUserStatsUseCase.getVSStats(it)
              } ?: Loading()
            }
          }
        }
      }

      //
      // Note to future self: be careful of backward writes. Try no to write to state variables below this comment
      //

      val opponentRequestedUndo = game?.phase == Phase.PLAY
          && game?.undoRequestedBy != userId
          && game?.undoRequested != null
      val shouldShowUndoRequestedDialog =
        opponentRequestedUndo && dismissedUndoDialogAtMove != gameState?.moves?.size

      val shownPosition = getShownPosition()

      val isMyTurn =
        game?.phase == Phase.PLAY &&
            (currentGamePosition.value.nextToMove == StoneType.WHITE && game?.whitePlayer?.id == userId) ||
            (currentGamePosition.value.nextToMove == StoneType.BLACK && game?.blackPlayer?.id == userId)

      val userColor = when (userId) {
        null -> null
        game?.whitePlayer?.id -> StoneType.WHITE
        game?.blackPlayer?.id -> StoneType.BLACK
        else -> null
      }
      val activeLinesCount = conditionalPlan.treeFor(game?.moves.orEmpty()).lines.size
      val activeLinesText = if (activeLinesCount > 0) activeLinesCount.toString() else null
      val canUseConditionalMoves = userColor != null && game?.phase == Phase.PLAY &&
          game?.timeControl?.speed == SPEED_CORRESPONDENCE
      val conditionalButton = if (canUseConditionalMoves) {
        Conditional(enabled = pendingMove == null && !isAnalysisDisabled(), bubbleText = activeLinesText)
      } else null
      val analyzeButton = remember(activeLinesText) { Analyze(activeLinesText) }

      val nextGame = remember(myTurnGamesList, gameState?.id) { getNextGame(myTurnGamesList) }

      val nextGameButton = remember(nextGame) { NextGame(nextGame != null) }
      val endGameButton =
        remember(game.canBeCancelled()) { if (game.canBeCancelled()) CancelGame else Resign }
      val maxAnalysisMoveNumber = currentVariation?.let {
        it.rootMoveNo + it.moves.size
      } ?: game?.moves?.size ?: 0
      val nextButton =
        if (analysisShownMoveNumber < maxAnalysisMoveNumber) Next else NextDisabled

      val chatButton = remember(unreadMessagesCount) {
        Chat(if (unreadMessagesCount > 0) unreadMessagesCount.toString() else null)
      }

      val visibleButtons =
        when {
          planner?.saving == true -> emptyList()
          planner != null -> planner!!.buttons(gameHeight)
          estimateMode -> listOf(ExitEstimate)
          game?.phase == Phase.STONE_REMOVAL -> listOf(AcceptStoneRemoval, RejectStoneRemoval)
          gameFinished == true -> remember(chatButton, nextButton) {
            listOf(
              chatButton,
              Estimate,
              Previous,
              nextButton
            )
          }

          analyzeMode -> remember(
            isAnalysisDisabled(),
            nextButton,
            conditionalButton?.enabled,
            conditionalButton?.bubbleText
          ) {
            listOfNotNull(
              ExitAnalysis,
              if (isAnalysisDisabled()) EstimateDisabled else Estimate,
              conditionalButton,
              Previous,
              nextButton
            )
          }

          pendingMove != null -> emptyList()
          isMyTurn && candidateMove == null -> remember(
            analyzeButton,
            endGameButton,
            chatButton,
            nextGameButton
          ) {
            listOf(
              analyzeButton,
              Pass,
              endGameButton,
              chatButton,
              nextGameButton
            )
          }

          isMyTurn && candidateMove != null -> listOf(ConfirmMove, DiscardMove)
          !isMyTurn && game?.phase == Phase.PLAY -> remember(
            analyzeButton,
            endGameButton,
            chatButton,
            nextGameButton
          ) {
            listOf(
              analyzeButton,
              Undo,
              endGameButton,
              chatButton,
              nextGameButton
            )
          }

          else -> emptyList()
        }

      val whiteToMove = game?.playerToMoveId == game?.whitePlayer?.id
      val bottomText = when {
        planner?.saving == true && pendingMove == null -> TextResource(Res.string.game_conditional_saving)
        pendingMove != null && pendingMove?.attempt == 1 -> TextResource(Res.string.game_submitting_move)
        pendingMove != null -> textResource(
          Res.string.game_submitting_move_attempt,
          pendingMove?.attempt ?: 1
        )

        estimateMode && estimatePosition == null -> TextResource(Res.string.game_estimating)
        else -> null
      }
      val excludeTerritory = shownPosition != currentGamePosition.value && !estimateMode
      val score = if (game != null) RulesManager.scorePositionPartial(
        shownPosition,
        game!!,
        excludeTerritory
      ) else Score() to Score()

      val whiteScore = if (shownPosition == currentGamePosition.value) game?.whiteScore
        ?: score.first else score.first
      val blackScore = if (shownPosition == currentGamePosition.value) game?.blackScore
        ?: score.second else score.second

      val conditionalReplyPlayed = canUseConditionalMoves && hasMissedAutomaticReply(userColor)
      val whiteExtraStatus = calculateExtraStatus(
        game = game,
        playerToMove = whiteToMove,
        playerAcceptedStones = game?.whitePlayer?.acceptedStones,
        playerLost = game?.whiteLost,
        undoRequestedByPlayer = game?.whitePlayer?.id == game?.undoRequestedBy,
        conditionalReplyPlayed = conditionalReplyPlayed && userColor == StoneType.WHITE,
      )
      val blackExtraStatus = calculateExtraStatus(
        game = game,
        playerToMove = !whiteToMove,
        playerAcceptedStones = game?.blackPlayer?.acceptedStones,
        playerLost = game?.blackLost,
        undoRequestedByPlayer = game?.blackPlayer?.id == game?.undoRequestedBy,
        conditionalReplyPlayed = conditionalReplyPlayed && userColor == StoneType.BLACK,
      )
      val boardInteractive = if (planner != null) planner?.isBlocked == false else
        (isMyTurn && pendingMove == null && !analyzeMode && !estimateMode) || game?.phase == Phase.STONE_REMOVAL || (analyzeMode && !estimateMode && !isAnalysisDisabled())
      val nextMoveMarker =
        if (timer.timeLeft in 0 until 10_000) (timer.timeLeft / 1000.0).roundToInt()
          .toString() else "#"

      GameState(
        position = shownPosition,
        loading = loading,
        gameWidth = gameWidth,
        gameHeight = gameHeight,
        candidateMove = candidateMove,
        boardInteractive = boardInteractive,
        drawTerritory = game?.phase == Phase.STONE_REMOVAL || (gameFinished == true && analysisShownMoveNumber == game?.moves?.size && currentVariation?.moves.isNullOrEmpty()) || (estimateMode && estimatePosition != null),
        fadeOutRemovedStones = game?.phase == Phase.STONE_REMOVAL || (gameFinished == true && analysisShownMoveNumber == game?.moves?.size && currentVariation?.moves.isNullOrEmpty()) || (estimateMode && estimatePosition != null),
        buttons = visibleButtons,
        title = when {
          loading -> TextResource(Res.string.loading)
          planner != null -> TextResource(Res.string.game_conditional_title)
          else -> textResource(
            if (whiteToMove) Res.string.game_title_white_to_move else Res.string.game_title_black_to_move,
            game?.moves?.size ?: 0,
            game?.rules?.replaceFirstChar { it.titlecase() } ?: "",
          )
        },
        whitePlayer = game?.whitePlayer?.data(StoneType.WHITE, whiteScore.total ?: 0f, showRanks),
        blackPlayer = game?.blackPlayer?.data(StoneType.BLACK, blackScore.total ?: 0f, showRanks),
        whiteScore = whiteScore,
        blackScore = blackScore,
        timerDetails = timer,
        timeControl = game?.timeControl,
        ranked = game?.ranked == true,
        lastMoveMarker = nextMoveMarker,
        bottomText = bottomText,
        retryMoveDialogShowing = retrySendMoveDialogShowing,
        koMoveDialogShowing = koMoveDialogShowing,
        showAnalysisPanel = false,
        showPlayers = planner == null,
        showTimers = gameFinished == false,
        passDialogShowing = passDialogShowing,
        resignDialogShowing = resignDialogShowing,
        cancelDialogShowing = cancelDialogShowing,
        gameOverDialogShowing = if (gameOverDialogShowing) gameOverDetails else null,
        messages = messages,
        chatDialogShowing = chatDialogShowing,
        whiteExtraStatus = whiteExtraStatus,
        blackExtraStatus = blackExtraStatus,
        showLastMove = if (planner != null) planner?.canGoBack == false else !(analyzeMode && currentVariation != null && currentVariation?.rootMoveNo!! < analysisShownMoveNumber),
        gameInfoDialogShowing = gameInfoDialogShowing,
        playerDetailsDialogShowing = playerDetailsDialogShowing,
        opponentRequestedUndo = opponentRequestedUndo,
        opponentRequestedUndoDialogShowing = shouldShowUndoRequestedDialog,
        requestUndoDialogShowing = userUndoDialogShowing,
        playerStats = if (playerDetailsDialogShowing == game?.whitePlayer) whitePlayerStats else blackPlayerStats,
        versusStats = when (playerDetailsDialogShowing?.id) {
          userId, null -> remember { Loading() }
          game?.whitePlayer?.id -> whitePlayerVersusStats
          else -> blackPlayerVersusStats
        },
        versusStatsHidden = playerDetailsDialogShowing?.id == userId,
        shouldShowReviewPrompt = shouldShowReviewPrompt,
        planner = planner,
        plannerClosedByMove = plannerClosedByMove,
      )
    }
  }

  private fun getShownPosition() = when {
    planner != null && plannerPosition != null -> plannerPosition!!
    estimateMode && estimatePosition != null -> estimatePosition!!
    analyzeMode && analysisPosition != null -> analysisPosition!!
    else -> currentGamePosition.value
  }

  private fun watchForAutomaticMoves(gameId: Long) {
    viewModelScope.launch {
      watchedAutomaticMoves = settingsRepository.watchedAutomaticMovesFlow(gameId).first()
      launch { gameConnection.moveTimes.collect { moveTimes = it } }
      launch {
        gameConnection.moves.collect { move ->
          if (boardOpenSince != null) onMovesWatched(gameId, listOf(move.move_number))
        }
      }
      launch {
        gameConnection.gameData.collect { data ->
          val openSince = boardOpenSince ?: return@collect
          val lastMoveAt = data.clock?.last_move ?: return@collect
          onMovesWatched(gameId, MoveTimes.of(data.moves).movesPlayedSince(openSince, lastMoveAt, data.moves.size))
        }
      }
    }
  }

  private fun onMovesWatched(gameId: Long, moveNumbers: List<Int>) {
    val current = watchedAutomaticMoves ?: return
    val times = gameConnection.moveTimes.value
    val updated = moveNumbers.fold(current) { watched, number -> watched.withWatchedMove(number, times) }
    if (updated != current) {
      watchedAutomaticMoves = updated
      appCoroutineScope.launch { settingsRepository.setWatchedAutomaticMoves(gameId, updated) }
    }
  }

  private fun hasMissedAutomaticReply(userColor: StoneType?): Boolean {
    val watched = watchedAutomaticMoves ?: return false
    val moveCount = gameState?.moves?.size ?: return false
    val lastOwnMove = if (currentGamePosition.value.nextToMove == userColor) moveCount - 1 else moveCount
    return (moveTimes.automaticMovesEndingAt(lastOwnMove) - watched).isNotEmpty()
  }

  private fun calculateExtraStatus(
    game: Game?,
    playerToMove: Boolean,
    playerAcceptedStones: String?,
    playerLost: Boolean?,
    undoRequestedByPlayer: Boolean,
    conditionalReplyPlayed: Boolean,
  ): TextResource? =
    when {
      game?.phase == Phase.PLAY && undoRequestedByPlayer -> TextResource(Res.string.game_status_requested_undo)
      game?.phase == Phase.PLAY && conditionalReplyPlayed -> TextResource(Res.string.game_status_conditional_moves_played)
      game?.phase == Phase.PLAY && !playerToMove && game.moves?.lastOrNull()
        ?.isPass() == true -> TextResource(Res.string.game_status_player_passed)

      game?.phase == Phase.STONE_REMOVAL && game.removedStones != null && game.removedStones == playerAcceptedStones -> TextResource(
        Res.string.game_status_accepted
      )

      game?.phase == Phase.FINISHED && playerLost == true && game.outcome == OUTCOME_RESIGNATION -> TextResource(
        Res.string.game_status_resigned
      )

      game?.phase == Phase.FINISHED && playerLost == true && game.outcome == OUTCOME_TIMEOUT -> TextResource(
        Res.string.game_status_timed_out
      )

      game?.phase == Phase.FINISHED && playerLost == true && game.outcome == OUTCOME_CANCELLATION -> TextResource(
        Res.string.game_status_cancelled_game
      )

      else -> null
    }

  private suspend fun calculateAnalysisPosition(it: Game) {
    withContext(Dispatchers.Default) {
      val moves = it.moves ?: emptyList()
      val moveNo = it.moves?.size ?: 0
      val variation = currentVariation

      val nextMoveInMainline =
        if ((variation == null || analysisShownMoveNumber <= variation.rootMoveNo) && analysisShownMoveNumber < moveNo)
          listOf(moves[analysisShownMoveNumber])
        else emptyList()

      val nextMoveVariation =
        if (variation != null && analysisShownMoveNumber >= variation.rootMoveNo && analysisShownMoveNumber < variation.rootMoveNo + variation.moves.size)
          listOf(variation.moves[analysisShownMoveNumber - variation.rootMoveNo])
        else emptyList()

      analysisPosition =
        RulesManager.replay(it, analysisShownMoveNumber, false, currentVariation).copy(
          customMarks = (nextMoveInMainline + nextMoveVariation).mapIndexed { index, cell ->
            Mark(cell, "XABCDEFG"[index % 8].toString(), null)
          }.toSet(),
          variation = if (variation != null && analysisShownMoveNumber > variation.rootMoveNo) variation.moves.take(
            analysisShownMoveNumber - variation.rootMoveNo
          ) else emptyList()
        )
    }
  }

  private suspend fun calculatePlannerPosition(game: Game, planner: ConditionalPlanner): Position =
    withContext(Dispatchers.Default) {
      RulesManager.replay(
        game = game,
        limit = planner.rootMoveNumber + planner.shownMoves.size,
        variation = planner.variation,
      ).copy(
        customMarks = planner.nextPlannedMoves.mapIndexed { index, cell ->
          Mark(cell, "ABCDEFGH"[index % 8].toString(), null)
        }.toSet(),
        variation = planner.shownMoves,
      )
    }

  private fun ConditionalPlanner.buttons(boardHeight: Int) = listOf(
    DiscardChanges,
    Remove(
      move = shownMoves.lastOrNull()?.takeUnless { it.isPass }?.let { Util.getGTPCoordinates(it, boardHeight) },
      enabled = canGoBack,
    ),
    if (canGoBack) Previous else PreviousDisabled,
    if (canGoForward) Next else NextDisabled,
    if (startsWithOwnMove) PlayAndSavePlan(ownMove?.let { Util.getGTPCoordinates(it, boardHeight) })
    else SavePlan(enabled = hasChanges),
  )

  private fun openPlanner() {
    val game = gameState ?: return
    val moves = game.moves.orEmpty()
    plannerPosition = null
    candidateMove = null
    val isMyTurn = game.phase == Phase.PLAY && currentGamePosition.value.nextToMove == userColorIn(game)
    planner = ConditionalPlanner.open(
      rootMoveNumber = moves.size,
      opponentColor = currentGamePosition.value.nextToMove.let { if (isMyTurn) it.opponent else it },
      saved = if (isMyTurn) ConditionalMoveTree.EMPTY else conditionalPlan.treeFor(moves),
      explored = currentVariation,
      shownMoveNumber = analysisShownMoveNumber,
      startsWithOwnMove = isMyTurn,
    )
  }

  private fun userColorIn(game: Game): StoneType? =
    when (userSessionRepository.uiConfig?.user?.id) {
      null -> null
      game.whitePlayer.id -> StoneType.WHITE
      game.blackPlayer.id -> StoneType.BLACK
      else -> null
    }

  private fun editPlanner(edit: (ConditionalPlanner) -> ConditionalPlanner) {
    planner = planner?.let { if (it.isBlocked) it else edit(it) }
  }

  private fun exitPlanner() {
    if (planner?.startsWithOwnMove == true && planner?.saving == true) return
    planner = planner?.let { if (it.hasChanges) it.copy(confirmingDiscard = true) else null }
  }

  private fun returnToLivePosition() {
    planner = null
    analyzeMode = false
    currentVariation = null
    candidateMove = null
  }

  private fun updatePlannerForMoves(game: Game, previousMoves: List<Cell>) {
    val current = planner ?: return
    val moves = game.moves.orEmpty()
    val isSameGameLine = game.phase == Phase.PLAY && moves.take(previousMoves.size) == previousMoves
    val update = if (isSameGameLine) current.afterMoves(moves) else GameUpdate.Close(null)
    when {
      update is GameUpdate.Close -> {
        returnToLivePosition()
        plannerClosedByMove = update.opponentMove
      }
      update is GameUpdate.Continue && update.planner != current -> {
        planner = update.planner
        if (update.planner.saving) continueSavingPlan(update.planner, wasSentToServer = !current.startsWithOwnMove)
      }
    }
  }

  private fun continueSavingPlan(saving: ConditionalPlanner, wasSentToServer: Boolean) {
    val reply = saving.ownMove ?: return savePlan()
    viewModelScope.launch {
      if (wasSentToServer) delay(SERVER_REPLY_WINDOW)
      if (planner == saving) submitMove(reply, saving.rootMoveNumber)
    }
  }

  private fun playInPlanner(cell: Cell) {
    val current = planner?.takeUnless { it.isBlocked } ?: return
    val game = gameState ?: return
    viewModelScope.launch(Dispatchers.Default) {
      val shown = calculatePlannerPosition(game, current)
      val newPosition = RulesManager.makeMove(shown, shown.nextToMove, cell)
      val moveNumber = current.rootMoveNumber + current.path.size
      val isKo = newPosition != null && moveNumber > 0 && RulesManager.replay(
        game = game,
        limit = moveNumber - 1,
        variation = current.variation,
      ).hasTheSameStonesAs(newPosition)
      withContext(Dispatchers.Main) {
        candidateMove = null
        when {
          planner != current || newPosition == null -> Unit
          isKo -> koMoveDialogShowing = true
          else -> planner = current.play(cell)
        }
      }
    }
  }

  private fun playAndSavePlan() {
    val current = planner?.takeUnless { it.isBlocked } ?: return
    val move = current.ownMove ?: return
    planner = current.copy(saving = true)
    submitMove(move, current.rootMoveNumber)
  }

  private fun savePlan() {
    val saving = planner?.copy(saving = true) ?: return
    val moves = gameState?.moves.orEmpty()
    planner = saving
    viewModelScope.launch {
      gameConnection.setConditionalMoves(saving.rootMoveNumber, saving.draft)
      val confirmed = withTimeoutOrNull(SAVE_PLAN_TIMEOUT) {
        gameConnection.conditionalPlan.first { it.treeFor(moves) == saving.draft }
      }
      if (planner == saving) {
        if (confirmed != null) {
          returnToLivePosition()
        } else {
          planner = saving.copy(saving = false, saveFailed = true)
        }
      }
    }
  }

  private suspend fun onGameChanged(game: Game, userId: Long?) {
    var newPos: Position
    withContext(Dispatchers.Default) {
      newPos =
        RulesManager.replay(game = game, computeTerritory = game.phase == Phase.STONE_REMOVAL)
    }
    currentGamePosition.value = newPos
    if (loading) {
      analysisShownMoveNumber = game.moves?.size ?: 0
      analyzeMode = game.phase == Phase.FINISHED
    }
    val previousMoves = gameState?.moves.orEmpty()
    gameState = game
    updatePlannerForMoves(game, previousMoves)
    checkPendingMove(game)
    if (game.phase == Phase.FINISHED && gameFinished == false && game.blackLost != game.whiteLost) { // Game just finished
      if (game.ranked == true && game.outcome != OUTCOME_CANCELLATION) {
        val youPlayWhite = game.whitePlayer.id == userId
        val you = if (youPlayWhite) game.whitePlayer else game.blackPlayer
        val historicRating = you.historicRating ?: you.rating
        activeGamesRepository.pollServerForNewRating(game.id, youPlayWhite, historicRating)
      }
      gameOverDialogShowing = true
      analysisShownMoveNumber = game.moves?.size ?: 0

      val playerWon = (game.blackLost == true && game.whitePlayer.id == userId) ||
          (game.whiteLost == true && game.blackPlayer.id == userId)
      if (playerWon) {
        shouldShowReviewPrompt = true
      }
    }
    candidateMove = null
    gameOverDetails = calculateGameOverDetails(game, userId)
    gameFinished = game.phase == Phase.FINISHED
    loading = false
    timerRefresher()
  }

  private fun Game?.canBeCancelled(): Boolean {
    val maxMoveNumber = 5 + if (this?.freeHandicapPlacement == true) this.handicap ?: 1 else 1
    return (this?.moves?.size ?: 0) < maxMoveNumber
  }

  private fun calculateGameOverDetails(game: Game, userId: Long?): GameOverDialogDetails? {
    if (game.phase != Phase.FINISHED || game.whiteLost == game.blackLost) {
      return null
    }
    val playerWon =
      (game.blackLost == true && game.whitePlayer.id == userId) || (game.whiteLost == true && game.blackPlayer.id == userId)
    val winner = if (game.blackLost == true) game.whitePlayer else game.blackPlayer
    val loser = if (game.blackLost == true) game.blackPlayer else game.whitePlayer
    val you = if (game.whitePlayer.id == userId) game.whitePlayer else game.blackPlayer

    val gameOutcome = game.outcome
    val outcome = when {
      gameOutcome == OUTCOME_RESIGNATION -> GameOutcome.Resignation(
        loser.username,
        game.moves?.size ?: 0
      )

      gameOutcome?.endsWith(OUTCOME_POINTS_SUFFIX) == true -> GameOutcome.Points(
        winner.username,
        gameOutcome.substringBefore(' ')
      )

      gameOutcome == OUTCOME_TIMEOUT -> GameOutcome.Timeout(loser.username)
      gameOutcome == OUTCOME_CANCELLATION -> GameOutcome.Cancellation(loser.username)
      gameOutcome == OUTCOME_DISCONNECTION -> GameOutcome.Disconnection(loser.username)
      else -> GameOutcome.Unknown(gameOutcome ?: "")
    }

    val yourRating = you.rating
    val ratingChange = if (game.ranked == true && yourRating != null) {
      val historicRating = you.historicRating ?: yourRating
      if (yourRating == historicRating && gameOutcome != OUTCOME_CANCELLATION) {
        RatingChange.BeingUpdated
      } else {
        val difference = yourRating.toInt() - historicRating.toInt()
        RatingChange.NewRating(
          rank = formatRank(egfToRank(yourRating), you.deviation),
          rating = yourRating.roundToInt().toString(),
          difference = if (yourRating != historicRating) {
            if (yourRating >= historicRating) "+$difference" else "$difference"
          } else null,
        )
      }
    } else null

    return GameOverDialogDetails(
      gameCancelled = game.outcome == OUTCOME_CANCELLATION,
      playerWon = playerWon,
      outcome = outcome,
      ratingChange = ratingChange,
    )
  }

  private fun getNextGame(myTurnGamesList: List<Game>): Game? {
    val ourIndex = myTurnGamesList.indexOfFirst { it.id == gameState?.id }
    return when {
      ourIndex == -1 -> myTurnGamesList.firstOrNull()
      myTurnGamesList.size == 1 -> null
      else -> myTurnGamesList[(ourIndex + 1) % myTurnGamesList.size]
    }
  }

  private fun onGameOverDialogQuickReplay() {
    analyzeMode = true
    gameOverDialogShowing = false
    viewModelScope.launch {
      for (i in 0..(gameState?.moves?.size ?: 0)) {
        analysisShownMoveNumber = i
        delay(700)
      }
    }
  }

  private fun timerRefresher() {
    timerJob?.cancel()
    timerJob = viewModelScope.launch(Dispatchers.Default) {
      while (!isInBackground) {
        var delayUntilNextUpdate = 1000L
        gameState?.let { game ->
          val maxTime = (game.timeControl?.initial_time ?: game.timeControl?.per_move
          ?: game.timeControl?.main_time ?: game.timeControl?.total_time ?: 1) * 1000
          game.clock?.let { clock ->
            val whiteToMove = game.playerToMoveId == game.whitePlayer.id
            val blackToMove = game.playerToMoveId == game.blackPlayer.id

            val whiteTimer = computeTimeLeft(
              clock,
              clock.whiteTimeSimple,
              clock.whiteTime,
              whiteToMove,
              game.pausedSince,
              game.timeControl,
            )
            val blackTimer = computeTimeLeft(
              clock,
              clock.blackTimeSimple,
              clock.blackTime,
              blackToMove,
              game.pausedSince,
              game.timeControl,
            )

            var timeLeft: Long? = null

            if (clock.startMode == true) {
              clock.expiration?.let { expiration ->
                timeLeft = expiration - clockDriftRepository.serverTime
                timer =
                  if (whiteToMove)
                    TimerDetails(
                      whiteClock = blackTimer, // opposing color is intended!
                      whitePercentage = 100,
                      whiteFaded = true,
                      blackClock = blackTimer,
                      blackPercentage = 100,
                      blackFaded = true,
                      whiteStartTimer = timeLeft,
                      blackStartTimer = null,
                      timeLeft = timeLeft,
                    )
                  else
                    TimerDetails(
                      whiteClock = whiteTimer,
                      whitePercentage = 100,
                      whiteFaded = true,
                      blackClock = whiteTimer, // opposing color is intended!
                      blackPercentage = 100,
                      blackFaded = true,
                      whiteStartTimer = null,
                      blackStartTimer = timeLeft,
                      timeLeft = timeLeft,
                    )
              }
            } else {
              if ((game.phase == Phase.PLAY || game.phase == Phase.STONE_REMOVAL)) {

                timeLeft = if (whiteToMove) whiteTimer.timeLeft else blackTimer.timeLeft
                timer =
                  TimerDetails(
                    whiteClock = whiteTimer,
                    whitePercentage = (whiteTimer.timeLeft / maxTime.toDouble() * 100).toInt(),
                    whiteFaded = blackToMove,
                    blackClock = blackTimer,
                    blackPercentage = (blackTimer.timeLeft / maxTime.toDouble() * 100).toInt(),
                    blackFaded = whiteToMove,
                    whiteStartTimer = null,
                    blackStartTimer = null,
                    timeLeft = timeLeft!!,
                  )
              }
            }
            if (game.pauseControl.isPaused()) {
              return@launch
            }
            delayUntilNextUpdate = timeLeft?.let {
              when (it) {
                in 0 until 2_000 -> it % 101
                in 2_000 until 3_600_000 -> it % 1_001
                in 3_600_000 until 24 * 3_600_000 -> it % 60_001
                else -> it % (12 * 60_000 + 1)
              }
            } ?: 1000
          }
        }

        delay(delayUntilNextUpdate.coerceAtLeast(50))
      }
    }
  }

  private fun Player.data(color: StoneType, score: Float, showRanks: Boolean): PlayerData {
    return PlayerData(
      name = username,
      details = if (score != 0f) textResource(
        Res.string.game_player_points,
        if (score > 0) "+ $score" else "$score"
      ) else null,
      rank = if (showRanks) formatRank(egfToRank(rating), deviation) else "",
      flagCode = convertCountryCodeToEmojiFlag(country),
      iconURL = icon,
      color = color,
    )
  }

  private fun isAnalysisDisabled(): Boolean {
    return gameState?.phase != Phase.FINISHED && gameState?.disableAnalysis == true
  }

  override fun onCleared() {
    appCoroutineScope.launch(Dispatchers.IO) {
      gameConnection.close()
    }
    super.onCleared()
  }

  private fun onCellTracked(cell: Cell) {
    val shownPosition = getShownPosition()
    if (gameState?.phase == Phase.PLAY && !shownPosition.blackStones.contains(cell) && !shownPosition.whiteStones.contains(
        cell
      )
    ) {
      candidateMove = cell
    }
  }

  private fun onCellTapUp(cell: Cell) {
    when {
      planner != null -> playInPlanner(cell)
      gameState?.phase == Phase.PLAY && !analyzeMode && !estimateMode -> {
        viewModelScope.launch(Dispatchers.Default) {
          val pos = currentGamePosition.value
          val historySize = gameState?.moves?.size ?: 0
          val newPosition = RulesManager.makeMove(pos, pos.nextToMove, cell)
          if (newPosition == null) {
            candidateMove = null
          } else if (historySize > 1 && RulesManager.replay(gameState!!, historySize - 1, false)
              .hasTheSameStonesAs(newPosition)
          ) {
            candidateMove = null
            koMoveDialogShowing = true
          }
        }
      }

      gameState?.phase == Phase.STONE_REMOVAL -> {
        viewModelScope.launch(Dispatchers.Default) {
          val (removing, delta) = RulesManager.toggleRemoved(currentGamePosition.value, cell)
          if (delta.isNotEmpty()) {
            gameConnection.submitRemovedStones(delta, removing)
          }
        }
      }

      analyzeMode && analysisPosition != null && !estimateMode -> {
        viewModelScope.launch(Dispatchers.Default) {
          analysisPosition?.let { pos ->
            val newPosition = RulesManager.makeMove(pos, pos.nextToMove, cell)
            if (newPosition != null) {
              val variation = currentVariation
              val newVariation = when {
                variation == null && analysisShownMoveNumber <= (gameState?.moves?.size
                  ?: 0) && gameState?.moves?.getOrNull(analysisShownMoveNumber) == cell -> null

                variation == null -> Variation(analysisShownMoveNumber, listOf(cell))
                analysisShownMoveNumber == variation.rootMoveNo + variation.moves.size -> variation.copy(
                  moves = variation.moves + cell
                )

                analysisShownMoveNumber < variation.rootMoveNo && gameState?.moves?.getOrNull(
                  analysisShownMoveNumber
                ) == cell -> variation

                analysisShownMoveNumber == variation.rootMoveNo && gameState?.moves?.getOrNull(
                  analysisShownMoveNumber
                ) == cell -> null

                analysisShownMoveNumber < variation.rootMoveNo && gameState?.moves?.getOrNull(
                  analysisShownMoveNumber
                ) != cell -> Variation(analysisShownMoveNumber, listOf(cell))

                analysisShownMoveNumber >= variation.rootMoveNo + variation.moves.size -> null
                variation.moves[analysisShownMoveNumber - variation.rootMoveNo] == cell -> variation
                else -> variation.copy(moves = variation.moves.take(analysisShownMoveNumber - variation.rootMoveNo) + cell)
              }

              if (newVariation != null && (newVariation != variation) && (newVariation.moves.size > 2 || newVariation.rootMoveNo > 0)) {
                val potentialKoPosition = withContext(Dispatchers.IO) {
                  if (newVariation.moves.size == 1) {
                    RulesManager.replay(gameState!!, newVariation.rootMoveNo - 1)
                  } else {
                    RulesManager.replay(
                      gameState!!,
                      newVariation.rootMoveNo + newVariation.moves.size - 2,
                      false,
                      newVariation
                    )
                  }
                }
                if (potentialKoPosition.hasTheSameStonesAs(newPosition)) {
                  koMoveDialogShowing = true
                  candidateMove = null
                  return@launch
                }
              }

              currentVariation = newVariation
              analysisShownMoveNumber++
            }
            candidateMove = null
          }
        }
      }
    }
  }

  suspend fun consumeReviewPrompt(): Boolean {
    if (!shouldShowReviewPrompt) return false
    shouldShowReviewPrompt = false
    delay(1_000)
    return true
  }

  fun onUserAction(action: UserAction) {
    if (action !is BoardCellDragged) Logger.i(
      action::class.qualifiedName.orEmpty(),
      tag = "GameViewModel"
    )
    when (action) {
      is BoardCellDragged -> onCellTracked(action.cell)
      is BoardCellTapUp -> onCellTapUp(action.cell)
      is BottomButtonPressed -> onButtonPressed(action.button)
      CancelDialogConfirm -> {
        cancelDialogShowing = false
        gameConnection.abortGame()
      }

      CancelDialogDismiss -> cancelDialogShowing = false
      ChatDialogDismiss -> chatDialogShowing = false
      KOMoveDialogDismiss -> koMoveDialogShowing = false
      is ChatSend -> gameConnection.sendMessage(action.message, gameState?.moves?.size ?: 0)
      GameInfoClick -> gameInfoDialogShowing = true
      GameInfoDismiss -> gameInfoDialogShowing = false
      GameOverDialogDismiss -> gameOverDialogShowing = false
      GameOverDialogAnalyze -> {
        gameOverDialogShowing = false
        analyzeMode = true
        currentVariation = null
        analysisShownMoveNumber = gameState?.moves?.size ?: 0
      }

      GameOverDialogNextGame -> getNextGame(activeGamesRepository.myTurnGames.value)?.let {
        _events.tryEmit(
          NavigateToGame(it)
        )
      }

      GameOverDialogQuickReplay -> onGameOverDialogQuickReplay()
      PassDialogConfirm -> {
        passDialogShowing = false
        submitMove(Cell(-1, -1), gameState?.moves?.size ?: 0)
      }

      PassDialogDismiss -> passDialogShowing = false
      ResignDialogDismiss -> resignDialogShowing = false
      ResignDialogConfirm -> {
        resignDialogShowing = false
        gameConnection.resign()
      }

      RetryDialogDismiss -> {
        retrySendMoveDialogShowing = false
        pendingMove = null
        planner = planner?.copy(saving = false)
      }

      RetryDialogRetry -> {
        retrySendMoveDialogShowing = false
        pendingMove?.let {
          submitMove(it.cell, it.moveNo)
        }
      }

      OpenInBrowser -> _events.tryEmit(OpenURL(OGS_ENVIRONMENT.baseUrl + "game/${gameState?.id}"))
      DownloadSGF -> _events.tryEmit(OpenURL(OGS_ENVIRONMENT.baseUrl + "api/v1/games/${gameState?.id}/sgf"))
      BlackPlayerClicked -> playerDetailsDialogShowing = gameState?.blackPlayer
      WhitePlayerClicked -> playerDetailsDialogShowing = gameState?.whitePlayer
      PlayerDetailsDialogDismissed -> playerDetailsDialogShowing = null
      OpponentUndoRequestAccepted -> gameConnection.acceptUndo(gameState?.moves?.size ?: 0)
      OpponentUndoRequestRejected -> dismissedUndoDialogAtMove = gameState?.moves?.size
      UserUndoDialogConfirm -> {
        gameConnection.requestUndo(gameState?.moves?.size ?: 0)
        userUndoDialogShowing = false
      }

      UserUndoDialogDismiss -> userUndoDialogShowing = false
      ConditionalCurrentPositionSelected -> editPlanner { it.showCurrentPosition() }
      is ConditionalMoveSelected -> editPlanner { it.showMove(action.path) }
      is ConditionalMovesUnfolded -> editPlanner { it.unfold(action.path) }
      PlannerExit -> exitPlanner()
      DiscardChangesDialogConfirm -> planner = null
      DiscardChangesDialogDismiss -> planner = planner?.copy(confirmingDiscard = false)
      RemovalDialogConfirm -> planner = planner?.confirmRemoval()
      RemovalDialogDismiss -> planner = planner?.dismissRemoval()
      ReplyChangeDialogConfirm -> planner = planner?.confirmReplyChange()
      ReplyChangeDialogDismiss -> planner = planner?.dismissReplyChange()
      SaveFailedDialogDismiss -> planner = planner?.copy(saveFailed = false)
      PlannerClosedDialogDismiss -> plannerClosedByMove = null
    }.run {}
  }

  private fun onButtonPressed(button: Button) {
    when (button) {
      ConfirmMove -> candidateMove?.let { submitMove(it, gameState?.moves?.size ?: 0) }
      DiscardMove -> candidateMove = null
      is Analyze -> {
        analysisShownMoveNumber = gameState?.moves?.size ?: 0
        analyzeMode = true
      }

      Pass -> passDialogShowing = true
      Resign -> resignDialogShowing = true
      CancelGame -> cancelDialogShowing = true
      is Chat -> {
        chatDialogShowing = true
        chatRepository.markMessagesAsRead(state.value.messages.flatMap { it.value }
          .map { it.message }.filter { !it.seen })
      }

      is NextGame -> getNextGame(activeGamesRepository.myTurnGames.value)?.let {
        _events.tryEmit(
          NavigateToGame(it)
        )
      }

      Undo -> userUndoDialogShowing = true
      ExitAnalysis -> {
        analyzeMode = false
        currentVariation = null
      }

      is Estimate -> {
        estimatePosition = null
        estimateMode = true
      }

      ExitEstimate -> estimateMode = false
      is Conditional -> openPlanner()
      DiscardChanges -> exitPlanner()
      is Remove -> editPlanner { it.removeShownMove() }
      is SavePlan -> savePlan()
      is PlayAndSavePlan -> playAndSavePlan()
      Previous -> if (planner != null) {
        planner = planner?.previous()
      } else {
        analysisShownMoveNumber = (analysisShownMoveNumber - 1).coerceAtLeast(0)
      }

      is Next -> if (planner != null) {
        planner = planner?.next()
      } else {
        val max = currentVariation?.let {
          it.rootMoveNo + it.moves.size
        } ?: gameState?.moves?.size ?: 0
        analysisShownMoveNumber = (analysisShownMoveNumber + 1).coerceIn(0..max)
      }

      AcceptStoneRemoval -> gameConnection.acceptRemovedStones(currentGamePosition.value.removedSpots)
      RejectStoneRemoval -> gameConnection.rejectRemovedStones()
      EstimateDisabled, NextDisabled, PreviousDisabled -> Unit
    }
  }

  private fun submitMove(move: Cell, moveNo: Int, attempt: Int = 1) {
    viewModelScope.launch {
      val newMove = PendingMove(
        cell = move,
        moveNo = moveNo,
        attempt = attempt
      )
      pendingMove = newMove
      gameConnection.submitMove(move)
      delay(DELAY_BETWEEN_ATTEMPTS)
      if (pendingMove == newMove) {
        if (attempt >= MAX_ATTEMPTS) {
          onSubmitMoveFailed()
        } else {
          submitMove(move, moveNo, attempt + 1)
        }
      } else {
        gameNotificationCanceller.cancelGameNotification(gameState?.id!!)
      }
    }
  }

  private fun onSubmitMoveFailed() {
    retrySendMoveDialogShowing = true
  }

  private fun checkPendingMove(game: Game) {
    val expectedMove = pendingMove ?: return
    if (game.moves?.getOrNull(expectedMove.moveNo) == expectedMove.cell) {
      pendingMove = null
      candidateMove = null
      retrySendMoveDialogShowing = false
    }
  }

  fun onPause() {
    isInBackground = true
    boardOpenSince = null
    timerJob?.cancel()
  }

  fun onResume() {
    isInBackground = false
    boardOpenSince = clockDriftRepository.serverTime
    timerRefresher()
  }
}

@Immutable
data class GameState(
  val position: Position?,
  val loading: Boolean,
  val gameWidth: Int,
  val gameHeight: Int,
  val candidateMove: Cell?,
  val boardInteractive: Boolean,
  val drawTerritory: Boolean,
  val fadeOutRemovedStones: Boolean,
  val showLastMove: Boolean,
  val lastMoveMarker: String,
  val buttons: List<Button>,
  val title: TextResource,
  val whiteScore: Score,
  val blackScore: Score,
  val whitePlayer: PlayerData?,
  val blackPlayer: PlayerData?,
  val whiteExtraStatus: TextResource?,
  val blackExtraStatus: TextResource?,
  val timerDetails: TimerDetails?,
  val timeControl: TimeControl?,
  val ranked: Boolean,
  val bottomText: TextResource?,
  val retryMoveDialogShowing: Boolean,
  val koMoveDialogShowing: Boolean,
  val showPlayers: Boolean,
  val showTimers: Boolean,
  val showAnalysisPanel: Boolean,
  val passDialogShowing: Boolean,
  val resignDialogShowing: Boolean,
  val cancelDialogShowing: Boolean,
  val messages: Map<Long, List<ChatMessage>>,
  val chatDialogShowing: Boolean,
  val gameOverDialogShowing: GameOverDialogDetails?,
  val gameInfoDialogShowing: Boolean,
  val playerDetailsDialogShowing: Player?,
  val opponentRequestedUndo: Boolean,
  val opponentRequestedUndoDialogShowing: Boolean,
  val requestUndoDialogShowing: Boolean,
  val playerStats: RepoResult<UserStats>,
  val versusStats: RepoResult<VersusStats>,
  val versusStatsHidden: Boolean,
  val shouldShowReviewPrompt: Boolean,
  val planner: ConditionalPlanner? = null,
  val plannerClosedByMove: Cell? = null,
) {
  companion object {
    val DEFAULT = GameState(
      position = null,
      loading = true,
      gameWidth = 19,
      gameHeight = 19,
      candidateMove = null,
      boardInteractive = false,
      drawTerritory = false,
      fadeOutRemovedStones = false,
      showLastMove = true,
      buttons = emptyList(),
      title = TextResource(Res.string.loading),
      whitePlayer = null,
      blackPlayer = null,
      whiteScore = Score(komi = 5.5f, prisoners = 0, territory = 13, total = 18.5f),
      blackScore = Score(prisoners = 2, territory = 5, total = 7f),
      timerDetails = null,
      timeControl = null,
      ranked = false,
      bottomText = null,
      retryMoveDialogShowing = false,
      koMoveDialogShowing = false,
      showAnalysisPanel = false,
      showPlayers = true,
      showTimers = false,
      passDialogShowing = false,
      resignDialogShowing = false,
      cancelDialogShowing = false,
      gameOverDialogShowing = null,
      messages = emptyMap(),
      chatDialogShowing = false,
      whiteExtraStatus = null,
      blackExtraStatus = null,
      gameInfoDialogShowing = false,
      playerDetailsDialogShowing = null,
      opponentRequestedUndo = false,
      opponentRequestedUndoDialogShowing = false,
      requestUndoDialogShowing = true,
      playerStats = Loading(),
      lastMoveMarker = "#",
      versusStats = Loading(),
      versusStatsHidden = false,
      shouldShowReviewPrompt = false,
    )
  }
}


data class ChatMessage(
  val fromUser: Boolean,
  val message: Message,
)

@Immutable
data class GameOverDialogDetails(
  val gameCancelled: Boolean,
  val playerWon: Boolean,
  val outcome: GameOutcome,
  val ratingChange: RatingChange?,
)

/**
 * How the game ended. The UI layer turns this into the (styled) sentence shown in the game over
 * dialog, so that no user facing text is needed here.
 */
@Immutable
sealed interface GameOutcome {
  data class Resignation(val loser: String, val moveNo: Int) : GameOutcome
  data class Points(val winner: String, val points: String) : GameOutcome
  data class Timeout(val loser: String) : GameOutcome
  data class Cancellation(val loser: String) : GameOutcome
  data class Disconnection(val loser: String) : GameOutcome
  data class Unknown(val outcome: String) : GameOutcome
}

/** The effect the game had on the user's own rating. */
@Immutable
sealed interface RatingChange {
  /** The server has not published the new rating yet. */
  object BeingUpdated : RatingChange

  data class NewRating(
    val rank: String,
    val rating: String,
    /** Signed difference to the rating before the game, or `null` if it did not change. */
    val difference: String?,
  ) : RatingChange
}

data class PlayerData(
  val name: String,
  val details: TextResource?,
  val rank: String,
  val flagCode: String,
  val iconURL: String?,
  val color: StoneType,
) {
  val truncatedName: String
    get() = if (name.length > 20) name.substring(0, 20) + "…" else name
}

sealed class Button(
  override val icon: ImageVector,
  override val labelResId: StringResource,
  override val label: String = "",
  override val labelArgs: List<Any> = emptyList(),
  override val repeatable: Boolean = false,
  override val enabled: Boolean = true,
  override val bubbleText: String? = null,
  override val highlighted: Boolean = false,
) : BottomBarButton {
  object ConfirmMove :
    Button(Icons.Rounded.ThumbUp, Res.string.game_button_confirm_move, highlighted = true)

  object DiscardMove : Button(Icons.Rounded.Cancel, Res.string.game_button_discard_move)
  object AcceptStoneRemoval :
    Button(Icons.Rounded.ThumbUp, Res.string.game_button_accept, highlighted = true)

  object RejectStoneRemoval : Button(Icons.Rounded.ThumbDown, Res.string.game_button_reject)
  class Analyze(bubbleText: String? = null) : Button(
    bubbleText = bubbleText,
    icon = Icons.Rounded.Biotech,
    labelResId = Res.string.game_button_analyze
  )

  class Conditional(enabled: Boolean = true, bubbleText: String? = null) : Button(
    enabled = enabled,
    bubbleText = bubbleText,
    icon = Icons.Rounded.AltRoute,
    labelResId = Res.string.game_button_conditional
  )

  object DiscardChanges : Button(Icons.Rounded.Cancel, Res.string.game_button_discard_changes)
  class Remove(move: String?, enabled: Boolean = true) : Button(
    enabled = enabled,
    icon = Icons.Rounded.Delete,
    labelResId = if (move == null) Res.string.game_button_remove else Res.string.game_conditional_remove_move,
    labelArgs = listOfNotNull(move)
  )

  class SavePlan(enabled: Boolean = true) : Button(
    enabled = enabled,
    icon = Icons.Rounded.Check,
    labelResId = Res.string.game_button_save,
    highlighted = true
  )

  class PlayAndSavePlan(move: String?) : Button(
    enabled = move != null,
    icon = Icons.Rounded.Check,
    labelResId = if (move == null) Res.string.game_button_play else Res.string.game_button_play_move,
    labelArgs = listOfNotNull(move),
    highlighted = true
  )

  object Pass : Button(Icons.Rounded.Stop, Res.string.game_button_pass)
  object Resign : Button(Icons.Rounded.OutlinedFlag, Res.string.game_button_resign)
  object CancelGame : Button(Icons.Rounded.Cancel, Res.string.game_button_cancel_game)
  class Chat(bubbleText: String? = null) : Button(
    bubbleText = bubbleText,
    icon = Icons.Rounded.Forum,
    labelResId = Res.string.game_button_chat
  )

  class NextGame(enabled: Boolean = true, bubbleText: String? = null) : Button(
    enabled = enabled,
    bubbleText = bubbleText,
    icon = Icons.AutoMirrored.Rounded.NextPlan,
    labelResId = Res.string.game_button_next_game
  )

  object Undo : Button(Icons.AutoMirrored.Rounded.Undo, Res.string.game_button_undo)
  object ExitAnalysis : Button(Icons.Rounded.HighlightOff, Res.string.game_button_exit_analysis)
  object Estimate : Button(
    enabled = true,
    icon = Icons.Rounded.Functions,
    labelResId = Res.string.game_button_estimate
  )

  object EstimateDisabled : Button(
    enabled = false,
    icon = Icons.Rounded.Functions,
    labelResId = Res.string.game_button_estimate
  )

  object ExitEstimate : Button(Icons.Rounded.HighlightOff, Res.string.game_button_return)
  object Previous : Button(
    repeatable = true,
    icon = Icons.Rounded.SkipPrevious,
    labelResId = Res.string.game_button_previous
  )

  object PreviousDisabled : Button(
    repeatable = true,
    enabled = false,
    icon = Icons.Rounded.SkipPrevious,
    labelResId = Res.string.game_button_previous
  )

  object Next : Button(
    repeatable = true,
    enabled = true,
    icon = Icons.Rounded.SkipNext,
    labelResId = Res.string.game_button_next
  )

  object NextDisabled : Button(
    repeatable = true,
    enabled = false,
    icon = Icons.Rounded.SkipNext,
    labelResId = Res.string.game_button_next
  )

}

sealed interface UserAction {
  class BottomButtonPressed(val button: Button) : UserAction
  class BoardCellDragged(val cell: Cell) : UserAction
  class BoardCellTapUp(val cell: Cell) : UserAction
  object GameInfoClick : UserAction
  object GameInfoDismiss : UserAction
  object RetryDialogDismiss : UserAction
  object RetryDialogRetry : UserAction
  object PassDialogDismiss : UserAction
  object PassDialogConfirm : UserAction
  object ResignDialogDismiss : UserAction
  object ResignDialogConfirm : UserAction
  object CancelDialogDismiss : UserAction
  object CancelDialogConfirm : UserAction
  object GameOverDialogDismiss : UserAction
  object GameOverDialogAnalyze : UserAction
  object GameOverDialogNextGame : UserAction
  object GameOverDialogQuickReplay : UserAction
  object BlackPlayerClicked : UserAction
  object WhitePlayerClicked : UserAction
  object PlayerDetailsDialogDismissed : UserAction
  object ChatDialogDismiss : UserAction
  object KOMoveDialogDismiss : UserAction
  class ChatSend(val message: String) : UserAction
  object OpenInBrowser : UserAction
  object DownloadSGF : UserAction
  object OpponentUndoRequestAccepted : UserAction
  object OpponentUndoRequestRejected : UserAction
  object UserUndoDialogConfirm : UserAction
  object UserUndoDialogDismiss : UserAction
  object ConditionalCurrentPositionSelected : UserAction
  class ConditionalMoveSelected(val path: List<Cell>) : UserAction
  class ConditionalMovesUnfolded(val path: List<Cell>) : UserAction
  object PlannerExit : UserAction
  object DiscardChangesDialogConfirm : UserAction
  object DiscardChangesDialogDismiss : UserAction
  object RemovalDialogConfirm : UserAction
  object RemovalDialogDismiss : UserAction
  object ReplyChangeDialogConfirm : UserAction
  object ReplyChangeDialogDismiss : UserAction
  object SaveFailedDialogDismiss : UserAction
  object PlannerClosedDialogDismiss : UserAction
}

data class TimerDetails(
  val whiteClock: PlayerClock?,
  val blackClock: PlayerClock?,
  val whitePercentage: Int,
  val blackPercentage: Int,
  val whiteFaded: Boolean,
  val blackFaded: Boolean,
  val whiteStartTimer: Long?,
  val blackStartTimer: Long?,
  val timeLeft: Long,
)

data class PendingMove(
  val cell: Cell,
  val moveNo: Int,
  val attempt: Int,
)

sealed interface Event {
  object PlayStoneSound : Event
  class NavigateToGame(val game: Game) : Event
  class OpenURL(val url: String) : Event
}
