package com.example.games.unonomercy

import com.example.games.uno.PartyCardColor
import kotlin.random.Random

enum class NoMercyValue(val label: String, val shortLabel: String, val drawAmount: Int = 0) {
    ZERO_PASS("0 Oper Tangan", "0⇄"),
    ONE("1", "1"), TWO("2", "2"), THREE("3", "3"), FOUR("4", "4"),
    FIVE("5", "5"), SIX("6", "6"), SEVEN_SWAP("7 Tukar", "7⇄"),
    EIGHT("8", "8"), NINE("9", "9"),
    DISCARD_ALL("Buang Semua", "ALL"),
    SKIP("Skip", "⊘"),
    SKIP_EVERYONE("Skip All", "⊘⊘"),
    REVERSE("Reverse", "⇄"),
    DRAW_TWO("+2", "+2", 2),
    DRAW_FOUR("+4", "+4", 4),
    WILD_ROULETTE("Color Roulette", "W?"),
    WILD_DRAW_SIX("Wild +6", "+6", 6),
    WILD_DRAW_TEN("Wild +10", "+10", 10);

    fun isDrawPenalty(): Boolean = drawAmount > 0
}

data class NoMercyCard(
    val id: Int,
    val color: PartyCardColor,
    val value: NoMercyValue
) {
    fun isWild(): Boolean = color == PartyCardColor.WILD
}

data class NoMercyPlayer(
    val name: String,
    val isBot: Boolean,
    val hand: List<NoMercyCard> = emptyList(),
    val isEliminated: Boolean = false,
    val calledUno: Boolean = false
)

data class NoMercyConfig(
    val mercyLimit: Int = 25,
    val allowStacking: Boolean = true
)

data class UnoNoMercyState(
    val players: List<NoMercyPlayer>,
    val drawPile: List<NoMercyCard>,
    val discardPile: List<NoMercyCard>,
    val activeColor: PartyCardColor,
    val currentPlayerIndex: Int = 0,
    val direction: Int = 1,
    val pendingPenalty: Int = 0,
    val pendingMinDrawPower: Int = 0,
    val config: NoMercyConfig = NoMercyConfig(),
    val waitingForColorChoice: Boolean = false,
    val waitingForSwapTarget: Boolean = false,
    val waitingForHandoff: Boolean = false,
    val lastEliminatedName: String? = null,
    val lastActionLog: String = "UNO No Mercy dimulai! Batas eliminasi: 25 kartu.",
    val winnerIndex: Int? = null
) {
    val topCard: NoMercyCard get() = discardPile.last()
    val currentPlayer: NoMercyPlayer get() = players[currentPlayerIndex]
}

object UnoNoMercyEngine {
    val colors = listOf(PartyCardColor.RED, PartyCardColor.BLUE, PartyCardColor.GREEN, PartyCardColor.YELLOW)

    fun buildDeck(random: Random = Random.Default): List<NoMercyCard> {
        val cards = mutableListOf<NoMercyCard>()
        var id = 1
        for (c in colors) {
            cards += NoMercyCard(id++, c, NoMercyValue.ZERO_PASS)
            cards += NoMercyCard(id++, c, NoMercyValue.ZERO_PASS)
            val regulars = listOf(
                NoMercyValue.ONE, NoMercyValue.TWO, NoMercyValue.THREE, NoMercyValue.FOUR,
                NoMercyValue.FIVE, NoMercyValue.SIX, NoMercyValue.SEVEN_SWAP, NoMercyValue.EIGHT,
                NoMercyValue.NINE, NoMercyValue.SKIP, NoMercyValue.REVERSE,
                NoMercyValue.DRAW_TWO, NoMercyValue.DRAW_FOUR, NoMercyValue.DISCARD_ALL
            )
            for (v in regulars) {
                cards += NoMercyCard(id++, c, v)
                cards += NoMercyCard(id++, c, v)
            }
            cards += NoMercyCard(id++, c, NoMercyValue.SKIP_EVERYONE)
        }
        repeat(4) {
            cards += NoMercyCard(id++, PartyCardColor.WILD, NoMercyValue.WILD_ROULETTE)
            cards += NoMercyCard(id++, PartyCardColor.WILD, NoMercyValue.WILD_DRAW_SIX)
        }
        repeat(2) {
            cards += NoMercyCard(id++, PartyCardColor.WILD, NoMercyValue.WILD_DRAW_TEN)
        }
        return cards.shuffled(random)
    }

    fun startNewGame(
        playerConfigs: List<Pair<String, Boolean>>,
        config: NoMercyConfig = NoMercyConfig(),
        random: Random = Random.Default
    ): UnoNoMercyState {
        val deck = buildDeck(random).toMutableList()
        val players = playerConfigs.map { (name, isBot) ->
            NoMercyPlayer(name = name, isBot = isBot, hand = List(7) { deck.removeAt(0) })
        }
        val firstIdx = deck.indexOfFirst { !it.isWild() && !it.value.isDrawPenalty() }.coerceAtLeast(0)
        val firstCard = deck.removeAt(firstIdx)
        val hasMultipleHumans = players.count { !it.isBot } > 1
        return UnoNoMercyState(
            players = players,
            drawPile = deck,
            discardPile = listOf(firstCard),
            activeColor = if (firstCard.isWild()) PartyCardColor.RED else firstCard.color,
            config = config,
            waitingForHandoff = hasMultipleHumans && !players[0].isBot,
            lastActionLog = "Kartu awal: ${firstCard.color.displayName} ${firstCard.value.label}"
        )
    }

    fun canPlayCard(state: UnoNoMercyState, card: NoMercyCard): Boolean {
        if (state.winnerIndex != null || state.waitingForColorChoice || state.waitingForSwapTarget) return false
        if (state.pendingPenalty > 0) {
            if (!state.config.allowStacking) return false
            return card.value.isDrawPenalty() && card.value.drawAmount >= state.pendingMinDrawPower
        }
        return card.isWild() || card.color == state.activeColor || card.value == state.topCard.value
    }

    fun playCard(
        state: UnoNoMercyState,
        cardId: Int,
        chosenWildColor: PartyCardColor? = null,
        swapTargetIndex: Int? = null
    ): UnoNoMercyState {
        val player = state.currentPlayer
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state
        if (!canPlayCard(state, card)) return state

        var newHand = player.hand.filterNot { it.id == cardId }
        var drawPile = state.drawPile.toMutableList()
        val discardPile = (state.discardPile + card).toMutableList()

        // DISCARD_ALL removes all cards of the same color from hand
        if (card.value == NoMercyValue.DISCARD_ALL) {
            val matchingColorCards = newHand.filter { it.color == card.color }
            discardPile.addAll(matchingColorCards)
            newHand = newHand.filterNot { it.color == card.color }
        }

        val forgotUnoPenalty = newHand.size == 1 && !player.calledUno && !player.isBot
        val finalHand = if (forgotUnoPenalty) {
            val extra = drawCards(drawPile, discardPile, 2)
            drawPile = extra.first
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
                waitingForSwapTarget = false,
                waitingForHandoff = false,
                lastActionLog = "${player.name} menghabiskan semua kartu dan MENANG!"
            )
        }

        if (card.isWild() && chosenWildColor == null) {
            return state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                waitingForColorChoice = true,
                lastActionLog = "${player.name} memainkan ${card.value.label}" +
                    (if (forgotUnoPenalty) " (Lupa UNO! +2 kartu)." else ".") + " Pilih warna!"
            )
        }

        if (card.value == NoMercyValue.SEVEN_SWAP && swapTargetIndex == null) {
            val aliveOthers = players.indices.filter { it != state.currentPlayerIndex && !players[it].isEliminated }
            if (aliveOthers.size > 1) {
                return state.copy(
                    players = players,
                    drawPile = drawPile,
                    discardPile = discardPile,
                    activeColor = card.color,
                    waitingForSwapTarget = true,
                    lastActionLog = "${player.name} memainkan 7 Tukar Tangan!" +
                        (if (forgotUnoPenalty) " (Lupa UNO! +2 kartu)." else "") + " Pilih pemain target."
                )
            }
        }

        val resolvedColor = if (card.isWild()) (chosenWildColor ?: PartyCardColor.RED) else card.color
        val autoTarget = swapTargetIndex ?: players.indices.firstOrNull {
            it != state.currentPlayerIndex && !players[it].isEliminated
        }
        return resolveSpecialEffects(
            state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                activeColor = resolvedColor,
                waitingForColorChoice = false,
                waitingForSwapTarget = false
            ),
            card = card,
            swapTarget = autoTarget,
            forgotUno = forgotUnoPenalty
        )
    }

    fun selectWildColor(state: UnoNoMercyState, color: PartyCardColor): UnoNoMercyState {
        if (!state.waitingForColorChoice) return state
        return resolveSpecialEffects(
            state.copy(activeColor = color, waitingForColorChoice = false),
            card = state.topCard,
            swapTarget = null,
            forgotUno = false
        )
    }

    fun selectSwapTarget(state: UnoNoMercyState, targetIndex: Int): UnoNoMercyState {
        if (!state.waitingForSwapTarget) return state
        return resolveSpecialEffects(
            state.copy(waitingForSwapTarget = false),
            card = state.topCard,
            swapTarget = targetIndex,
            forgotUno = false
        )
    }

    private fun resolveSpecialEffects(
        state: UnoNoMercyState,
        card: NoMercyCard,
        swapTarget: Int?,
        forgotUno: Boolean = false
    ): UnoNoMercyState {
        val players = state.players.toMutableList()
        var drawPile = state.drawPile.toMutableList()
        var discardPile = state.discardPile.toMutableList()
        var dir = state.direction
        var steps = 1
        var pendingPenalty = state.pendingPenalty
        var pendingMinPower = state.pendingMinDrawPower
        var eliminatedName: String? = null
        val actorIdx = state.currentPlayerIndex
        val actorName = players[actorIdx].name
        var log = "$actorName memainkan ${card.color.displayName} ${card.value.label}"
        if (forgotUno) log += " (Lupa UNO! +2 kartu)"

        when {
            card.value.isDrawPenalty() -> {
                if (state.config.allowStacking) {
                    pendingPenalty += card.value.drawAmount
                    pendingMinPower = card.value.drawAmount
                    log = "$actorName menumpuk ${card.value.label} (Total Penalti: +$pendingPenalty)!"
                } else {
                    val targetIdx = nextActiveIndex(players, actorIdx, dir, 1)
                    val res = drawCards(drawPile, discardPile, card.value.drawAmount)
                    drawPile = res.first
                    discardPile = res.second
                    val target = players[targetIdx]
                    val combined = target.hand + res.third
                    val elim = combined.size >= state.config.mercyLimit
                    players[targetIdx] = target.copy(hand = combined, isEliminated = elim, calledUno = false)
                    if (elim) eliminatedName = target.name
                    steps = 2
                    log = "${target.name} menarik +${card.value.drawAmount}!"
                }
            }
            card.value == NoMercyValue.WILD_ROULETTE -> {
                val targetIdx = nextActiveIndex(players, actorIdx, dir, 1)
                val target = players[targetIdx]
                val drawn = mutableListOf<NoMercyCard>()
                var safety = 0
                while (safety < 15) {
                    safety++
                    val res = drawCards(drawPile, discardPile, 1)
                    drawPile = res.first
                    discardPile = res.second
                    val drawnCard = res.third.firstOrNull() ?: break
                    drawn += drawnCard
                    if (drawnCard.color == state.activeColor) break
                }
                val combined = target.hand + drawn
                val elim = combined.size >= state.config.mercyLimit
                players[targetIdx] = target.copy(hand = combined, isEliminated = elim, calledUno = false)
                if (elim) eliminatedName = target.name
                steps = 2
                log = "${target.name} kena Roulette (${state.activeColor.displayName}) & menarik ${drawn.size} kartu!"
            }
            card.value == NoMercyValue.SKIP -> {
                val skippedIdx = nextActiveIndex(players, actorIdx, dir, 1)
                steps = 2
                log = "$actorName melewati ${players[skippedIdx].name}!"
            }
            card.value == NoMercyValue.SKIP_EVERYONE -> {
                steps = 0
                log = "$actorName Skip Everyone! Main lagi!"
            }
            card.value == NoMercyValue.REVERSE -> {
                val aliveCount = players.count { !it.isEliminated }
                if (aliveCount == 2) {
                    steps = 2
                    log = "$actorName Reverse (2 pemain aktif: jalan lagi!)"
                } else {
                    dir = -dir
                    log = "$actorName membalik arah!"
                }
            }
            card.value == NoMercyValue.ZERO_PASS -> {
                val activeIndices = orderedActiveIndices(players, dir)
                if (activeIndices.size >= 2) {
                    val handsSnapshot = activeIndices.map { players[it].hand }
                    for (i in activeIndices.indices) {
                        val receiver = activeIndices[(i + 1) % activeIndices.size]
                        players[receiver] = players[receiver].copy(hand = handsSnapshot[i], calledUno = false)
                    }
                    log = "$actorName memainkan 0: Semua pemain mengoper tangan!"
                }
            }
            card.value == NoMercyValue.SEVEN_SWAP -> {
                if (swapTarget != null && swapTarget != actorIdx && !players[swapTarget].isEliminated) {
                    val myHand = players[actorIdx].hand
                    val theirHand = players[swapTarget].hand
                    players[actorIdx] = players[actorIdx].copy(hand = theirHand, calledUno = false)
                    players[swapTarget] = players[swapTarget].copy(hand = myHand, calledUno = false)
                    log = "$actorName bertukar tangan dengan ${players[swapTarget].name}!"
                }
            }
            card.value == NoMercyValue.DISCARD_ALL -> {
                log = "$actorName membuang semua kartu ${card.color.displayName}!"
            }
        }

        // Check Last Player Standing win after eliminations
        val alive = players.indices.filter { !players[it].isEliminated }
        if (alive.size == 1) {
            val survivorIdx = alive.first()
            return state.copy(
                players = players,
                drawPile = drawPile,
                discardPile = discardPile,
                winnerIndex = survivorIdx,
                lastEliminatedName = eliminatedName,
                waitingForHandoff = false,
                lastActionLog = "${players[survivorIdx].name} bertahan sebagai pemain terakhir dan MENANG!"
            )
        }

        val nextIdx = nextActiveIndex(players, actorIdx, dir, steps)
        val hasMultipleHumanAlive = alive.count { !players[it].isBot } > 1
        val needsHandoff = hasMultipleHumanAlive && !players[nextIdx].isBot && nextIdx != actorIdx

        return state.copy(
            players = players,
            drawPile = drawPile,
            discardPile = discardPile,
            direction = dir,
            currentPlayerIndex = nextIdx,
            pendingPenalty = pendingPenalty,
            pendingMinDrawPower = pendingMinPower,
            lastEliminatedName = eliminatedName,
            waitingForHandoff = needsHandoff,
            lastActionLog = log
        )
    }

    fun drawOrAcceptPenalty(state: UnoNoMercyState): UnoNoMercyState {
        if (state.winnerIndex != null || state.waitingForColorChoice || state.waitingForSwapTarget) return state
        val players = state.players.toMutableList()
        val actorIdx = state.currentPlayerIndex
        val player = players[actorIdx]
        val count = if (state.pendingPenalty > 0) state.pendingPenalty else 1

        val res = drawCards(state.drawPile.toMutableList(), state.discardPile.toMutableList(), count)
        val combined = player.hand + res.third
        val eliminated = combined.size >= state.config.mercyLimit
        players[actorIdx] = player.copy(hand = combined, isEliminated = eliminated, calledUno = false)

        val alive = players.indices.filter { !players[it].isEliminated }
        if (alive.size == 1) {
            val survivorIdx = alive.first()
            return state.copy(
                players = players,
                drawPile = res.first,
                discardPile = res.second,
                pendingPenalty = 0,
                pendingMinDrawPower = 0,
                lastEliminatedName = if (eliminated) player.name else null,
                winnerIndex = survivorIdx,
                waitingForHandoff = false,
                lastActionLog = "${player.name} tereliminasi (≥${state.config.mercyLimit} kartu)! ${players[survivorIdx].name} MENANG!"
            )
        }

        val nextIdx = nextActiveIndex(players, actorIdx, state.direction, 1)
        val hasMultipleHumanAlive = alive.count { !players[it].isBot } > 1
        val needsHandoff = hasMultipleHumanAlive && !players[nextIdx].isBot && nextIdx != actorIdx

        val msg = when {
            eliminated -> "${player.name} mencapai ${combined.size} kartu dan TERELIMINASI!"
            state.pendingPenalty > 0 -> "${player.name} menerima penalti +$count kartu!"
            else -> "${player.name} menarik 1 kartu."
        }

        return state.copy(
            players = players,
            drawPile = res.first,
            discardPile = res.second,
            pendingPenalty = 0,
            pendingMinDrawPower = 0,
            currentPlayerIndex = nextIdx,
            lastEliminatedName = if (eliminated) player.name else null,
            waitingForHandoff = needsHandoff,
            lastActionLog = msg
        )
    }

    fun callUno(state: UnoNoMercyState): UnoNoMercyState {
        val players = state.players.toMutableList()
        val p = players[state.currentPlayerIndex]
        players[state.currentPlayerIndex] = p.copy(calledUno = true)
        return state.copy(
            players = players,
            lastActionLog = "${p.name} berteriak UNO!"
        )
    }

    fun chooseBotAction(state: UnoNoMercyState): UnoNoMercyState {
        val player = state.currentPlayer
        val playable = player.hand.filter { canPlayCard(state, it) }
        if (playable.isEmpty()) return drawOrAcceptPenalty(state)

        val chosen = playable.firstOrNull { !it.isWild() } ?: playable.first()
        val prepped = if (player.hand.size == 2) callUno(state) else state
        val bestColor = colors.maxByOrNull { c ->
            player.hand.count { it.id != chosen.id && it.color == c }
        } ?: PartyCardColor.RED
        val swapTarget = if (chosen.value == NoMercyValue.SEVEN_SWAP) {
            state.players.indices
                .filter { it != state.currentPlayerIndex && !state.players[it].isEliminated }
                .minByOrNull { state.players[it].hand.size }
        } else null

        return playCard(
            state = prepped,
            cardId = chosen.id,
            chosenWildColor = if (chosen.isWild()) bestColor else null,
            swapTargetIndex = swapTarget
        )
    }

    private fun orderedActiveIndices(players: List<NoMercyPlayer>, dir: Int): List<Int> {
        val list = players.indices.filter { !players[it].isEliminated }
        return if (dir >= 0) list else list.reversed()
    }

    private fun nextActiveIndex(players: List<NoMercyPlayer>, start: Int, dir: Int, steps: Int): Int {
        if (steps == 0) return start
        var idx = start
        var remaining = steps
        var guard = 0
        while (remaining > 0 && guard < players.size * 4) {
            idx = ((idx + dir) % players.size + players.size) % players.size
            if (!players[idx].isEliminated) {
                remaining--
            }
            guard++
        }
        return idx
    }

    private fun drawCards(
        drawPile: MutableList<NoMercyCard>,
        discardPile: MutableList<NoMercyCard>,
        count: Int
    ): Triple<MutableList<NoMercyCard>, MutableList<NoMercyCard>, List<NoMercyCard>> {
        val drawn = mutableListOf<NoMercyCard>()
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
