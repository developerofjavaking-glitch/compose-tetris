package com.jetgame.tetris.logic

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jetgame.tetris.logic.Spirit.Companion.Empty
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min


class GameViewModel internal constructor(
    private val playSound: (Boolean, SoundType) -> Unit
) : ViewModel() {

    constructor() : this({ isMute, sound -> SoundUtil.play(isMute, sound) })

    private val _viewState: MutableState<ViewState> = mutableStateOf(ViewState())
    val viewState: State<ViewState> = _viewState

    private val stateMutex = Mutex()
    private var animationJob: Job? = null

    fun dispatch(action: Action) {
        viewModelScope.launch {
            stateMutex.withLock {
                val state = _viewState.value
                val nextState = reduce(state, action)
                emit(nextState)
            }
        }
    }

    private fun reduce(state: ViewState, action: Action): ViewState {
        return when (action) {
            Action.Reset -> {
                when (state.gameStatus) {
                    GameStatus.ScreenClearing -> state
                    GameStatus.Onboard, GameStatus.GameOver -> {
                        animationJob?.cancel()
                        playSound(state.isMute, SoundType.Start)
                        val reserve = generateSpiritReverse(state.matrix)
                        ViewState(
                            spirit = reserve.first(),
                            spiritReserve = reserve.drop(1),
                            matrix = state.matrix,
                            gameStatus = GameStatus.Running,
                            isMute = state.isMute
                        )
                    }
                    else -> {
                        startClearScreen(
                            state = state.copy(spirit = Empty),
                            targetStatus = GameStatus.Onboard,
                            resetScore = true
                        )
                    }
                }
            }

            Action.Pause -> {
                if (state.isRuning) state.copy(gameStatus = GameStatus.Paused) else state
            }

            Action.Resume -> {
                if (state.isPaused) state.copy(gameStatus = GameStatus.Running) else state
            }

            is Action.Move -> {
                if (!state.isRuning || state.spirit == Empty) return state
                val offset = action.direction.toOffset()
                val spirit = state.spirit.moveBy(offset)
                if (spirit.isValidInMatrix(state.bricks, state.matrix)) {
                    playSound(state.isMute, SoundType.Move)
                    state.copy(spirit = spirit)
                } else {
                    state
                }
            }

            Action.Rotate -> {
                if (!state.isRuning || state.spirit == Empty) return state
                val rotated = state.spirit.rotate()
                if (rotated == state.spirit) return state
                val spirit = rotated.adjustOffset(state.matrix)
                if (spirit.isValidInMatrix(state.bricks, state.matrix)) {
                    playSound(state.isMute, SoundType.Rotate)
                    state.copy(spirit = spirit)
                } else {
                    state
                }
            }

            Action.Drop -> {
                if (!state.isRuning || state.spirit == Empty) return state
                playSound(state.isMute, SoundType.Drop)
                var i = 0
                while (state.spirit.moveBy(0 to ++i).isValidInMatrix(state.bricks, state.matrix)) {
                    // Find lowest valid position
                }
                val droppedSpirit = state.spirit.moveBy(0 to i - 1)
                lockSpiritAndAdvance(state.copy(spirit = droppedSpirit))
            }

            Action.GameTick -> {
                if (!state.isRuning) return state

                if (state.spirit == Empty) {
                    val reserve = state.spiritReserve.takeIf { it.isNotEmpty() }
                        ?: generateSpiritReverse(state.matrix)
                    val next = reserve.first()
                    return if (next.isValidInMatrix(state.bricks, state.matrix)) {
                        state.copy(spirit = next, spiritReserve = reserve.drop(1))
                    } else {
                        startClearScreen(
                            state = state.copy(spirit = Empty),
                            targetStatus = GameStatus.GameOver,
                            resetScore = false
                        )
                    }
                }

                // Spirit continues falling
                val fallingSpirit = state.spirit.moveBy(Direction.Down.toOffset())
                if (fallingSpirit.isValidInMatrix(state.bricks, state.matrix)) {
                    return state.copy(spirit = fallingSpirit)
                }

                // Spirit cannot move down further: lock or trigger GameOver
                lockSpiritAndAdvance(state)
            }

            Action.Mute -> state.copy(isMute = !state.isMute)
        }
    }

    private fun lockSpiritAndAdvance(state: ViewState): ViewState {
        if (!state.spirit.isValidInMatrix(state.bricks, state.matrix) ||
            state.spirit.location.any { it.y < 0 }
        ) {
            return startClearScreen(
                state = state.copy(spirit = Empty),
                targetStatus = GameStatus.GameOver,
                resetScore = false
            )
        }

        val (updatedBricks, clearedLines) = updateBricks(
            state.bricks,
            state.spirit,
            matrix = state.matrix
        )
        val (noClear, clearing, cleared) = updatedBricks
        val remainingReserve = state.spiritReserve - state.spiritNext
        val nextReserve = remainingReserve.takeIf { it.isNotEmpty() }
            ?: generateSpiritReverse(state.matrix)
        val nextSpirit = state.spiritNext.takeIf { it != Empty } ?: nextReserve.first()
        val finalReserve = if (state.spiritNext != Empty) nextReserve else nextReserve.drop(1)

        val newState = state.copy(
            spirit = nextSpirit,
            spiritReserve = finalReserve,
            score = state.score + calculateScore(clearedLines) +
                    if (state.spirit != Empty) ScoreEverySpirit else 0,
            line = state.line + clearedLines
        )

        if (clearedLines != 0) {
            playSound(state.isMute, SoundType.Clean)
            animationJob?.cancel()
            animationJob = viewModelScope.launch {
                repeat(5) { step ->
                    stateMutex.withLock {
                        if (_viewState.value.gameStatus != GameStatus.LineClearing) return@launch
                        emit(
                            _viewState.value.copy(
                                gameStatus = GameStatus.LineClearing,
                                spirit = Empty,
                                bricks = if (step % 2 == 0) noClear else clearing
                            )
                        )
                    }
                    delay(100)
                }
                stateMutex.withLock {
                    val current = _viewState.value
                    if (current.gameStatus != GameStatus.LineClearing) return@launch
                    val settled = newState.copy(
                        bricks = cleared,
                        isMute = current.isMute
                    )
                    if (nextSpirit.isValidInMatrix(cleared, settled.matrix)) {
                        emit(settled.copy(gameStatus = GameStatus.Running))
                    } else {
                        emit(
                            startClearScreen(
                                state = settled.copy(spirit = Empty),
                                targetStatus = GameStatus.GameOver,
                                resetScore = false
                            )
                        )
                    }
                }
            }
            return state.copy(gameStatus = GameStatus.LineClearing)
        }

        return if (nextSpirit.isValidInMatrix(noClear, state.matrix)) {
            newState.copy(bricks = noClear)
        } else {
            startClearScreen(
                state = newState.copy(bricks = noClear, spirit = Empty),
                targetStatus = GameStatus.GameOver,
                resetScore = false
            )
        }
    }

    private fun startClearScreen(
        state: ViewState,
        targetStatus: GameStatus,
        resetScore: Boolean
    ): ViewState {
        animationJob?.cancel()
        playSound(state.isMute, SoundType.Start)
        val xRange = 0 until state.matrix.first
        val baseBricks = state.bricks
        animationJob = viewModelScope.launch {
            for (y in state.matrix.second downTo 0) {
                stateMutex.withLock {
                    val current = _viewState.value
                    if (current.gameStatus != GameStatus.ScreenClearing) return@launch
                    emit(
                        current.copy(
                            gameStatus = GameStatus.ScreenClearing,
                            spirit = Empty,
                            bricks = baseBricks + Brick.of(xRange, y until current.matrix.second)
                        )
                    )
                }
                delay(40)
            }
            for (y in 0..state.matrix.second) {
                stateMutex.withLock {
                    val current = _viewState.value
                    if (current.gameStatus != GameStatus.ScreenClearing) return@launch
                    emit(
                        current.copy(
                            gameStatus = GameStatus.ScreenClearing,
                            bricks = Brick.of(xRange, y until current.matrix.second),
                            spirit = Empty
                        )
                    )
                }
                delay(40)
            }
            stateMutex.withLock {
                val current = _viewState.value
                if (current.gameStatus != GameStatus.ScreenClearing) return@launch
                emit(
                    if (resetScore) {
                        ViewState(
                            matrix = current.matrix,
                            gameStatus = targetStatus,
                            isMute = current.isMute
                        )
                    } else {
                        current.copy(
                            bricks = emptyList(),
                            spirit = Empty,
                            gameStatus = targetStatus
                        )
                    }
                )
            }
        }
        return state.copy(gameStatus = GameStatus.ScreenClearing, spirit = Empty)
    }

    private fun emit(state: ViewState) {
        _viewState.value = state
    }

    /**
     * Return a [Triple] to store clear-info for bricks:
     * - [Triple.first]:  Bricks before line clearing (Current bricks plus Spirit)
     * - [Triple.second]: Bricks after line cleared but not offset (bricks minus lines should be cleared)
     * - [Triple.third]: Bricks after line cleared (after bricks offset)
     */
    private fun updateBricks(
        curBricks: List<Brick>,
        spirit: Spirit,
        matrix: Pair<Int, Int>
    ): Pair<Triple<List<Brick>, List<Brick>, List<Brick>>, Int> {
        val bricks = (curBricks + Brick.of(spirit))
        val map = mutableMapOf<Float, MutableSet<Float>>()
        bricks.forEach {
            map.getOrPut(it.location.y) {
                mutableSetOf()
            }.add(it.location.x)
        }
        var clearing = bricks
        var cleared = bricks
        val clearLines = map.entries.sortedBy { it.key }
            .filter { it.value.size == matrix.first }.map { it.key }
            .onEach { line ->
                //clear line
                clearing = clearing.filter { it.location.y != line }
                //clear line and then offset brick
                cleared = cleared.filter { it.location.y != line }
                    .map { if (it.location.y < line) it.offsetBy(0 to 1) else it }

            }

        return Triple(bricks, clearing, cleared) to clearLines.size
    }

    data class ViewState(
        val bricks: List<Brick> = emptyList(),
        val spirit: Spirit = Empty,
        val spiritReserve: List<Spirit> = emptyList(),
        val matrix: Pair<Int, Int> = MatrixWidth to MatrixHeight,
        val gameStatus: GameStatus = GameStatus.Onboard,
        val score: Int = 0,
        val line: Int = 0,
        val isMute: Boolean = false,
    ) {
        val level: Int
            get() = min(10, 1 + line / 20)

        val spiritNext: Spirit
            get() = spiritReserve.firstOrNull() ?: Empty

        val isPaused
            get() = gameStatus == GameStatus.Paused

        val isRuning
            get() = gameStatus == GameStatus.Running
    }

}

sealed interface Action {
    data class Move(val direction: Direction) : Action
    object Reset : Action
    object Pause : Action
    object Resume : Action
    object Rotate : Action
    object Drop : Action
    object GameTick : Action
    object Mute : Action
}

enum class GameStatus {
    Onboard, //游戏欢迎页
    Running, //游戏进行中
    LineClearing,// 消行动画中
    Paused,//游戏暂停
    ScreenClearing, //清屏动画中
    GameOver//游戏结束
}


private const val MatrixWidth = 12
private const val MatrixHeight = 24