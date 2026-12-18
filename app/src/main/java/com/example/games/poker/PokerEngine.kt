package com.example.games.poker

import kotlin.random.Random

/**
 * Urutan bunga (kembang) Capsa Banting / Big Two:
 * Wajik (♦) < Keriting (♣) < Hati (♥) < Sekop (♠)
 */
enum class Suit(
    val power: Int,
    val symbol: String,
    val displayName: String,
    val isRed: Boolean
) {
    DIAMONDS(1, "♦", "Wajik", true),
    CLUBS(2, "♣", "Keriting", false),
    HEARTS(3, "♥", "Hati", true),
    SPADES(4, "♠", "Sekop", false)
}

/**
 * Urutan angka Capsa Banting / Big Two:
 * 3 < 4 < 5 < 6 < 7 < 8 < 9 < 10 < J < Q < K < A < 2 (2 paling tinggi)
 */
enum class Rank(val value: Int, val label: String) {
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K"),
    ACE(14, "A"),
    TWO(15, "2")
}

data class PlayingCard(
    val suit: Suit,
    val rank: Rank
) : Comparable<PlayingCard> {
    fun shortLabel(): String = "${rank.label}${suit.symbol}"

    override fun compareTo(other: PlayingCard): Int {
        val rankCmp = rank.value.compareTo(other.rank.value)
        return if (rankCmp != 0) rankCmp else suit.power.compareTo(other.suit.power)
    }

    val isThreeOfDiamonds: Boolean get() = rank == Rank.THREE && suit == Suit.DIAMONDS
}

enum class ComboType(val displayName: String, val requiredSize: Int, val fiveCardTier: Int) {
    SINGLE("Single", 1, 0),
    PAIR("Pair", 2, 0),
    TRIS("Tris", 3, 0),
    STRAIGHT("Straight", 5, 1),
    FLUSH("Flush", 5, 2),
    FULL_HOUSE("Full House", 5, 3),
    BOMB("Bomb", 4, 4),
    STRAIGHT_FLUSH("Straight Flush", 5, 5);

    val isFiveOrBomb: Boolean get() = fiveCardTier > 0
}

data class EvaluatedCombo(
    val type: ComboType,
    val cards: List<PlayingCard>,
    val primaryRank: Int,
    val suitTieBreakers: List<Int>,
    val rankTieBreakers: List<Int> = emptyList(),
    val label: String
) : Comparable<EvaluatedCombo> {
    override fun compareTo(other: EvaluatedCombo): Int {
        // Bomb & 5-card hierarchy: Straight < Flush < Full House < Bomb < Straight Flush
        if (type.isFiveOrBomb && other.type.isFiveOrBomb && type != other.type) {
            return type.fiveCardTier.compareTo(other.type.fiveCardTier)
        }
        val rankCmp = primaryRank.compareTo(other.primaryRank)
        if (rankCmp != 0) return rankCmp

        val maxR = maxOf(rankTieBreakers.size, other.rankTieBreakers.size)
        for (i in 0 until maxR) {
            val a = rankTieBreakers.getOrElse(i) { 0 }
            val b = other.rankTieBreakers.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }

        val maxS = maxOf(suitTieBreakers.size, other.suitTieBreakers.size)
        for (i in 0 until maxS) {
            val a = suitTieBreakers.getOrElse(i) { 0 }
            val b = other.suitTieBreakers.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}

enum class PokerStreet(val label: String) {
    PLAYING("Bermain"),
    GAME_OVER("Selesai")
}

data class PokerPlayer(
    val name: String,
    val isBot: Boolean,
    val hand: List<PlayingCard> = emptyList(),
    val lastActionLabel: String = "",
    val finishRank: Int? = null
) {
    val isFinished: Boolean get() = finishRank != null || hand.isEmpty()
}

data class PokerGameState(
    val players: List<PokerPlayer>,
    val currentPlayerIndex: Int = 0,
    val currentCombo: EvaluatedCombo? = null,
    val lastPlayByIndex: Int? = null,
    val passedIndices: Set<Int> = emptySet(),
    val discardedHiddenCard: PlayingCard? = null,
    val mustPlayThreeDiamonds: Boolean = true,
    val street: PokerStreet = PokerStreet.PLAYING,
    val finishOrder: List<Int> = emptyList(),
    val roundNumber: Int = 1,
    val trickCount: Int = 1,
    val waitingForHandoff: Boolean = false,
    val lastActionLog: String = ""
) {
    val currentPlayer: PokerPlayer get() = players[currentPlayerIndex]
    val isFreeLead: Boolean get() = currentCombo == null
    val activeUnfinishedIndices: List<Int> get() = players.indices.filter { !players[it].isFinished }
}

object PokerEngine {
    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 4
    val THREE_DIAMONDS = PlayingCard(Suit.DIAMONDS, Rank.THREE)

    fun buildDeck(random: Random = Random.Default): List<PlayingCard> {
        val cards = mutableListOf<PlayingCard>()
        for (s in Suit.entries) {
            for (r in Rank.entries) {
                cards += PlayingCard(s, r)
            }
        }
        return cards.shuffled(random)
    }

    fun startNewGame(
        playerConfigs: List<Pair<String, Boolean>>,
        requireHandoff: Boolean = true,
        roundNumber: Int = 1,
        random: Random = Random.Default
    ): PokerGameState {
        // Capsa Banting / Big Two supports 3..4 players
        val normalizedConfigs = when {
            playerConfigs.size > MAX_PLAYERS -> playerConfigs.take(MAX_PLAYERS)
            playerConfigs.size < MIN_PLAYERS -> buildList {
                addAll(playerConfigs)
                while (size < MIN_PLAYERS) {
                    add("Bot ${size}" to true)
                }
            }
            else -> playerConfigs
        }

        val deck = buildDeck(random).toMutableList()
        val playerCount = normalizedConfigs.size
        val cardsPerPlayer = if (playerCount == 4) 13 else 17

        val players = normalizedConfigs.map { (name, isBot) ->
            val hand = List(cardsPerPlayer) { deck.removeAt(0) }.sorted()
            PokerPlayer(name = name, isBot = isBot, hand = hand)
        }
        // For 3 players, 1 leftover card is discarded face-down
        val hiddenDiscard = if (playerCount == 3) deck.firstOrNull() else null

        val starterIndex = players.indexOfFirst { p -> p.hand.any { it.isThreeOfDiamonds } }
            .coerceAtLeast(0)
        val multipleHumans = players.count { !it.isBot } > 1
        val starter = players[starterIndex]

        return PokerGameState(
            players = players,
            currentPlayerIndex = starterIndex,
            currentCombo = null,
            lastPlayByIndex = null,
            passedIndices = emptySet(),
            discardedHiddenCard = hiddenDiscard,
            mustPlayThreeDiamonds = true,
            street = PokerStreet.PLAYING,
            finishOrder = emptyList(),
            roundNumber = roundNumber,
            trickCount = 1,
            waitingForHandoff = requireHandoff && multipleHumans && !starter.isBot,
            lastActionLog = if (playerCount == 3) {
                "3 pemain (17 kartu, 1 kartu dibuang tertutup). ${starter.name} memegang 3♦ dan wajib jalan pertama!"
            } else {
                "4 pemain (13 kartu masing-masing). ${starter.name} memegang 3♦ dan wajib jalan pertama!"
            }
        )
    }

    /**
     * Evaluates a selected group of 1..5 cards into a valid Capsa Banting combo, or null if invalid.
     */
    fun evaluateCombo(cards: List<PlayingCard>): EvaluatedCombo? {
        if (cards.isEmpty()) return null
        val sorted = cards.sorted()
        val n = sorted.size
        val groups = sorted.groupBy { it.rank }

        return when (n) {
            1 -> {
                val c = sorted[0]
                EvaluatedCombo(
                    type = ComboType.SINGLE,
                    cards = sorted,
                    primaryRank = c.rank.value,
                    suitTieBreakers = listOf(c.suit.power),
                    label = "Single ${c.shortLabel()}"
                )
            }
            2 -> {
                if (groups.size != 1) return null
                val rank = sorted[0].rank
                // Suit tie-break descending so J♠+J♥ beats J♠+J♣
                val suitsDesc = sorted.map { it.suit.power }.sortedDescending()
                EvaluatedCombo(
                    type = ComboType.PAIR,
                    cards = sorted,
                    primaryRank = rank.value,
                    suitTieBreakers = suitsDesc,
                    label = "Pair ${rank.label}"
                )
            }
            3 -> {
                if (groups.size != 1) return null
                val rank = sorted[0].rank
                val suitsDesc = sorted.map { it.suit.power }.sortedDescending()
                EvaluatedCombo(
                    type = ComboType.TRIS,
                    cards = sorted,
                    primaryRank = rank.value,
                    suitTieBreakers = suitsDesc,
                    label = "Tris ${rank.label}"
                )
            }
            4 -> {
                if (groups.size != 1) return null
                val rank = sorted[0].rank
                EvaluatedCombo(
                    type = ComboType.BOMB,
                    cards = sorted,
                    primaryRank = rank.value,
                    suitTieBreakers = listOf(Suit.SPADES.power),
                    label = "Bomb ${rank.label}"
                )
            }
            5 -> {
                val isFlush = sorted.all { it.suit == sorted[0].suit }
                // Straight rule: 5 consecutive ranks; '2' (value 15) cannot be used in a Straight/Straight Flush
                val hasTwo = sorted.any { it.rank == Rank.TWO }
                val distinctValues = sorted.map { it.rank.value }.distinct().sorted()
                val isStraight = !hasTwo &&
                    distinctValues.size == 5 &&
                    distinctValues.last() - distinctValues.first() == 4

                val byCount = groups.entries
                    .sortedWith(compareByDescending<Map.Entry<Rank, List<PlayingCard>>> { it.value.size }.thenByDescending { it.key.value })

                when {
                    isStraight && isFlush -> {
                        val top = sorted.last()
                        EvaluatedCombo(
                            type = ComboType.STRAIGHT_FLUSH,
                            cards = sorted,
                            primaryRank = top.rank.value,
                            suitTieBreakers = listOf(top.suit.power),
                            label = "Straight Flush ${sorted.first().rank.label}-${top.rank.label} ${top.suit.symbol}"
                        )
                    }
                    byCount.size == 2 && byCount[0].value.size == 3 && byCount[1].value.size == 2 -> {
                        val tripleRank = byCount[0].key
                        val pairRank = byCount[1].key
                        EvaluatedCombo(
                            type = ComboType.FULL_HOUSE,
                            cards = sorted,
                            primaryRank = tripleRank.value,
                            suitTieBreakers = byCount[0].value.map { it.suit.power }.sortedDescending(),
                            rankTieBreakers = listOf(pairRank.value),
                            label = "Full House ${tripleRank.label}-${pairRank.label}"
                        )
                    }
                    isFlush -> {
                        val ranksDesc = sorted.map { it.rank.value }.sortedDescending()
                        EvaluatedCombo(
                            type = ComboType.FLUSH,
                            cards = sorted,
                            primaryRank = ranksDesc.first(),
                            suitTieBreakers = listOf(sorted.first().suit.power),
                            rankTieBreakers = ranksDesc.drop(1),
                            label = "Flush ${sorted.first().suit.displayName} (${sorted.last().rank.label} tinggi)"
                        )
                    }
                    isStraight -> {
                        val top = sorted.last()
                        EvaluatedCombo(
                            type = ComboType.STRAIGHT,
                            cards = sorted,
                            primaryRank = top.rank.value,
                            suitTieBreakers = listOf(top.suit.power),
                            label = "Straight ${sorted.first().rank.label}-${top.rank.label}"
                        )
                    }
                    else -> null
                }
            }
            else -> null
        }
    }

    /**
     * Returns null if valid to play against current table state, or an Indonesian error reason.
     */
    fun validatePlay(state: PokerGameState, selectedCards: List<PlayingCard>): String? {
        if (state.street != PokerStreet.PLAYING) return "Permainan sudah selesai."
        if (selectedCards.isEmpty()) return "Pilih minimal 1 kartu terlebih dahulu."
        val combo = evaluateCombo(selectedCards)
            ?: return if (selectedCards.size == 5 && selectedCards.any { it.rank == Rank.TWO }) {
                "Angka 2 tidak boleh masuk Straight / Straight Flush!"
            } else {
                "Kombinasi ${selectedCards.size} kartu tidak sah."
            }

        if (state.mustPlayThreeDiamonds && selectedCards.none { it.isThreeOfDiamonds }) {
            return "Langkah pertama wajib menyertakan kartu 3♦ (3 Wajik)!"
        }

        val tableCombo = state.currentCombo ?: return null
        if (!canBeat(combo, tableCombo)) {
            return when {
                tableCombo.type == ComboType.BOMB && combo.type != ComboType.BOMB && combo.type != ComboType.STRAIGHT_FLUSH ->
                    "Bomb hanya bisa dilawan Bomb lebih tinggi atau Straight Flush!"
                tableCombo.type.isFiveOrBomb && combo.type.isFiveOrBomb && combo.type != tableCombo.type ->
                    "${combo.type.displayName} tidak cukup kuat mengalahkan ${tableCombo.type.displayName}."
                combo.type != tableCombo.type ->
                    "Harus melawan dengan jenis & jumlah yang sama (${tableCombo.type.displayName})!"
                else ->
                    "${combo.label} belum lebih tinggi dari ${tableCombo.label}."
            }
        }
        return null
    }

    fun canBeat(challenger: EvaluatedCombo, target: EvaluatedCombo): Boolean {
        // Bomb (4 cards) beats Straight, Flush, Full House, and lower Bomb. Straight Flush beats Bomb too.
        if (challenger.type.isFiveOrBomb && target.type.isFiveOrBomb) {
            return challenger > target
        }
        // Single, Pair, Tris must match exact type
        if (challenger.type != target.type) return false
        return challenger > target
    }

    fun playCards(
        state: PokerGameState,
        selectedCards: List<PlayingCard>,
        requireHandoff: Boolean = true
    ): PokerGameState {
        val error = validatePlay(state, selectedCards)
        if (error != null) return state

        val combo = evaluateCombo(selectedCards) ?: return state
        val players = state.players.toMutableList()
        val idx = state.currentPlayerIndex
        val p = players[idx]

        val remainingHand = p.hand.toMutableList()
        selectedCards.forEach { card -> remainingHand.remove(card) }

        val finishOrder = state.finishOrder.toMutableList()
        var finishRank: Int? = p.finishRank
        if (remainingHand.isEmpty() && finishRank == null) {
            finishOrder += idx
            finishRank = finishOrder.size
        }

        players[idx] = p.copy(
            hand = remainingHand.sorted(),
            lastActionLabel = if (finishRank != null) "JUARA $finishRank! (${combo.label})" else combo.label,
            finishRank = finishRank
        )

        val logSuffix = if (finishRank != null) " — Habis kartu! JUARA $finishRank!" else ""
        val logMsg = "${p.name} memainkan ${combo.label}$logSuffix"

        // Note: Passing players are NOT permanently eliminated; when someone plays a higher combo,
        // the trick stays open and previously passed players may re-enter if they want!
        val updatedPassed = state.passedIndices - idx

        val stillPlaying = players.indices.filter { !players[it].isFinished }
        if (stillPlaying.size <= 1) {
            if (stillPlaying.size == 1) {
                val lastIdx = stillPlaying.first()
                finishOrder += lastIdx
                val lastRank = finishOrder.size
                players[lastIdx] = players[lastIdx].copy(
                    finishRank = lastRank,
                    lastActionLabel = "JUARA $lastRank"
                )
            }
            return state.copy(
                players = players,
                currentCombo = combo,
                lastPlayByIndex = idx,
                passedIndices = emptySet(),
                mustPlayThreeDiamonds = false,
                street = PokerStreet.GAME_OVER,
                finishOrder = finishOrder,
                waitingForHandoff = false,
                lastActionLog = "$logMsg Permainan selesai!"
            )
        }

        val nextIdx = nextUnfinishedSeat(players, idx)
        val multipleHumans = players.count { !it.isBot && !it.isFinished } > 1
        return state.copy(
            players = players,
            currentPlayerIndex = nextIdx,
            currentCombo = combo,
            lastPlayByIndex = idx,
            passedIndices = updatedPassed,
            mustPlayThreeDiamonds = false,
            finishOrder = finishOrder,
            waitingForHandoff = requireHandoff && multipleHumans && !players[nextIdx].isBot,
            lastActionLog = logMsg
        )
    }

    fun passTurn(
        state: PokerGameState,
        requireHandoff: Boolean = true
    ): PokerGameState {
        if (state.street != PokerStreet.PLAYING) return state
        if (state.currentCombo == null || state.mustPlayThreeDiamonds) return state

        val players = state.players.toMutableList()
        val idx = state.currentPlayerIndex
        val p = players[idx]
        players[idx] = p.copy(lastActionLabel = "Pass")

        val nextPassed = state.passedIndices + idx
        val ownerIdx = state.lastPlayByIndex ?: idx

        // Check if everyone except the combo owner (among unfinished players) has passed
        val allOthersPassed = players.indices.all { seat ->
            seat == ownerIdx || players[seat].isFinished || seat in nextPassed
        }

        if (allOthersPassed) {
            // Trick resets! Owner gets free lead; if owner already finished, next unfinished player leads freely.
            val nextLeader = if (!players[ownerIdx].isFinished) ownerIdx else nextUnfinishedSeat(players, ownerIdx)
            val resetPlayers = players.mapIndexed { i, pl ->
                if (pl.isFinished) pl else pl.copy(lastActionLabel = if (i == nextLeader) "Jalan bebas" else "")
            }
            val multipleHumans = resetPlayers.count { !it.isBot && !it.isFinished } > 1
            return state.copy(
                players = resetPlayers,
                currentPlayerIndex = nextLeader,
                currentCombo = null,
                lastPlayByIndex = null,
                passedIndices = emptySet(),
                trickCount = state.trickCount + 1,
                waitingForHandoff = requireHandoff && multipleHumans && !resetPlayers[nextLeader].isBot,
                lastActionLog = "Semua Pass! ${resetPlayers[nextLeader].name} bebas membuka kombinasi baru."
            )
        }

        val nextIdx = nextUnfinishedSeat(players, idx)
        val multipleHumans = players.count { !it.isBot && !it.isFinished } > 1
        return state.copy(
            players = players,
            currentPlayerIndex = nextIdx,
            passedIndices = nextPassed,
            waitingForHandoff = requireHandoff && multipleHumans && !players[nextIdx].isBot,
            lastActionLog = "${p.name} memilih Pass. Giliran ${players[nextIdx].name}."
        )
    }

    private fun nextUnfinishedSeat(players: List<PokerPlayer>, from: Int): Int {
        for (step in 1..players.size) {
            val idx = (from + step) % players.size
            if (!players[idx].isFinished) return idx
        }
        return from
    }

    /**
     * Generates a smart but fast bot play (or emptyList to Pass).
     */
    fun chooseBotPlay(state: PokerGameState): List<PlayingCard> {
        val hand = state.currentPlayer.hand.sorted()
        if (hand.isEmpty()) return emptyList()

        val candidates = generateCandidateCombos(hand)
        val valid = candidates.filter { validatePlay(state, it.cards) == null }
        if (valid.isEmpty()) return emptyList()

        // Prefer smaller combos and avoid burning Bombs or '2's unless necessary
        val chosen = valid.minWithOrNull(
            compareBy<EvaluatedCombo>(
                { if (it.type == ComboType.BOMB || it.type == ComboType.STRAIGHT_FLUSH) 1 else 0 },
                { if (state.currentCombo == null) -it.cards.size else it.cards.size },
                { it.primaryRank },
                { it.suitTieBreakers.firstOrNull() ?: 0 }
            )
        )
        return chosen?.cards ?: emptyList()
    }

    private fun generateCandidateCombos(hand: List<PlayingCard>): List<EvaluatedCombo> {
        val result = mutableListOf<EvaluatedCombo>()
        val sorted = hand.sorted()
        // Singles
        sorted.forEach { c -> evaluateCombo(listOf(c))?.let(result::add) }

        // Groups by rank (Pairs, Tris, Bombs)
        val byRank = sorted.groupBy { it.rank }
        byRank.values.forEach { group ->
            if (group.size >= 2) {
                for (i in 0 until group.size - 1) {
                    for (j in i + 1 until group.size) {
                        evaluateCombo(listOf(group[i], group[j]))?.let(result::add)
                    }
                }
            }
            if (group.size >= 3) {
                evaluateCombo(group.take(3))?.let(result::add)
            }
            if (group.size == 4) {
                evaluateCombo(group)?.let(result::add)
            }
        }

        // Straights (exclude 2)
        val noTwoByRank = byRank.filterKeys { it != Rank.TWO }
        val rankKeys = noTwoByRank.keys.sortedBy { it.value }
        for (i in 0..rankKeys.size - 5) {
            val window = rankKeys.subList(i, i + 5)
            if (window.last().value - window.first().value == 4) {
                val cards = window.map { noTwoByRank[it]!!.first() }
                evaluateCombo(cards)?.let(result::add)
            }
        }

        // Straight Flushes & Flushes
        sorted.groupBy { it.suit }.values.forEach { suited ->
            if (suited.size >= 5) {
                // Flush using lowest 5 or highest 5
                evaluateCombo(suited.take(5))?.let(result::add)
                evaluateCombo(suited.takeLast(5))?.let(result::add)
                // Straight flushes
                val suitedNoTwo = suited.filter { it.rank != Rank.TWO }
                for (i in 0..suitedNoTwo.size - 5) {
                    val w = suitedNoTwo.subList(i, i + 5)
                    if (w.last().rank.value - w.first().rank.value == 4) {
                        evaluateCombo(w)?.let(result::add)
                    }
                }
            }
        }

        // Full Houses
        val triples = byRank.filterValues { it.size >= 3 }
        val pairs = byRank.filterValues { it.size >= 2 }
        triples.forEach { (trRank, trCards) ->
            pairs.forEach { (prRank, prCards) ->
                if (prRank != trRank) {
                    evaluateCombo(trCards.take(3) + prCards.take(2))?.let(result::add)
                }
            }
        }

        return result.distinctBy { c -> c.cards.map { it.shortLabel() }.sorted() }
    }
}
