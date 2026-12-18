package com.example.games.uno

import kotlin.random.Random

enum class UnoValue(val label: String, val shortLabel: String, val points: Int) {
    ZERO("0", "0", 0),
    ONE("1", "1", 1),
    TWO("2", "2", 2),
    THREE("3", "3", 3),
    FOUR("4", "4", 4),
    FIVE("5", "5", 5),
    SIX("6", "6", 6),
    SEVEN("7", "7", 7),
    EIGHT("8", "8", 8),
    NINE("9", "9", 9),
    SKIP("Skip", "⊘", 20),
    REVERSE("Reverse", "⇄", 20),
    DRAW_TWO("+2", "+2", 20),
    WILD("Wild", "W", 50),
    WILD_DRAW_FOUR("Wild +4", "+4", 50)
}

data class UnoCard(
    val id: Int,
    val color: PartyCardColor,
    val value: UnoValue
) {
    fun isWild(): Boolean = color == PartyCardColor.WILD
}

data class UnoPlayer(
    val name: String,
    val isBot: Boolean,
    val hand: List<UnoCard> = emptyList(),
    val calledUno: Boolean = false
)

data class UnoRulesConfig(
    val allowDrawStacking: Boolean = false,
    val enforceUnoPenalty: Boolean = true
)

data class UnoGameState(
    val players: List<UnoPlayer>,
    val drawPile: List<UnoCard>,
    val discardPile: List<UnoCard>,
    val activeColor: PartyCardColor,
    val currentPlayerIndex: Int = 0,
    val direction: Int = 1,
    val pendingDrawPenalty: Int = 0,
    val rules: UnoRulesConfig = UnoRulesConfig(),
    val waitingForColorChoice: Boolean = false,
    val waitingForHandoff: Boolean = false,
    val lastActionLog: String = "Permainan dimulai!",
    val winnerIndex: Int? = null
) {
    val topCard: UnoCard get() = discardPile.last()
    val currentPlayer: UnoPlayer get() = players[currentPlayerIndex]
}

object UnoEngine {

    val classicColors = listOf(
        PartyCardColor.RED,
        PartyCardColor.BLUE,
        PartyCardColor.GREEN,
        PartyCardColor.YELLOW
    )

    fun buildDeck(random: Random = Random.Default): List<UnoCard> {
        val cards = mutableListOf<UnoCard>()
        var id = 1
        for (c in classicColors) {
            cards += UnoCard(id++, c, UnoValue.ZERO)
            val doubles = listOf(
                UnoValue.ONE, UnoValue.TWO, UnoValue.THREE, UnoValue.FOUR,
                UnoValue.FIVE, UnoValue.SIX, UnoValue.SEVEN, UnoValue.EIGHT,
                UnoValue.NINE, UnoValue.SKIP, UnoValue.REVERSE, UnoValue.DRAW_TWO
            )
            for (v in doubles) {
                cards += UnoCard(id++, c, v)
                cards += UnoCard(id++, c, v)
            }
        }
        repeat(4) {
            cards += UnoCard(id++, PartyCardColor.WILD, UnoValue.WILD)
            cards += UnoCard(id++, PartyCardColor.WILD, UnoValue.WILD_DRAW_FOUR)
        }
        return cards.shuffled(random)
    }

    fun startNewGame(
        playerConfigs: List<Pair<String, Boolean>>,
        rules: UnoRulesConfig = UnoRulesConfig(),
        random: Random = Random.Default
    ): UnoGameState {
        val deck = buildDeck(random).toMutableList()
        val players = playerConfigs.map { (name, isBot) ->
            val hand = List(7) { deck.removeAt(0) }
            UnoPlayer(name = name, isBot = isBot, hand = hand)
        }
        // Pick first non-wild card for starting discard
        val firstIdx = deck.indexOfFirst { !it.isWild() }.coerceAtLeast(0)
        val firstCard = deck.removeAt(firstIdx)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        return UnoGameState(
            players = players,
            drawPile = deck,
            discardPile = listOf(firstCard),
            activeColor = if (firstCard.isWild()) PartyCardColor.RED else firstCard.color,
            rules = rules,
            waitingForHandoff = hasMultipleHumans && !players[0].isBot,
            lastActionLog = "Kartu awal: ${firstCard.color.displayName} ${firstCard.value.label}"
        )
    }

    fun canPlayCard(state: UnoGameState, card: UnoCard): Boolean {
        if (state.winnerIndex != null || state.waitingForColorChoice) return false
        if (state.pendingDrawPenalty > 0) {
            if (!state.rules.allowDrawStacking) return false
            val topVal = state.topCard.value
            return when (topVal) {
                UnoValue.DRAW_TWO -> card.value == UnoValue.DRAW_TWO || card.value == UnoValue.WILD_DRAW_FOUR
                UnoValue.WILD_DRAW_FOUR -> card.value == UnoValue.WILD_DRAW_FOUR
                else -> false
            }
        }
        return card.isWild() || card.color == state.activeColor || card.value == state.topCard.value
    }

    fun playCard(
        state: UnoGameState,
        cardId: Int,
        chosenWildColor: PartyCardColor? = null
    ): UnoGameState {
        val player = state.currentPlayer
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state
        if (!canPlayCard(state, card)) return state

        val newHand = player.hand.filterNot { it.id == cardId }
        val updatedPlayers = state.players.toMutableList()
        val forgotUnoPenalty = state.rules.enforceUnoPenalty &&
            newHand.size == 1 && !player.calledUno && !player.isBot

        var drawPile = state.drawPile.toMutableList()
        var discardPile = (state.discardPile + card).toMutableList()

        // Apply forgot-UNO penalty immediately if enabled and missed
        val finalHand = if (forgotUnoPenalty) {
            val extra = drawCards(drawPile, discardPile, 2)
            drawPile = extra.first
            discardPile = extra.second
            newHand + extra.third
        } else {
            newHand
        }

        updatedPlayers[state.currentPlayerIndex] = player.copy(
            hand = finalHand,
            calledUno = if (finalHand.size <= 1) player.calledUno else false
        )

        // Check win
        if (finalHand.isEmpty()) {
            return state.copy(
                players = updatedPlayers,
                drawPile = drawPile,
                discardPile = discardPile,
                winnerIndex = state.currentPlayerIndex,
                waitingForColorChoice = false,
                waitingForHandoff = false,
                lastActionLog = "${player.name} menghabiskan semua kartu dan MENANG!"
            )
        }

        // If wild and human hasn't chosen color yet
        if (card.isWild() && chosenWildColor == null) {
            return state.copy(
                players = updatedPlayers,
                drawPile = drawPile,
                discardPile = discardPile,
                waitingForColorChoice = true,
                lastActionLog = "${player.name} memainkan ${card.value.label}. Pilih warna!"
            )
        }

        val resolvedColor = if (card.isWild()) (chosenWildColor ?: PartyCardColor.RED) else card.color
        return resolveAfterCardPlaced(
            state.copy(
                players = updatedPlayers,
                drawPile = drawPile,
                discardPile = discardPile,
                activeColor = resolvedColor,
                waitingForColorChoice = false
            ),
            card = card,
            actorName = player.name,
            forgotUno = forgotUnoPenalty
        )
    }

    fun selectWildColor(state: UnoGameState, color: PartyCardColor): UnoGameState {
        if (!state.waitingForColorChoice) return state
        val top = state.topCard
        val actor = state.currentPlayer.name
        return resolveAfterCardPlaced(
            state.copy(activeColor = color, waitingForColorChoice = false),
            card = top,
            actorName = actor,
            forgotUno = false
        )
    }

    private fun resolveAfterCardPlaced(
        state: UnoGameState,
        card: UnoCard,
        actorName: String,
        forgotUno: Boolean
    ): UnoGameState {
        var dir = state.direction
        var steps = 1
        var pendingPenalty = state.pendingDrawPenalty
        var drawPile = state.drawPile.toMutableList()
        var discardPile = state.discardPile.toMutableList()
        val players = state.players.toMutableList()

        var note = "$actorName memainkan ${card.color.displayName} ${card.value.label}"
        if (forgotUno) note += " (Lupa UNO! +2 kartu)"

        when (card.value) {
            UnoValue.REVERSE -> {
                if (players.size == 2) {
                    steps = 2
                    note = "$actorName Reverse (2 pemain: jalan lagi!)"
                } else {
                    dir = -dir
                    note = "$actorName membalik arah giliran!"
                }
            }
            UnoValue.SKIP -> {
                steps = 2
                val skipped = players[nextIndex(state.currentPlayerIndex, dir, 1, players.size)].name
                note = "$actorName melewati giliran $skipped!"
            }
            UnoValue.DRAW_TWO -> {
                if (state.rules.allowDrawStacking) {
                    pendingPenalty += 2
                    note = "$actorName menumpuk +2 (Total penalti: +$pendingPenalty)"
                } else {
                    val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                    val res = drawCards(drawPile, discardPile, 2)
                    drawPile = res.first
                    discardPile = res.second
                    players[targetIdx] = players[targetIdx].copy(
                        hand = players[targetIdx].hand + res.third,
                        calledUno = false
                    )
                    steps = 2
                    note = "${players[targetIdx].name} menarik +2 dan dilewati!"
                }
            }
            UnoValue.WILD_DRAW_FOUR -> {
                if (state.rules.allowDrawStacking) {
                    pendingPenalty += 4
                    note = "$actorName memainkan Wild +4 (${state.activeColor.displayName}, Total: +$pendingPenalty)"
                } else {
                    val targetIdx = nextIndex(state.currentPlayerIndex, dir, 1, players.size)
                    val res = drawCards(drawPile, discardPile, 4)
                    drawPile = res.first
                    discardPile = res.second
                    players[targetIdx] = players[targetIdx].copy(
                        hand = players[targetIdx].hand + res.third,
                        calledUno = false
                    )
                    steps = 2
                    note = "${players[targetIdx].name} menarik +4 (${state.activeColor.displayName}) & dilewati!"
                }
            }
            UnoValue.WILD -> {
                note = "$actorName memilih warna ${state.activeColor.displayName}"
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
            direction = dir,
            currentPlayerIndex = nextIdx,
            pendingDrawPenalty = pendingPenalty,
            waitingForHandoff = needsHandoff,
            lastActionLog = note
        )
    }

    fun drawAction(state: UnoGameState): UnoGameState {
        if (state.winnerIndex != null || state.waitingForColorChoice) return state
        val players = state.players.toMutableList()
        val player = players[state.currentPlayerIndex]
        val count = if (state.pendingDrawPenalty > 0) state.pendingDrawPenalty else 1

        val res = drawCards(state.drawPile.toMutableList(), state.discardPile.toMutableList(), count)
        players[state.currentPlayerIndex] = player.copy(
            hand = player.hand + res.third,
            calledUno = false
        )

        val nextIdx = nextIndex(state.currentPlayerIndex, state.direction, 1, players.size)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        val needsHandoff = hasMultipleHumans && !players[nextIdx].isBot && nextIdx != state.currentPlayerIndex

        val msg = if (state.pendingDrawPenalty > 0) {
            "${player.name} menerima penalti +$count kartu!"
        } else {
            "${player.name} menarik 1 kartu."
        }

        return state.copy(
            players = players,
            drawPile = res.first,
            discardPile = res.second,
            pendingDrawPenalty = 0,
            currentPlayerIndex = nextIdx,
            waitingForHandoff = needsHandoff,
            lastActionLog = msg
        )
    }

    fun callUno(state: UnoGameState): UnoGameState {
        val players = state.players.toMutableList()
        val p = players[state.currentPlayerIndex]
        players[state.currentPlayerIndex] = p.copy(calledUno = true)
        return state.copy(
            players = players,
            lastActionLog = "${p.name} berteriak UNO!"
        )
    }

    fun chooseBotAction(state: UnoGameState): UnoGameState {
        val player = state.currentPlayer
        val playable = player.hand.filter { canPlayCard(state, it) }
        if (playable.isEmpty()) {
            return drawAction(state)
        }
        // Prefer non-wild card first, else wild
        val chosen = playable.firstOrNull { !it.isWild() } ?: playable.first()
        val prepped = if (player.hand.size == 2) callUno(state) else state
        val bestColor = classicColors.maxByOrNull { c ->
            player.hand.count { it.id != chosen.id && it.color == c }
        } ?: PartyCardColor.RED
        return playCard(prepped, chosen.id, if (chosen.isWild()) bestColor else null)
    }

    fun calculateRemainingPoints(players: List<UnoPlayer>, winnerIdx: Int): Int {
        return players.filterIndexed { i, _ -> i != winnerIdx }
            .sumOf { p -> p.hand.sumOf { it.value.points } }
    }

    private fun nextIndex(current: Int, direction: Int, steps: Int, total: Int): Int {
        return ((current + direction * steps) % total + total) % total
    }

    private fun drawCards(
        drawPile: MutableList<UnoCard>,
        discardPile: MutableList<UnoCard>,
        count: Int
    ): Triple<MutableList<UnoCard>, MutableList<UnoCard>, List<UnoCard>> {
        val drawn = mutableListOf<UnoCard>()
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
