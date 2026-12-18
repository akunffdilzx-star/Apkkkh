package com.example.games.drawguess

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.PartyWordBank

enum class DrawGuessMode(val label: String) {
    INDIVIDUAL("Individu"),
    TWO_TEAMS("2 Tim (Aurora vs Neon)")
}

enum class DrawPhase {
    HANDOFF_TO_PROMPT,
    CHOOSE_PROMPT,
    HANDOFF_TO_DRAWER,
    DRAWING,
    WAIT_FOR_ALL_DRAWERS,
    GUESSING,
    DRAWING_RESULT,
    ROUND_RESULT,
    FINAL_RESULTS
}

data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float
)

data class DrawPlayer(
    val name: String,
    val teamIndex: Int, // 0 = Tim Aurora, 1 = Tim Neon
    val score: Int = 0
)

data class CompletedDrawing(
    val drawerIndex: Int,
    val drawerName: String,
    val secretPrompt: String,
    val strokes: List<DrawStroke>
)

data class DrawGuessState(
    val mode: DrawGuessMode,
    val players: List<DrawPlayer>,
    val totalRounds: Int = 15,
    val currentRound: Int = 1,
    val phase: DrawPhase = DrawPhase.HANDOFF_TO_PROMPT,
    // Step 1: Every player picks a word
    val promptPickerIndex: Int = 0,
    val promptChoices: List<String> = emptyList(),
    val playerPrompts: Map<Int, String> = emptyMap(),
    // Step 2: Every player draws (50s each), waiting for all players to finish before guessing
    val drawerIndex: Int = 0,
    val currentStrokes: List<DrawStroke> = emptyList(),
    val drawingSecondsLeft: Int = DrawGuessEngine.DRAW_DURATION_SECONDS,
    val completedDrawings: List<CompletedDrawing> = emptyList(),
    // Step 3: Guessing phase (40s per drawing, shows drawing + creator name, blocks creator)
    val guessingDrawingIndex: Int = 0,
    val guessingSecondsLeft: Int = DrawGuessEngine.GUESS_DURATION_SECONDS,
    val selectedGuesserIndex: Int = 0,
    val guessInput: String = "",
    val errorMessage: String? = null,
    val guessedByPlayerName: String? = null,
    val roundPointsAwarded: Int = 0,
    val usedPrompts: Set<String> = emptySet()
) {
    val promptPicker: DrawPlayer get() = players[promptPickerIndex]
    val drawer: DrawPlayer get() = players[drawerIndex]
    val currentPromptForDrawer: String get() = playerPrompts[drawerIndex].orEmpty()

    val currentGuessDrawing: CompletedDrawing?
        get() = completedDrawings.getOrNull(guessingDrawingIndex)

    val activeDrawerIndexForGuess: Int
        get() = currentGuessDrawing?.drawerIndex ?: drawerIndex

    val eligibleGuessers: List<IndexedValue<DrawPlayer>>
        get() {
            val activeDrawerIdx = activeDrawerIndexForGuess
            val drawerTeam = players.getOrNull(activeDrawerIdx)?.teamIndex ?: 0
            return players.withIndex().filter { (idx, p) ->
                when (mode) {
                    DrawGuessMode.INDIVIDUAL -> idx != activeDrawerIdx
                    DrawGuessMode.TWO_TEAMS -> p.teamIndex != drawerTeam
                }
            }
        }
}

object DrawGuessEngine {
    const val DRAW_DURATION_SECONDS = 50
    const val GUESS_DURATION_SECONDS = 40

    fun normalizeGuess(input: String): String {
        return input.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
    }

    fun isGuessMatch(guess: String, secret: String): Boolean {
        val g = normalizeGuess(guess)
        val s = normalizeGuess(secret)
        return g.isNotEmpty() && g == s
    }

    fun createInitialState(
        playerNames: List<String>,
        mode: DrawGuessMode,
        totalRounds: Int = 15
    ): DrawGuessState {
        val players = playerNames.mapIndexed { idx, name ->
            DrawPlayer(name = name, teamIndex = idx % 2, score = 0)
        }
        val choices = pickPromptChoices(emptySet())
        return DrawGuessState(
            mode = mode,
            players = players,
            totalRounds = totalRounds,
            currentRound = 1,
            phase = DrawPhase.HANDOFF_TO_PROMPT,
            promptPickerIndex = 0,
            promptChoices = choices
        )
    }

    fun pickPromptChoices(used: Set<String>): List<String> {
        val remaining = PartyWordBank.drawPromptItems.filterNot { it.word in used }
        val pool = if (remaining.size >= 3) remaining else PartyWordBank.drawPromptItems
        val shuffled = pool.shuffled()
        val picked = mutableListOf<PartyWordBank.DrawPromptItem>()
        val usedCats = mutableSetOf<String>()
        for (item in shuffled) {
            if (picked.size == 3) break
            if (item.category !in usedCats) {
                picked += item
                usedCats += item.category
            }
        }
        if (picked.size < 3) {
            for (item in shuffled) {
                if (picked.size == 3) break
                if (picked.none { it.word == item.word }) picked += item
            }
        }
        return picked.map { it.word }
    }

    fun selectPromptForCurrentPlayer(state: DrawGuessState, prompt: String): DrawGuessState {
        val updatedPrompts = state.playerPrompts + (state.promptPickerIndex to prompt)
        val updatedUsed = state.usedPrompts + prompt
        val nextPicker = state.promptPickerIndex + 1

        return if (nextPicker < state.players.size) {
            state.copy(
                playerPrompts = updatedPrompts,
                usedPrompts = updatedUsed,
                promptPickerIndex = nextPicker,
                promptChoices = pickPromptChoices(updatedUsed),
                phase = DrawPhase.HANDOFF_TO_PROMPT
            )
        } else {
            // All players have selected a secret word -> begin 50s drawing phase starting from Player 0
            state.copy(
                playerPrompts = updatedPrompts,
                usedPrompts = updatedUsed,
                drawerIndex = 0,
                currentStrokes = emptyList(),
                drawingSecondsLeft = DRAW_DURATION_SECONDS,
                completedDrawings = emptyList(),
                phase = DrawPhase.HANDOFF_TO_DRAWER
            )
        }
    }

    fun startDrawingForCurrentPlayer(state: DrawGuessState): DrawGuessState {
        return state.copy(
            phase = DrawPhase.DRAWING,
            currentStrokes = emptyList(),
            drawingSecondsLeft = DRAW_DURATION_SECONDS
        )
    }

    fun finishCurrentPlayerDrawing(state: DrawGuessState): DrawGuessState {
        val finishedDrawing = CompletedDrawing(
            drawerIndex = state.drawerIndex,
            drawerName = state.drawer.name,
            secretPrompt = state.currentPromptForDrawer,
            strokes = state.currentStrokes
        )
        val updatedDrawings = state.completedDrawings + finishedDrawing
        val allFinished = updatedDrawings.size >= state.players.size

        return if (!allFinished) {
            // Wait for remaining players to finish drawing or time out before guessing starts
            state.copy(
                completedDrawings = updatedDrawings,
                currentStrokes = emptyList(),
                phase = DrawPhase.WAIT_FOR_ALL_DRAWERS
            )
        } else {
            // All players finished drawing -> enter 40s Guessing Phase for the 1st drawing
            val firstDrawing = updatedDrawings.first()
            val firstEligible = findFirstEligibleGuesser(state.players, firstDrawing.drawerIndex, state.mode)
            state.copy(
                completedDrawings = updatedDrawings,
                currentStrokes = emptyList(),
                guessingDrawingIndex = 0,
                guessingSecondsLeft = GUESS_DURATION_SECONDS,
                selectedGuesserIndex = firstEligible,
                guessInput = "",
                errorMessage = null,
                guessedByPlayerName = null,
                roundPointsAwarded = 0,
                phase = DrawPhase.GUESSING
            )
        }
    }

    fun proceedToNextDrawer(state: DrawGuessState): DrawGuessState {
        val nextDrawer = state.drawerIndex + 1
        if (nextDrawer >= state.players.size) {
            val firstDrawing = state.completedDrawings.firstOrNull()
            val firstEligible = if (firstDrawing != null) {
                findFirstEligibleGuesser(state.players, firstDrawing.drawerIndex, state.mode)
            } else 0
            return state.copy(
                guessingDrawingIndex = 0,
                guessingSecondsLeft = GUESS_DURATION_SECONDS,
                selectedGuesserIndex = firstEligible,
                guessInput = "",
                errorMessage = null,
                phase = DrawPhase.GUESSING
            )
        }
        return state.copy(
            drawerIndex = nextDrawer,
            currentStrokes = emptyList(),
            drawingSecondsLeft = DRAW_DURATION_SECONDS,
            phase = DrawPhase.HANDOFF_TO_DRAWER
        )
    }

    fun submitGuess(state: DrawGuessState, guesserIndex: Int, guess: String): DrawGuessState {
        val drawing = state.currentGuessDrawing ?: return state
        if (guesserIndex == drawing.drawerIndex) {
            return state.copy(errorMessage = "Pembuat gambar (${drawing.drawerName}) tidak boleh menebak gambar sendiri.")
        }
        if (state.mode == DrawGuessMode.TWO_TEAMS &&
            state.players[guesserIndex].teamIndex == state.players[drawing.drawerIndex].teamIndex
        ) {
            return state.copy(errorMessage = "Dalam mode 2 Tim, hanya tim lawan yang boleh menebak.")
        }
        if (guess.isBlank()) {
            return state.copy(errorMessage = "Masukkan tebakan terlebih dahulu.")
        }
        if (!isGuessMatch(guess, drawing.secretPrompt)) {
            return state.copy(
                guessInput = "",
                errorMessage = "Belum tepat! Coba lagi."
            )
        }

        val pts = 100 + (state.guessingSecondsLeft * 2)
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            when (idx) {
                guesserIndex -> p.copy(score = p.score + pts)
                drawing.drawerIndex -> p.copy(score = p.score + (pts / 2))
                else -> p
            }
        }
        return state.copy(
            players = updatedPlayers,
            phase = DrawPhase.DRAWING_RESULT,
            guessedByPlayerName = state.players[guesserIndex].name,
            roundPointsAwarded = pts,
            errorMessage = null
        )
    }

    fun handleGuessTimeout(state: DrawGuessState): DrawGuessState {
        return state.copy(
            guessingSecondsLeft = 0,
            phase = DrawPhase.DRAWING_RESULT,
            guessedByPlayerName = null,
            roundPointsAwarded = 0,
            errorMessage = null
        )
    }

    fun advanceAfterDrawingResult(state: DrawGuessState): DrawGuessState {
        val nextGuessIdx = state.guessingDrawingIndex + 1
        return if (nextGuessIdx < state.completedDrawings.size) {
            val nextDrawing = state.completedDrawings[nextGuessIdx]
            val firstEligible = findFirstEligibleGuesser(state.players, nextDrawing.drawerIndex, state.mode)
            state.copy(
                guessingDrawingIndex = nextGuessIdx,
                guessingSecondsLeft = GUESS_DURATION_SECONDS,
                selectedGuesserIndex = firstEligible,
                guessInput = "",
                errorMessage = null,
                guessedByPlayerName = null,
                roundPointsAwarded = 0,
                phase = DrawPhase.GUESSING
            )
        } else {
            state.copy(phase = DrawPhase.ROUND_RESULT)
        }
    }

    fun advanceRound(state: DrawGuessState): DrawGuessState {
        if (state.currentRound >= state.totalRounds) {
            return state.copy(phase = DrawPhase.FINAL_RESULTS)
        }
        val nextChoices = pickPromptChoices(state.usedPrompts)
        return state.copy(
            currentRound = state.currentRound + 1,
            phase = DrawPhase.HANDOFF_TO_PROMPT,
            promptPickerIndex = 0,
            promptChoices = nextChoices,
            playerPrompts = emptyMap(),
            drawerIndex = 0,
            currentStrokes = emptyList(),
            drawingSecondsLeft = DRAW_DURATION_SECONDS,
            completedDrawings = emptyList(),
            guessingDrawingIndex = 0,
            guessingSecondsLeft = GUESS_DURATION_SECONDS,
            guessedByPlayerName = null,
            roundPointsAwarded = 0,
            guessInput = "",
            errorMessage = null
        )
    }

    private fun findFirstEligibleGuesser(
        players: List<DrawPlayer>,
        drawerIdx: Int,
        mode: DrawGuessMode
    ): Int {
        return players.indices.firstOrNull { idx ->
            when (mode) {
                DrawGuessMode.INDIVIDUAL -> idx != drawerIdx
                DrawGuessMode.TWO_TEAMS -> players[idx].teamIndex != players[drawerIdx].teamIndex
            }
        } ?: 0
    }
}
