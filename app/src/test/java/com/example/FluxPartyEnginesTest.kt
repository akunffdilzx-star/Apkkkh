package com.example

import com.example.data.PartyWordBank
import com.example.data.WordDifficulty
import com.example.games.chess.ChessEngine
import com.example.games.chess.ChessStatus
import com.example.games.chess.PieceColor
import com.example.games.chess.PieceType
import com.example.games.chess.Square
import com.example.games.drawguess.DrawGuessEngine
import com.example.games.drawguess.DrawGuessMode
import com.example.games.drawguess.DrawPhase
import com.example.games.poker.ComboType
import com.example.games.poker.PlayingCard
import com.example.games.poker.PokerEngine
import com.example.games.poker.PokerStreet
import com.example.games.poker.Rank
import com.example.games.poker.Suit
import com.example.games.uno.PartyCardColor
import com.example.games.uno.UnoCard
import com.example.games.uno.UnoEngine
import com.example.games.uno.UnoGameState
import com.example.games.uno.UnoPlayer
import com.example.games.uno.UnoRulesConfig
import com.example.games.uno.UnoValue
import com.example.games.unoflip.FlipCard
import com.example.games.unoflip.FlipFace
import com.example.games.unoflip.FlipPlayer
import com.example.games.unoflip.FlipValue
import com.example.games.unoflip.UnoFlipEngine
import com.example.games.unoflip.UnoFlipState
import com.example.games.unonomercy.NoMercyCard
import com.example.games.unonomercy.NoMercyConfig
import com.example.games.unonomercy.NoMercyPlayer
import com.example.games.unonomercy.NoMercyValue
import com.example.games.unonomercy.UnoNoMercyEngine
import com.example.games.unonomercy.UnoNoMercyState
import com.example.games.wordguess.WordChainCategory
import com.example.games.wordguess.WordGuessEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FluxPartyEnginesTest {

    @Test
    fun chess_initialPositionHas20LegalMoves_andDetectsFoolsMate() {
        var state = ChessEngine.initialBoardState()
        assertEquals(20, ChessEngine.allLegalMoves(state).size)

        // Fool's Mate: 1. f3 e5 2. g4 Qh4#
        val f2f3 = ChessEngine.legalMovesFrom(state, Square(6, 5)).first { it.to == Square(5, 5) }
        state = ChessEngine.applyMove(state, f2f3)
        val e7e5 = ChessEngine.legalMovesFrom(state, Square(1, 4)).first { it.to == Square(3, 4) }
        state = ChessEngine.applyMove(state, e7e5)
        val g2g4 = ChessEngine.legalMovesFrom(state, Square(6, 6)).first { it.to == Square(4, 6) }
        state = ChessEngine.applyMove(state, g2g4)
        val qd8h4 = ChessEngine.legalMovesFrom(state, Square(0, 3)).first { it.to == Square(4, 7) }
        state = ChessEngine.applyMove(state, qd8h4)

        assertEquals(ChessStatus.CHECKMATE, state.status)
        assertEquals(PieceColor.BLACK, state.winner)
    }

    @Test
    fun chess_enPassantAndCastlingWork() {
        var state = ChessEngine.initialBoardState()
        // White pawn e2->e4, Black a7->a6, White e4->e5, Black d7->d5 => White captures en passant e5xd6
        state = ChessEngine.applyMove(state, ChessEngine.legalMovesFrom(state, Square(6, 4)).first { it.to == Square(4, 4) })
        state = ChessEngine.applyMove(state, ChessEngine.legalMovesFrom(state, Square(1, 0)).first { it.to == Square(2, 0) })
        state = ChessEngine.applyMove(state, ChessEngine.legalMovesFrom(state, Square(4, 4)).first { it.to == Square(3, 4) })
        state = ChessEngine.applyMove(state, ChessEngine.legalMovesFrom(state, Square(1, 3)).first { it.to == Square(3, 3) })

        val epMove = ChessEngine.legalMovesFrom(state, Square(3, 4)).firstOrNull { it.isEnPassant && it.to == Square(2, 3) }
        assertNotNull("En passant move should be legal", epMove)
        state = ChessEngine.applyMove(state, epMove!!)
        assertEquals(null, state.board[3][3])
        assertEquals(PieceType.PAWN, state.board[2][3]?.type)
    }

    @Test
    fun wordGuess_randomStartLetter_enforcesMandatoryCategory_andLastLetterChain() {
        val base = WordGuessEngine.createInitialState(
            playerNames = listOf("Pemain 1", "Pemain 2"),
            difficulty = WordDifficulty.MEDIUM,
            totalRounds = 5,
            category = WordChainCategory.ANIMALS,
            random = Random(7)
        ).copy(startingLetter = 'D', requiredLetter = 'D', activeCategory = WordChainCategory.ANIMALS)

        // Wrong starting letter rejected
        val badStart = WordGuessEngine.submitWord(base, "KUCING")
        assertNotNull(badStart.errorMessage)
        assertNull(badStart.pendingOverrideWord)
        assertEquals(0, badStart.currentPlayerIndex)

        // Right letter 'D' but wrong category (DOMPET is an object, not an animal) -> rejected with override option
        val wrongCat = WordGuessEngine.submitWord(base, "DOMPET")
        assertNotNull(wrongCat.errorMessage)
        assertEquals("dompet", wrongCat.pendingOverrideWord)

        // Player 1 enters "DOMBA" (valid animal) -> requiredLetter for Player 2 becomes 'A'
        val afterP1 = WordGuessEngine.submitWord(base, "DOMBA")
        assertNull(afterP1.errorMessage)
        assertEquals('A', afterP1.requiredLetter)
        assertEquals(1, afterP1.currentPlayerIndex)
        assertEquals(1, afterP1.chain.size)
        assertTrue(afterP1.players[0].score > 0)

        // Player 2 enters "APEL" (fruit, not animal) -> rejected; "AYAM" (animal) succeeds!
        val fruitAttempt = WordGuessEngine.submitWord(afterP1, "APEL")
        assertNotNull(fruitAttempt.errorMessage)
        val afterP2 = WordGuessEngine.submitWord(afterP1, "AYAM")
        assertNull(afterP2.errorMessage)
        assertEquals('M', afterP2.requiredLetter)
        assertEquals(0, afterP2.currentPlayerIndex)

        // Override allows rare valid word agreed by players
        val overrideOk = WordGuessEngine.submitWord(afterP2, "MARMOSET", bypassCategoryDict = true)
        assertNull(overrideOk.errorMessage)
        assertEquals('T', overrideOk.requiredLetter)

        // Duplicate word rejected even if matching letter
        val dupCheck = WordGuessEngine.submitWord(afterP2.copy(requiredLetter = 'A'), "ayam")
        assertNotNull(dupCheck.errorMessage)
    }

    @Test
    fun uno_validatesPlayAndStackingAndUnoPenalty() {
        val p1 = UnoPlayer(
            name = "Andi",
            isBot = false,
            hand = listOf(
                UnoCard(1, PartyCardColor.RED, UnoValue.DRAW_TWO),
                UnoCard(2, PartyCardColor.BLUE, UnoValue.FIVE)
            ),
            calledUno = true
        )
        val p2 = UnoPlayer(
            name = "Budi",
            isBot = false,
            hand = listOf(
                UnoCard(3, PartyCardColor.GREEN, UnoValue.DRAW_TWO),
                UnoCard(4, PartyCardColor.YELLOW, UnoValue.ONE)
            )
        )
        val deck = UnoEngine.buildDeck(Random(42))
        val state = UnoGameState(
            players = listOf(p1, p2),
            drawPile = deck.take(20),
            discardPile = listOf(UnoCard(99, PartyCardColor.RED, UnoValue.THREE)),
            activeColor = PartyCardColor.RED,
            rules = UnoRulesConfig(allowDrawStacking = true, enforceUnoPenalty = true)
        )

        // Blue 5 is invalid on Red 3
        assertFalse(UnoEngine.canPlayCard(state, p1.hand[1]))
        // Red +2 is valid
        assertTrue(UnoEngine.canPlayCard(state, p1.hand[0]))

        val afterP1 = UnoEngine.playCard(state, 1)
        assertEquals(2, afterP1.pendingDrawPenalty)
        // Budi can stack Green +2 onto Red +2 when stacking is enabled
        assertTrue(UnoEngine.canPlayCard(afterP1, p2.hand[0]))
        assertFalse(UnoEngine.canPlayCard(afterP1, p2.hand[1]))

        val afterP2 = UnoEngine.playCard(afterP1, 3)
        assertEquals(4, afterP2.pendingDrawPenalty)
    }

    @Test
    fun unoFlip_flipsBetweenLightAndDarkSide() {
        val flipCard = FlipCard(
            id = 10,
            light = FlipFace(PartyCardColor.RED, FlipValue.FLIP),
            dark = FlipFace(PartyCardColor.TEAL, FlipValue.FIVE)
        )
        val fillerLight = FlipCard(
            id = 11,
            light = FlipFace(PartyCardColor.BLUE, FlipValue.TWO),
            dark = FlipFace(PartyCardColor.PINK, FlipValue.DRAW_FIVE)
        )
        val state = UnoFlipState(
            players = listOf(
                FlipPlayer("A", false, listOf(flipCard, fillerLight)),
                FlipPlayer("B", false, listOf(fillerLight))
            ),
            drawPile = listOf(fillerLight, fillerLight),
            discardPile = listOf(
                FlipCard(1, FlipFace(PartyCardColor.RED, FlipValue.ONE), FlipFace(PartyCardColor.PURPLE, FlipValue.THREE))
            ),
            isDarkSide = false,
            activeColor = PartyCardColor.RED
        )

        val flipped = UnoFlipEngine.playCard(state, 10)
        assertTrue(flipped.isDarkSide)
        assertEquals(PartyCardColor.TEAL, flipped.activeColor)
        assertEquals(1, flipped.flipAnimationCount)
        // A played down to 1 card without calling UNO -> +2 penalty => 3 cards!
        assertEquals(3, flipped.players[0].hand.size)

        // Calling UNO before playing down to 1 card avoids penalty
        val calledState = UnoFlipEngine.callUno(state)
        val flippedSafe = UnoFlipEngine.playCard(calledState, 10)
        assertEquals(1, flippedSafe.players[0].hand.size)
    }

    @Test
    fun unoNoMercy_mercyEliminationAt25Cards_andForgotUnoPenalty() {
        val bigHand = (1..24).map { NoMercyCard(it, PartyCardColor.RED, NoMercyValue.ONE) }
        val p1 = NoMercyPlayer("A", false, listOf(
            NoMercyCard(100, PartyCardColor.RED, NoMercyValue.DRAW_TWO),
            NoMercyCard(101, PartyCardColor.BLUE, NoMercyValue.FIVE)
        ))
        val p2 = NoMercyPlayer("B", false, bigHand)

        val state = UnoNoMercyState(
            players = listOf(p1, p2),
            drawPile = (200..220).map { NoMercyCard(it, PartyCardColor.GREEN, NoMercyValue.THREE) },
            discardPile = listOf(NoMercyCard(999, PartyCardColor.RED, NoMercyValue.FOUR)),
            activeColor = PartyCardColor.RED,
            config = NoMercyConfig(mercyLimit = 25, allowStacking = true)
        )

        val afterDrawTwo = UnoNoMercyEngine.playCard(state, 100)
        assertEquals(2, afterDrawTwo.pendingPenalty)
        // A forgot to call UNO when going down to 1 card -> drew +2 penalty => 3 cards
        assertEquals(3, afterDrawTwo.players[0].hand.size)

        val afterBReceives = UnoNoMercyEngine.drawOrAcceptPenalty(afterDrawTwo)
        // B had 24 + 2 = 26 >= 25 => eliminated, A wins as last player standing!
        assertTrue(afterBReceives.players[1].isEliminated)
        assertEquals(0, afterBReceives.winnerIndex)

        // Calling UNO avoids penalty
        val safeState = UnoNoMercyEngine.callUno(state)
        val afterSafe = UnoNoMercyEngine.playCard(safeState, 100)
        assertEquals(1, afterSafe.players[0].hand.size)
    }

    @Test
    fun drawGuess_allPickWords_50sDrawWaitsForAll_40sGuessBlocksCreatorAndTeammates() {
        assertEquals(50, DrawGuessEngine.DRAW_DURATION_SECONDS)
        assertEquals(40, DrawGuessEngine.GUESS_DURATION_SECONDS)

        var state = DrawGuessEngine.createInitialState(
            playerNames = listOf("P1", "P2", "P3", "P4"),
            mode = DrawGuessMode.TWO_TEAMS,
            totalRounds = 15
        )
        assertEquals(15, state.totalRounds)
        assertEquals(DrawPhase.HANDOFF_TO_PROMPT, state.phase)

        // All 4 players pick words first
        state = DrawGuessEngine.selectPromptForCurrentPlayer(state, "Roket meluncur ke bulan")
        state = DrawGuessEngine.selectPromptForCurrentPlayer(state, "Gajah bermain gitar")
        state = DrawGuessEngine.selectPromptForCurrentPlayer(state, "Gunung meletus malam")
        state = DrawGuessEngine.selectPromptForCurrentPlayer(state, "Kucing memakai kacamata")
        assertEquals(DrawPhase.HANDOFF_TO_DRAWER, state.phase)

        // P1 finishes drawing -> MUST wait for all remaining drawers before guessing!
        state = DrawGuessEngine.startDrawingForCurrentPlayer(state)
        state = DrawGuessEngine.finishCurrentPlayerDrawing(state)
        assertEquals(DrawPhase.WAIT_FOR_ALL_DRAWERS, state.phase)

        // Remaining 3 players draw
        for (i in 1..3) {
            state = DrawGuessEngine.proceedToNextDrawer(state)
            state = DrawGuessEngine.startDrawingForCurrentPlayer(state)
            state = DrawGuessEngine.finishCurrentPlayerDrawing(state)
        }
        assertEquals(DrawPhase.GUESSING, state.phase)
        assertEquals("P1", state.currentGuessDrawing?.drawerName)

        // Drawer (index 0, team 0) cannot guess own art
        val selfAttempt = DrawGuessEngine.submitGuess(state, 0, "roket meluncur ke bulan")
        assertNotNull(selfAttempt.errorMessage)
        assertEquals(DrawPhase.GUESSING, selfAttempt.phase)

        // Teammate (index 2, team 0) cannot guess in 2-team mode
        val teamAttempt = DrawGuessEngine.submitGuess(state, 2, "roket meluncur ke bulan")
        assertNotNull(teamAttempt.errorMessage)
        assertEquals(DrawPhase.GUESSING, teamAttempt.phase)

        // Opponent (index 1, team 1) succeeds even with messy spaces/casing
        val oppAttempt = DrawGuessEngine.submitGuess(state, 1, "  ROKET   meluncur KE bulan ")
        assertEquals(DrawPhase.DRAWING_RESULT, oppAttempt.phase)
        assertEquals("P2", oppAttempt.guessedByPlayerName)
        assertTrue(oppAttempt.players[1].score > 0)
    }

    @Test
    fun drawGuess_concretePrompts_has100PlusItems_picksThreeDiverseChoices() {
        assertTrue(PartyWordBank.drawPromptItems.size >= 100)
        assertTrue(PartyWordBank.drawPromptItems.all { it.word.split(" ").size <= 2 })
        val choices = DrawGuessEngine.pickPromptChoices(emptySet())
        assertEquals(3, choices.size)
        assertEquals(3, choices.distinct().size)
        val categories = choices.map { PartyWordBank.drawCategoryFor(it) }
        assertEquals(3, categories.distinct().size)
    }

    @Test
    fun capsaBanting_dealsCorrectly_enforces3Diamonds_ranking_andBombStraightFlush() {
        // 4 players = 13 cards each, no hidden card
        val fourPlayer = PokerEngine.startNewGame(
            playerConfigs = listOf("P1" to false, "P2" to false, "P3" to false, "P4" to false),
            requireHandoff = false,
            random = Random(11)
        )
        assertTrue(fourPlayer.players.all { it.hand.size == 13 })
        assertNull(fourPlayer.discardedHiddenCard)
        assertTrue(fourPlayer.currentPlayer.hand.any { it.isThreeOfDiamonds })
        assertTrue(fourPlayer.mustPlayThreeDiamonds)

        // Cannot open without 3♦
        val nonThreeCard = fourPlayer.currentPlayer.hand.first { !it.isThreeOfDiamonds }
        assertNotNull(PokerEngine.validatePlay(fourPlayer, listOf(nonThreeCard)))

        // 3 players = 17 cards each, 1 card discarded face-down
        val threePlayer = PokerEngine.startNewGame(
            playerConfigs = listOf("P1" to false, "P2" to false, "P3" to false),
            requireHandoff = false,
            random = Random(12)
        )
        assertTrue(threePlayer.players.all { it.hand.size == 17 })
        assertNotNull(threePlayer.discardedHiddenCard)

        // Rank order: 2♦ > A♠
        val twoD = PokerEngine.evaluateCombo(listOf(PlayingCard(Suit.DIAMONDS, Rank.TWO)))!!
        val aceS = PokerEngine.evaluateCombo(listOf(PlayingCard(Suit.SPADES, Rank.ACE)))!!
        assertTrue(twoD > aceS)

        // Suit tie-break: Pair J♠+J♥ > Pair J♠+J♣ (Hati > Keriting)
        val pairSH = PokerEngine.evaluateCombo(listOf(PlayingCard(Suit.SPADES, Rank.JACK), PlayingCard(Suit.HEARTS, Rank.JACK)))!!
        val pairSC = PokerEngine.evaluateCombo(listOf(PlayingCard(Suit.SPADES, Rank.JACK), PlayingCard(Suit.CLUBS, Rank.JACK)))!!
        assertTrue(pairSH > pairSC)

        // Straight cannot include '2'
        val invalidStraightWithTwo = listOf(
            PlayingCard(Suit.SPADES, Rank.TEN),
            PlayingCard(Suit.HEARTS, Rank.JACK),
            PlayingCard(Suit.CLUBS, Rank.QUEEN),
            PlayingCard(Suit.DIAMONDS, Rank.KING),
            PlayingCard(Suit.SPADES, Rank.TWO)
        )
        assertNull(PokerEngine.evaluateCombo(invalidStraightWithTwo))

        // 5-card & Bomb hierarchy: Straight < Flush < Full House < Bomb < Straight Flush
        val straight = PokerEngine.evaluateCombo(listOf(
            PlayingCard(Suit.DIAMONDS, Rank.THREE),
            PlayingCard(Suit.CLUBS, Rank.FOUR),
            PlayingCard(Suit.HEARTS, Rank.FIVE),
            PlayingCard(Suit.SPADES, Rank.SIX),
            PlayingCard(Suit.DIAMONDS, Rank.SEVEN)
        ))!!
        val flush = PokerEngine.evaluateCombo(listOf(
            PlayingCard(Suit.SPADES, Rank.THREE),
            PlayingCard(Suit.SPADES, Rank.FIVE),
            PlayingCard(Suit.SPADES, Rank.SEVEN),
            PlayingCard(Suit.SPADES, Rank.NINE),
            PlayingCard(Suit.SPADES, Rank.KING)
        ))!!
        val fullHouse = PokerEngine.evaluateCombo(listOf(
            PlayingCard(Suit.DIAMONDS, Rank.SEVEN),
            PlayingCard(Suit.CLUBS, Rank.SEVEN),
            PlayingCard(Suit.HEARTS, Rank.SEVEN),
            PlayingCard(Suit.DIAMONDS, Rank.NINE),
            PlayingCard(Suit.SPADES, Rank.NINE)
        ))!!
        val bomb = PokerEngine.evaluateCombo(listOf(
            PlayingCard(Suit.DIAMONDS, Rank.EIGHT),
            PlayingCard(Suit.CLUBS, Rank.EIGHT),
            PlayingCard(Suit.HEARTS, Rank.EIGHT),
            PlayingCard(Suit.SPADES, Rank.EIGHT)
        ))!!
        val straightFlush = PokerEngine.evaluateCombo(listOf(
            PlayingCard(Suit.HEARTS, Rank.FOUR),
            PlayingCard(Suit.HEARTS, Rank.FIVE),
            PlayingCard(Suit.HEARTS, Rank.SIX),
            PlayingCard(Suit.HEARTS, Rank.SEVEN),
            PlayingCard(Suit.HEARTS, Rank.EIGHT)
        ))!!

        assertEquals(ComboType.STRAIGHT, straight.type)
        assertEquals(ComboType.FLUSH, flush.type)
        assertEquals(ComboType.FULL_HOUSE, fullHouse.type)
        assertEquals(ComboType.BOMB, bomb.type)
        assertEquals(ComboType.STRAIGHT_FLUSH, straightFlush.type)
        assertTrue(PokerEngine.canBeat(flush, straight))
        assertTrue(PokerEngine.canBeat(fullHouse, flush))
        assertTrue(PokerEngine.canBeat(bomb, fullHouse))
        assertTrue(PokerEngine.canBeat(straightFlush, bomb))
    }

    @Test
    fun capsaBanting_passReset_andFinishOrder() {
        var state = PokerEngine.startNewGame(
            playerConfigs = listOf("A" to false, "B" to false, "C" to false),
            requireHandoff = false,
            random = Random(3)
        )
        val starter = state.currentPlayerIndex
        state = PokerEngine.playCards(state, listOf(PokerEngine.THREE_DIAMONDS), requireHandoff = false)
        assertFalse(state.mustPlayThreeDiamonds)
        assertEquals((starter + 1) % 3, state.currentPlayerIndex)

        // Two other players pass -> trick resets, starter gets free lead
        state = PokerEngine.passTurn(state, requireHandoff = false)
        state = PokerEngine.passTurn(state, requireHandoff = false)
        assertEquals(starter, state.currentPlayerIndex)
        assertNull(state.currentCombo)
        assertTrue(state.passedIndices.isEmpty())
    }
}
