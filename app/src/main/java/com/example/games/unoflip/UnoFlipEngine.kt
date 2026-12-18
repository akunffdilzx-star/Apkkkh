package com.example.games.unoflip

import com.example.games.uno.PartyCardColor
import kotlin.random.Random

enum class FlipValue(val label: String, val shortLabel: String) {
    ONE("1", "1"), TWO("2", "2"), THREE("3", "3"), FOUR("4", "4"),
    FIVE("5", "5"), SIX("6", "6"), SEVEN("7", "7"), EIGHT("8", "8"), NINE("9", "9"),
    DRAW_ONE("+1", "+1"),
    DRAW_FIVE("+5", "+5"),
    SKIP("Skip", "⊘"),
    SKIP_EVERYONE("Skip All", "⊘⊘"),
    REVERSE("Reverse", "⇄"),
    FLIP("Flip", "⟳"),
    WILD("Wild", "W"),
    WILD_DRAW_TWO("Wild +2", "+2"),
    WILD_DRAW_COLOR("Draw Color", "+Warna")
}

data class FlipFace(
    val color: PartyCardColor,
    val value: FlipValue
) {
    fun isWild(): Boolean = color == PartyCardColor.WILD
}

data class FlipCard(
    val id: Int,
    val light: FlipFace,
    val dark: FlipFace
) {
    fun activeFace(isDark: Boolean): FlipFace = if (isDark) dark else light
}

data class FlipPlayer(
    val name: String,
    val isBot: Boolean,
    val hand: List<FlipCard> = emptyList(),
    val calledUno: Boolean = false
)

data class UnoFlipState(
    val players: List<FlipPlayer>,
    val drawPile: List<FlipCard>,
    val discardPile: List<FlipCard>,
    val isDarkSide: Boolean = false,
    val activeColor: PartyCardColor = PartyCardColor.RED,
    val currentPlayerIndex: Int = 0,
    val direction: Int = 1,
    val waitingForColorChoice: Boolean = false,
    val waitingForHandoff: Boolean = false,
    val flipAnimationCount: Int = 0,
    val lastActionLog: String = "Permainan UNO Flip dimulai (Sisi Terang)!",
    val winnerIndex: Int? = null
) {
    val topCard: FlipCard get() = discardPile.last()
    val currentPlayer: FlipPlayer get() = players[currentPlayerIndex]
}

object UnoFlipEngine {
    val lightColors = listOf(PartyCardColor.RED, PartyCardColor.BLUE, PartyCardColor.GREEN, PartyCardColor.YELLOW)
    val darkColors = listOf(PartyCardColor.PINK, PartyCardColor.TEAL, PartyCardColor.ORANGE, PartyCardColor.PURPLE)

    fun activePalette(isDark: Boolean): List<PartyCardColor> = if (isDark) darkColors else lightColors

    fun buildDeck(random: Random = Random.Default): List<FlipCard> {
        val lightFaces = mutableListOf<FlipFace>()
        val darkFaces = mutableListOf<FlipFace>()

        for (c in lightColors) {
            val nums = listOf(
                FlipValue.ONE, FlipValue.TWO, FlipValue.THREE, FlipValue.FOUR,
                FlipValue.FIVE, FlipValue.SIX, FlipValue.SEVEN, FlipValue.EIGHT, FlipValue.NINE
            )
            for (n in nums) {
                lightFaces += FlipFace(c, n)
                lightFaces += FlipFace(c, n)
            }
            repeat(2) {
                lightFaces += FlipFace(c, FlipValue.DRAW_ONE)
                lightFaces += FlipFace(c, FlipValue.SKIP)
                lightFaces += FlipFace(c, FlipValue.REVERSE)
                lightFaces += FlipFace(c, FlipValue.FLIP)
            }
        }
        repeat(4) {
            lightFaces += FlipFace(PartyCardColor.WILD, FlipValue.WILD)
            lightFaces += FlipFace(PartyCardColor.WILD, FlipValue.WILD_DRAW_TWO)
        }

        for (c in darkColors) {
            val nums = listOf(
                FlipValue.ONE, FlipValue.TWO, FlipValue.THREE, FlipValue.FOUR,
                FlipValue.FIVE, FlipValue.SIX, FlipValue.SEVEN, FlipValue.EIGHT, FlipValue.NINE
            )
            for (n in nums) {
                darkFaces += FlipFace(c, n)
                darkFaces += FlipFace(c, n)
            }
            repeat(2) {
                darkFaces += FlipFace(c, FlipValue.DRAW_FIVE)
                darkFaces += FlipFace(c, FlipValue.SKIP_EVERYONE)
                darkFaces += FlipFace(c, FlipValue.REVERSE)
                darkFaces += FlipFace(c, FlipValue.FLIP)
            }
        }
        repeat(4) {
            darkFaces += FlipFace(PartyCardColor.WILD, FlipValue.WILD)
            darkFaces += FlipFace(PartyCardColor.WILD, FlipValue.WILD_DRAW_COLOR)
        }

        val shuffledDark = darkFaces.shuffled(random)
        return lightFaces.indices.map { i ->
            FlipCard(id = i + 1, light = lightFaces[i], dark = shuffledDark[i])
        }.shuffled(random)
    }

    fun startNewGame(
        playerConfigs: List<Pair<String, Boolean>>,
        random: Random = Random.Default
    ): UnoFlipState {
        val deck = buildDeck(random).toMutableList()
        val players = playerConfigs.map { (name, isBot) ->
            FlipPlayer(name = name, isBot = isBot, hand = List(7) { deck.removeAt(0) })
        }
        val firstIdx = deck.indexOfFirst { !it.light.isWild() }.coerceAtLeast(0)
        val firstCard = deck.removeAt(firstIdx)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        return UnoFlipState(
            players = players,
            drawPile = deck,
            discardPile = listOf(firstCard),
            isDarkSide = false,
            activeColor = if (firstCard.light.isWild()) PartyCardColor.RED else firstCard.light.color,
            waitingForHandoff = hasMultipleHumans && !players[0].isBot,
            lastActionLog = "Sisi Terang aktif • Kartu awal: ${firstCard.light.color.displayName} ${firstCard.light.value.label}"
        )
    }

    fun canPlayCard(state: UnoFlipState, card: FlipCard): Boolean {
        if (state.winnerIndex != null || state.waitingForColorChoice) return false
        val face = card.activeFace(state.isDarkSide)
        val topFace = state.topCard.activeFace(state.isDarkSide)
        return face.isWild() || face.color == state.activeColor || face.value == topFace.value
    }

    fun playCard(
        state: UnoFlipState,
        cardId: Int,
        chosenWildColor: PartyCardColor? = null
    ): UnoFlipState {
        val player = state.currentPlayer
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state
        if (!canPlayCard(state, card)) return state

        val face = card.activeFace(state.isDarkSide)
        val newHand = player.hand.filterNot { it.id == cardId }
        val forgotUnoPenalty = newHand.size == 1 && !player.calledUno && !player.isBot
        var drawPile = state.drawPile.toMutableList()
        var discardPile = (state.discardPile + card).toMutableList()

        val finalHand = if (forgotUnoPenalty) {
            val extra = drawCards(drawPile, discardPile, 2)
            drawPile = extra.first
            discardPile = extra.second
            newHand + extra.third
        } else {
            newHand
        }

        val players = state.players.toMutableList()
        players[state.currentPlayerIndex] = player.copy(
            hand = finalHand,
            calledUno = if (finalHand.size <= 1) player.calledUno else false
        )

        if (finalHand.isEmpty()) {
            return state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                winnerIndex = state.currentPlayerIndex,
                waitingForColorChoice = false,
                waitingForHandoff = false,
                lastActionLog = "${player.name} menang di ${if (state.isDarkSide) "Sisi Gelap" else "Sisi Terang"}!"
            )
        }

        if (face.isWild() && chosenWildColor == null) {
            return state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                waitingForColorChoice = true,
                lastActionLog = "${player.name} memainkan ${face.value.label}" +
                    (if (forgotUnoPenalty) " (Lupa UNO! +2 kartu)." else ".") + " Pilih warna!"
            )
        }

        val resolvedColor = if (face.isWild()) {
            chosenWildColor ?: activePalette(state.isDarkSide).first()
        } else {
            face.color
        }

        return resolveFaceEffect(
            state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                activeColor = resolvedColor,
                waitingForColorChoice = false
            ),
            face = face,
            actorName = player.name,
            forgotUno = forgotUnoPenalty
        )
    }

    fun selectWildColor(state: UnoFlipState, color: PartyCardColor): UnoFlipState {
        if (!state.waitingForColorChoice) return state
        val face = state.topCard.activeFace(state.isDarkSide)
        return resolveFaceEffect(
            state.copy(activeColor = color, waitingForColorChoice = false),
            face = face,
            actorName = state.currentPlayer.name,
            forgotUno = false
        )
    }

    private fun resolveFaceEffect(
        state: UnoFlipState,
        face: FlipFace,
        actorName: String,
        forgotUno: Boolean = false
    ): UnoFlipState {
        var dir = state.direction
        var steps = 1
        var isDark = state.isDarkSide
        var activeColor = state.activeColor
        var flipCount = state.flipAnimationCount
        var drawPile = state.drawPile.toMutableList()
        var discardPile = state.discardPile.toMutableList()
        val players = state.players.toMutableList()
        var log = "$actorName memainkan ${face.color.displayName} ${face.value.label}"
        if (forgotUno) log += " (Lupa UNO! +2 kartu)"

        when (face.value) {
            FlipValue.FLIP -> {
                isDark = !isDark
                flipCount += 1
                val flippedTop = discardPile.last().activeFace(isDark)
                activeColor = if (flippedTop.isWild()) activePalette(isDark).first() else flippedTop.color
                log = "$actorName membalik permainan ke ${if (isDark) "Sisi Gelap!" else "Sisi Terang!"}"
            }
            FlipValue.REVERSE -> {
                if (players.size == 2) {
                    steps = 2
                    log = "$actorName Reverse (2 pemain: jalan lagi!)"
                } else {
                    dir = -dir
                    log = "$actorName membalik arah!"
                }
            }
            FlipValue.SKIP -> {
                steps = 2
                val skipped = players[nextIndex(state.currentPlayerIndex, dir, 1, players.size)].name
                log = "$actorName melewati $skipped!"
            }
            FlipValue.SKIP_EVERYONE -> {
                steps = 0 // current player goes again!
                log = "$actorName Skip Everyone! Jalan lagi!"
            }
            FlipValue.DRAW_ONE -> {
                val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                val res = drawCards(drawPile, discardPile, 1)
                drawPile = res.first
                discardPile = res.second
                players[targetIdx] = players[targetIdx].copy(hand = players[targetIdx].hand + res.third, calledUno = false)
                steps = 2
                log = "${players[targetIdx].name} menarik +1 dan dilewati!"
            }
            FlipValue.WILD_DRAW_TWO -> {
                val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                val res = drawCards(drawPile, discardPile, 2)
                drawPile = res.first
                discardPile = res.second
                players[targetIdx] = players[targetIdx].copy(hand = players[targetIdx].hand + res.third, calledUno = false)
                steps = 2
                log = "${players[targetIdx].name} menarik +2 (${activeColor.displayName}) & dilewati!"
            }
            FlipValue.DRAW_FIVE -> {
                val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                val res = drawCards(drawPile, discardPile, 5)
                drawPile = res.first
                discardPile = res.second
                players[targetIdx] = players[targetIdx].copy(hand = players[targetIdx].hand + res.third, calledUno = false)
                steps = 2
                log = "${players[targetIdx].name} menarik +5 dan dilewati!"
            }
            FlipValue.WILD_DRAW_COLOR -> {
                val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                val drawn = mutableListOf<FlipCard>()
                var safety = 0
                while (safety < 15) {
                    safety++
                    val res = drawCards(drawPile, discardPile, 1)
                    drawPile = res.first
                    discardPile = res.second
                    val c = res.third.firstOrNull() ?: break
                    drawn += c
                    if (c.activeFace(isDark).color == activeColor) break
                }
                players[targetIdx] = players[targetIdx].copy(hand = players[targetIdx].hand + drawn, calledUno = false)
                steps = 2
                log = "${players[targetIdx].name} menarik ${drawn.size} kartu hingga mendapat warna ${activeColor.displayName}!"
            }
            else -> Unit
        }

        val nextIdx = nextIndex(state.currentPlayerIndex, dir, steps, players.size)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        val needsHandoff = hasMultipleHumans && !players[nextIdx].isBot && nextIdx != state.currentPlayerIndex

        return state.copy(
            players = players,
            drawPile = drawPile,
            discardPile = discardPile,
            isDarkSide = isDark,
            activeColor = activeColor,
            direction = dir,
            currentPlayerIndex = nextIdx,
            flipAnimationCount = flipCount,
            waitingForHandoff = needsHandoff,
            lastActionLog = log
        )
    }

    fun drawAction(state: UnoFlipState): UnoFlipState {
        if (state.winnerIndex != null || state.waitingForColorChoice) return state
        val players = state.players.toMutableList()
        val player = players[state.currentPlayerIndex]
        val res = drawCards(state.drawPile.toMutableList(), state.discardPile.toMutableList(), 1)
        players[state.currentPlayerIndex] = player.copy(hand = player.hand + res.third, calledUno = false)

        val nextIdx = nextIndex(state.currentPlayerIndex, state.direction, 1, players.size)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        val needsHandoff = hasMultipleHumans && !players[nextIdx].isBot && nextIdx != state.currentPlayerIndex

        return state.copy(
            players = players,
            drawPile = res.first,
            discardPile = res.second,
            currentPlayerIndex = nextIdx,
            waitingForHandoff = needsHandoff,
            lastActionLog = "${player.name} menarik 1 kartu."
        )
    }

    fun callUno(state: UnoFlipState): UnoFlipState {
        val players = state.players.toMutableList()
        val p = players[state.currentPlayerIndex]
        players[state.currentPlayerIndex] = p.copy(calledUno = true)
        return state.copy(
            players = players,
            lastActionLog = "${p.name} berteriak UNO!"
        )
    }

    fun chooseBotAction(state: UnoFlipState): UnoFlipState {
        val player = state.currentPlayer
        val playable = player.hand.filter { canPlayCard(state, it) }
        if (playable.isEmpty()) return drawAction(state)

        val chosen = playable.firstOrNull { !it.activeFace(state.isDarkSide).isWild() } ?: playable.first()
        val prepped = if (player.hand.size == 2) callUno(state) else state
        val face = chosen.activeFace(state.isDarkSide)
        val palette = activePalette(state.isDarkSide)
        val bestColor = palette.maxByOrNull { c ->
            player.hand.count { it.id != chosen.id && it.activeFace(state.isDarkSide).color == c }
        } ?: palette.first()

        return playCard(prepped, chosen.id, if (face.isWild()) bestColor else null)
    }

    private fun nextIndex(current: Int, direction: Int, steps: Int, total: Int): Int {
        return ((current + direction * steps) % total + total) % total
    }

    private fun drawCards(
        drawPile: MutableList<FlipCard>,
        discardPile: MutableList<FlipCard>,
        count: Int
    ): Triple<MutableList<FlipCard>, MutableList<FlipCard>, List<FlipCard>> {
        val drawn = mutableListOf<FlipCard>()
        repeat(count) {
            if (drawPile.isEmpty() && discardPile.size > 1) {
                val top = discardPile.removeAt(discardPile.lastIndex)
                drawPile.addAll(discardPile.shuffled())
                discardPile.clear()
                discardPile.add(top)
            }
            if (drawPile.isNotEmpty()) {
                drawn += drawPile.removeAt(0)
            }
        }
        return Triple(drawPile, discardPile, drawn)
    }
}
