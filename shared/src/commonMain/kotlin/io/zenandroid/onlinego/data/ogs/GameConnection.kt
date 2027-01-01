package io.zenandroid.onlinego.data.ogs

import co.touchlab.kermit.Logger
import io.zenandroid.onlinego.data.model.Cell
import io.zenandroid.onlinego.data.model.ConditionalMoveTree
import io.zenandroid.onlinego.data.model.ConditionalPlan
import io.zenandroid.onlinego.data.model.MoveTimes
import io.zenandroid.onlinego.data.model.local.Message
import io.zenandroid.onlinego.data.model.ogs.Chat
import io.zenandroid.onlinego.data.model.ogs.GameData
import io.zenandroid.onlinego.data.model.ogs.Phase
import io.zenandroid.onlinego.data.repositories.ChatRepository
import io.zenandroid.onlinego.gamelogic.Util
import io.zenandroid.onlinego.utils.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform.getKoin

private const val TAG = "GameConnection"

/**
 * Created by alex on 06/11/2017.
 */
class GameConnection(
  val userId: Long?,
  val gameId: Long,
  var includeChat: Boolean,
  gameDataFlow: Flow<GameData>,
  movesFlow: Flow<Move>,
  clockFlow: Flow<OGSClock>,
  phaseFlow: Flow<Phase>,
  removedStonesFlow: Flow<RemovedStones>,
  chatFlow: Flow<Chat>,
  undoRequestedFlow: Flow<UndoRequested>,
  removedStonesAcceptedFlow: Flow<RemovedStonesAccepted>,
  undoAcceptedFlow: Flow<UndoAccepted>,
  conditionalMovesFlow: Flow<ConditionalMovesUpdate>,
) : AutoCloseable {
  internal var refCount = 0

  private val socketService: OGSWebSocketService = getKoin().get()
  private val chatRepository: ChatRepository = getKoin().get()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _gameData = MutableSharedFlow<GameData>(extraBufferCapacity = 64)
  private val _moves = MutableSharedFlow<Move>(extraBufferCapacity = 64)
  private val _clock = MutableSharedFlow<OGSClock>(extraBufferCapacity = 64)
  private val _phase = MutableSharedFlow<Phase>(extraBufferCapacity = 64)
  private val _removedStones = MutableSharedFlow<RemovedStones>(extraBufferCapacity = 64)
  private val _undoRequested = MutableSharedFlow<UndoRequested>(extraBufferCapacity = 64)
  private val _removedStonesAccepted =
    MutableSharedFlow<RemovedStonesAccepted>(extraBufferCapacity = 64)
  private val _undoAccepted = MutableSharedFlow<UndoAccepted>(extraBufferCapacity = 64)
  private val _conditionalPlan = MutableStateFlow(ConditionalPlan())
  private val _moveTimes = MutableStateFlow(MoveTimes())

  val gameData: SharedFlow<GameData> = _gameData.asSharedFlow()
  val moves: SharedFlow<Move> = _moves.asSharedFlow()
  val clock: SharedFlow<OGSClock> = _clock.asSharedFlow()
  val phase: SharedFlow<Phase> = _phase.asSharedFlow()
  val removedStones: SharedFlow<RemovedStones> = _removedStones.asSharedFlow()
  val undoRequested: SharedFlow<UndoRequested> = _undoRequested.asSharedFlow()
  val removedStonesAccepted: SharedFlow<RemovedStonesAccepted> =
    _removedStonesAccepted.asSharedFlow()
  val undoAccepted: SharedFlow<UndoAccepted> = _undoAccepted.asSharedFlow()
  val conditionalPlan: StateFlow<ConditionalPlan> = _conditionalPlan.asStateFlow()
  val moveTimes: StateFlow<MoveTimes> = _moveTimes.asStateFlow()

  var gameAuth: String? = null

  init {
    scope.launch {
      gameDataFlow.collectWithRetry("gamedata") {
        gameAuth = it.auth
        _moveTimes.value = MoveTimes.of(it.moves)
        _gameData.emit(it)
      }
    }
    scope.launch {
      movesFlow.collectWithRetry("moves") { move ->
        val cell = Cell((move.move[0] as Double).toInt(), (move.move[1] as Double).toInt())
        _conditionalPlan.update { it.afterMove(move.move_number, cell) }
        _moveTimes.update { it.withMove(move.move_number, move.move) }
        _moves.emit(move)
      }
    }
    scope.launch { clockFlow.collectWithRetry("clock") { _clock.emit(it) } }
    scope.launch { phaseFlow.collectWithRetry("phase") { _phase.emit(it) } }
    scope.launch { removedStonesFlow.collectWithRetry("removed_stones") { _removedStones.emit(it) } }
    scope.launch {
      chatFlow.collectWithRetry("chat") {
        chatRepository.addMessage(Message.fromOGSMessage(it, gameId))
      }
    }
    scope.launch { undoRequestedFlow.collectWithRetry("undo_requested") { _undoRequested.emit(it) } }
    scope.launch {
      removedStonesAcceptedFlow.collectWithRetry("removed_stones_accepted") {
        _removedStonesAccepted.emit(
          it
        )
      }
    }
    scope.launch { undoAcceptedFlow.collectWithRetry("undo_accepted") { _undoAccepted.emit(it) } }
    scope.launch {
      conditionalMovesFlow.collectWithRetry("conditional_moves") { update ->
        if (update.player_id == null || update.player_id == userId) {
          _conditionalPlan.update { it.updatedFromServer(update.move_number, update.tree) }
        }
      }
    }
  }

  private suspend fun <T> Flow<T>.collectWithRetry(tag: String, action: suspend (T) -> Unit) {
    retry {
      Logger.e("$tag error ${it.message}", tag = TAG)
      CrashReporter.recordException(it)
      true
    }.collect { value ->
      action(value)
    }
  }

  override fun close() {
    socketService.release(this)
  }

  internal fun dispose() {
    scope.cancel()
  }

  fun submitMove(move: Cell) {
    val encodedMove = Util.getSGFCoordinates(move)
    socketService.emit("game/move") {
      "auth" - gameAuth
      "game_id" - gameId
      "player_id" - userId
      "move" - encodedMove
    }
  }

  fun setConditionalMoves(moveNumber: Int, tree: ConditionalMoveTree) {
    socketService.emit("game/conditional_moves/set") {
      "game_id" - gameId
      "move_number" - moveNumber
      "conditional_moves" - tree.encode()
    }
  }

  fun resign() {
    socketService.emit("game/resign") {
      "auth" - gameAuth
      "game_id" - gameId
      "player_id" - userId
    }
  }

  fun rejectRemovedStones() {
    socketService.emit("game/removed_stones/reject") {
      "auth" - gameAuth
      "game_id" - gameId
      "player_id" - userId
    }
  }

  fun submitRemovedStones(delta: Set<Cell>, removing: Boolean) {
    val sb = StringBuilder()
    delta.forEach { sb.append(Util.getSGFCoordinates(it)) }
    socketService.emit("game/removed_stones/set") {
      "auth" - gameAuth
      "game_id" - gameId
      "player_id" - userId
      "removed" - removing
      "stones" - sb.toString()
    }
  }

  fun acceptRemovedStones(removedSpots: Set<Cell>) {
    val stones = removedSpots
      .asSequence()
      .sortedWith(compareBy(Cell::y, Cell::x))
      .joinToString(separator = "") {
        Util.getSGFCoordinates(it)
      }
    socketService.emit("game/removed_stones/accept") {
      "auth" - gameAuth
      "game_id" - gameId
      "player_id" - userId
      "strict_seki_mode" - false
      "stones" - stones
    }
  }

  fun sendMessage(message: String, moveNumber: Int) {
    socketService.emit("game/chat") {
      "body" - message
      "game_id" - gameId
      "move_number" - moveNumber
      "type" - "main"
    }
  }

  fun acceptUndo(moveNo: Int) {
    socketService.emit("game/undo/accept") {
      "game_id" - gameId
      "move_number" - moveNo
      "player_id" - userId
    }
  }

  fun requestUndo(moveNo: Int) {
    socketService.emit("game/undo/request") {
      "game_id" - gameId
      "move_number" - moveNo
      "player_id" - userId
    }
  }

  fun abortGame() {
    socketService.emit("game/cancel") {
      "game_id" - gameId
      "player_id" - userId
    }
  }
}
