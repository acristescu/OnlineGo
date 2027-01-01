package io.zenandroid.onlinego.data.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.zenandroid.onlinego.data.model.AppTheme
import io.zenandroid.onlinego.data.model.BoardTheme
import io.zenandroid.onlinego.data.model.UserSettings
import io.zenandroid.onlinego.data.model.ogs.Speed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class SettingsRepository(
  private val dataStore: DataStore<Preferences>,
  private val applicationScope: CoroutineScope
) {

  var cachedUserSettings: UserSettings = UserSettings()
    private set

  companion object {
    private val APP_THEME = stringPreferencesKey("app_theme")
    private val BOARD_THEME = stringPreferencesKey("board_theme")
    private val SHOW_RANKS = booleanPreferencesKey("show_ranks")
    private val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
    private val SOUND = booleanPreferencesKey("sound")
    private val GRAPH_BY_GAMES = booleanPreferencesKey("graph_by_games")

    private val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")

    private val SEARCH_GAME_SMALL = booleanPreferencesKey("SEARCH_GAME_SMALL")
    private val SEARCH_GAME_MEDIUM = booleanPreferencesKey("SEARCH_GAME_MEDIUM")
    private val SEARCH_GAME_LARGE = booleanPreferencesKey("SEARCH_GAME_LARGE")
    private val SEARCH_GAME_SPEEDS = stringPreferencesKey("SEARCH_GAME_SPEEDS")

    private val COMPLETED_TUTORIALS_KEY = stringSetPreferencesKey("COMPLETED_TUTORIALS_KEY")
    private val WATCHED_AUTOMATIC_MOVES_KEY = stringSetPreferencesKey("WATCHED_AUTOMATIC_MOVES_KEY")
    private val AI_GAME_STATE_KEY = stringPreferencesKey("AIGAME_STATE_KEY")
    private val OGS_EBI_KEY = stringPreferencesKey("OGS_EBI")
    private val NEW_CHALLENGE_PARAMS_KEY = stringPreferencesKey("PARAMS")
    private val FACE_TO_FACE_HISTORY_KEY = stringPreferencesKey("FACE_TO_FACE_HISTORY_KEY")
    private val FACE_TO_FACE_BOARD_SIZE_KEY = stringPreferencesKey("FACE_TO_FACE_BOARD_SIZE_KEY")
    private val FACE_TO_FACE_HANDICAP_KEY = intPreferencesKey("FACE_TO_FACE_HANDICAP_KEY")
  }

  init {
    applicationScope.launch(Dispatchers.IO) {
      val prefs = dataStore.data.first()

      cachedUserSettings = UserSettings(
        theme = AppTheme.fromStoredValue(prefs[APP_THEME]),
        boardTheme = BoardTheme.entries.find {
          it.name == (prefs[BOARD_THEME] ?: BoardTheme.WOOD.name)
        }
          ?: BoardTheme.WOOD,
        showRanks = prefs[SHOW_RANKS] ?: true,
        showCoordinates = prefs[SHOW_COORDINATES] ?: false,
        soundEnabled = prefs[SOUND] ?: true,
        graphByGames = prefs[GRAPH_BY_GAMES] ?: false
      )
    }
  }

  val appThemeFlow: Flow<AppTheme> = dataStore.data
    .map { prefs -> AppTheme.fromStoredValue(prefs[APP_THEME]) }

  suspend fun setAppTheme(theme: AppTheme) {
    dataStore.edit { it[APP_THEME] = theme.storedValue }
  }

  val boardThemeFlow: Flow<BoardTheme> = dataStore.data
    .map { prefs ->
      val raw = prefs[BOARD_THEME] ?: BoardTheme.WOOD.name
      BoardTheme.entries.find { it.name == raw } ?: BoardTheme.WOOD
    }

  suspend fun setBoardTheme(theme: BoardTheme) {
    dataStore.edit { it[BOARD_THEME] = theme.name }
  }

  val showRanksFlow: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SHOW_RANKS] ?: true }

  suspend fun setShowRanks(value: Boolean) {
    dataStore.edit { it[SHOW_RANKS] = value }
  }

  val showCoordinatesFlow: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SHOW_COORDINATES] ?: false }

  suspend fun setShowCoordinates(value: Boolean) {
    dataStore.edit { it[SHOW_COORDINATES] = value }
  }

  val soundFlow: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SOUND] ?: true }

  suspend fun setSound(value: Boolean) {
    dataStore.edit { it[SOUND] = value }
  }

  val graphByGamesFlow: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[GRAPH_BY_GAMES] ?: false }

  suspend fun setGraphByGames(value: Boolean) {
    dataStore.edit { it[GRAPH_BY_GAMES] = value }
  }

  val hasCompletedOnboardingFlow: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[HAS_COMPLETED_ONBOARDING] ?: false }

  suspend fun setHasCompletedOnboarding(value: Boolean) {
    dataStore.edit { it[HAS_COMPLETED_ONBOARDING] = value }
  }

  val searchGameSmall: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SEARCH_GAME_SMALL] ?: true }

  val searchGameMedium: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SEARCH_GAME_MEDIUM] ?: false }

  val searchGameLarge: Flow<Boolean> = dataStore.data
    .map { prefs -> prefs[SEARCH_GAME_LARGE] ?: false }

  val searchGameSpeeds: Flow<List<Speed>> = dataStore.data
    .map { prefs -> prefs[SEARCH_GAME_SPEEDS] ?: "BLITZ,RAPID,LIVE" }
    .map { list ->
      list.split(",")
        .filter { it.isNotBlank() }
        .map {
          Speed.valueOf(it.trim())
        }
    }

  suspend fun setSearchGameSmall(value: Boolean) {
    dataStore.edit { it[SEARCH_GAME_SMALL] = value }
  }

  suspend fun setSearchGameMedium(value: Boolean) {
    dataStore.edit { it[SEARCH_GAME_MEDIUM] = value }
  }

  suspend fun setSearchGameLarge(value: Boolean) {
    dataStore.edit { it[SEARCH_GAME_LARGE] = value }
  }

  suspend fun setSearchGameSpeeds(speeds: List<Speed>) {
    dataStore.edit { it[SEARCH_GAME_SPEEDS] = speeds.joinToString { it.toString() } }
  }

  val completedTutorialsFlow: Flow<Set<String>> = dataStore.data
    .map { prefs ->
      prefs[COMPLETED_TUTORIALS_KEY] ?: emptySet()
    }

  suspend fun setCompletedTutorials(completed: Set<String>) {
    dataStore.edit { it[COMPLETED_TUTORIALS_KEY] = completed }
  }

  fun watchedAutomaticMovesFlow(gameId: Long): Flow<Set<Int>> =
    dataStore.data.map { prefs ->
      prefs[WATCHED_AUTOMATIC_MOVES_KEY].orEmpty()
        .filter { it.startsWith("$gameId:") }
        .map { it.substringAfter(':').toInt() }
        .toSet()
    }

  suspend fun setWatchedAutomaticMoves(gameId: Long, moveNumbers: Set<Int>) {
    dataStore.edit { prefs ->
      val otherGames = prefs[WATCHED_AUTOMATIC_MOVES_KEY].orEmpty().filterNot { it.startsWith("$gameId:") }
      prefs[WATCHED_AUTOMATIC_MOVES_KEY] = otherGames.toSet() + moveNumbers.map { "$gameId:$it" }
    }
  }

  val aiGameStateFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[AI_GAME_STATE_KEY] }

  suspend fun setAiGameState(value: String) {
    dataStore.edit { it[AI_GAME_STATE_KEY] = value }
  }

  val ogsEbiFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[OGS_EBI_KEY] }

  suspend fun setOgsEbi(value: String) {
    dataStore.edit { it[OGS_EBI_KEY] = value }
  }

  val newChallengeParamsFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[NEW_CHALLENGE_PARAMS_KEY] }

  suspend fun setNewChallengeParams(value: String) {
    dataStore.edit { it[NEW_CHALLENGE_PARAMS_KEY] = value }
  }

  val faceToFaceHistoryFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[FACE_TO_FACE_HISTORY_KEY] }
  val faceToFaceBoardSizeFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[FACE_TO_FACE_BOARD_SIZE_KEY] }
  val faceToFaceHandicapFlow: Flow<Int?> = dataStore.data.map { prefs -> prefs[FACE_TO_FACE_HANDICAP_KEY] }

  suspend fun setFaceToFaceGame(history: String, boardSize: String, handicap: Int) {
    dataStore.edit {
      it[FACE_TO_FACE_HISTORY_KEY] = history
      it[FACE_TO_FACE_BOARD_SIZE_KEY] = boardSize
      it[FACE_TO_FACE_HANDICAP_KEY] = handicap
    }
  }
}
