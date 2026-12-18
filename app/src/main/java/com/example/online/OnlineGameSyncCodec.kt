package com.example.online

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.GameId
import com.example.data.WordDifficulty
import com.example.games.chess.CastlingRights
import com.example.games.chess.ChessBoardState
import com.example.games.chess.ChessEngine
import com.example.games.chess.ChessMove
import com.example.games.chess.ChessPiece
import com.example.games.chess.ChessStatus
import com.example.games.chess.PieceColor
import com.example.games.chess.PieceType
import com.example.games.chess.Square
import com.example.games.drawguess.CompletedDrawing
import com.example.games.drawguess.DrawGuessEngine
import com.example.games.drawguess.DrawGuessMode
import com.example.games.drawguess.DrawGuessState
import com.example.games.drawguess.DrawPhase
import com.example.games.drawguess.DrawPlayer
import com.example.games.drawguess.DrawStroke
import com.example.games.poker.PlayingCard
import com.example.games.poker.PokerEngine
import com.example.games.poker.PokerGameState
import com.example.games.poker.PokerPlayer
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
import com.example.games.wordguess.WordChainEntry
import com.example.games.wordguess.WordGuessEngine
import com.example.games.wordguess.WordGuessState
import com.example.games.wordguess.WordPhase
import com.example.games.wordguess.WordPlayerScore
import org.json.JSONArray
import org.json.JSONObject

object OnlineGameSyncCodec {

    fun createInitialGameJson(gameId: GameId, playerNames: List<String>): String {
        val safeNames = playerNames.ifEmpty { listOf("Pemain 1", "Pemain 2") }
        return when (gameId) {
            GameId.CHESS -> encodeChess(ChessEngine.initialBoardState())
            GameId.WORD_GUESS -> encodeWordGuess(
                WordGuessEngine.createInitialState(safeNames, WordDifficulty.MEDIUM, totalRounds = 5)
            )
            GameId.UNO -> encodeUno(
                UnoEngine.startNewGame(
                    playerConfigs = safeNames.map { it to false },
                    rules = UnoRulesConfig(allowDrawStacking = true, enforceUnoPenalty = true)
                ).copy(waitingForHandoff = false)
            )
            GameId.UNO_FLIP -> encodeUnoFlip(
                UnoFlipEngine.startNewGame(
                    playerConfigs = safeNames.map { it to false }
                ).copy(waitingForHandoff = false)
            )
            GameId.UNO_NO_MERCY -> encodeUnoNoMercy(
                UnoNoMercyEngine.startNewGame(
                    playerConfigs = safeNames.map { it to false },
                    config = NoMercyConfig(mercyLimit = 25, allowStacking = true)
                ).copy(waitingForHandoff = false)
            )
            GameId.DRAW_GUESS -> encodeDrawGuess(
                DrawGuessEngine.createInitialState(safeNames, DrawGuessMode.INDIVIDUAL, totalRounds = 5)
            )
            GameId.POKER -> encodePoker(
                PokerEngine.startNewGame(
                    playerConfigs = safeNames.map { it to false },
                    requireHandoff = false
                )
            )
        }
    }

    // ---- CHESS ----
    fun encodeChess(s: ChessBoardState): String {
        val root = JSONObject()
        val boardArr = JSONArray()
        for (r in 0..7) {
            val rowArr = JSONArray()
            for (c in 0..7) {
                val p = s.board[r][c]
                rowArr.put(if (p == null) "" else "${p.color.name}:${p.type.name}")
            }
            boardArr.put(rowArr)
        }
        root.put("board", boardArr)
        root.put("turn", s.turn.name)
        root.put("wks", s.castlingRights.whiteKingSide)
        root.put("wqs", s.castlingRights.whiteQueenSide)
        root.put("bks", s.castlingRights.blackKingSide)
        root.put("bqs", s.castlingRights.blackQueenSide)
        root.put("epR", s.enPassantTarget?.row ?: -1)
        root.put("epC", s.enPassantTarget?.col ?: -1)
        root.put("status", s.status.name)
        root.put("winner", s.winner?.name ?: "")
        val histArr = JSONArray()
        s.moveHistory.takeLast(60).forEach { m ->
            histArr.put(JSONObject().apply {
                put("fr", m.from.row)
                put("fc", m.from.col)
                put("tr", m.to.row)
                put("tc", m.to.col)
                put("pc", m.piece.color.name)
                put("pt", m.piece.type.name)
                put("prom", m.promotion?.name ?: "")
                put("cks", m.isCastlingKingSide)
                put("cqs", m.isCastlingQueenSide)
                put("ep", m.isEnPassant)
            })
        }
        root.put("history", histArr)
        return root.toString()
    }

    fun decodeChess(json: String): ChessBoardState {
        return try {
            val root = JSONObject(json)
            val boardArr = root.getJSONArray("board")
            val board = List(8) { r ->
                val rowArr = boardArr.getJSONArray(r)
                List(8) { c ->
                    val token = rowArr.optString(c)
                    if (token.isNullOrBlank()) null else {
                        val parts = token.split(":")
                        ChessPiece(PieceColor.valueOf(parts[0]), PieceType.valueOf(parts[1]))
                    }
                }
            }
            val epR = root.optInt("epR", -1)
            val epC = root.optInt("epC", -1)
            val ep = if (epR in 0..7 && epC in 0..7) Square(epR, epC) else null
            val histArr = root.optJSONArray("history") ?: JSONArray()
            val hist = buildList {
                for (i in 0 until histArr.length()) {
                    val o = histArr.getJSONObject(i)
                    add(
                        ChessMove(
                            from = Square(o.getInt("fr"), o.getInt("fc")),
                            to = Square(o.getInt("tr"), o.getInt("tc")),
                            piece = ChessPiece(PieceColor.valueOf(o.getString("pc")), PieceType.valueOf(o.getString("pt"))),
                            promotion = o.optString("prom").takeIf { it.isNotBlank() }?.let { PieceType.valueOf(it) },
                            isCastlingKingSide = o.optBoolean("cks", false),
                            isCastlingQueenSide = o.optBoolean("cqs", false),
                            isEnPassant = o.optBoolean("ep", false)
                        )
                    )
                }
            }
            val winnerStr = root.optString("winner")
            ChessBoardState(
                board = board,
                turn = PieceColor.valueOf(root.optString("turn", "WHITE")),
                castlingRights = CastlingRights(
                    whiteKingSide = root.optBoolean("wks", true),
                    whiteQueenSide = root.optBoolean("wqs", true),
                    blackKingSide = root.optBoolean("bks", true),
                    blackQueenSide = root.optBoolean("bqs", true)
                ),
                enPassantTarget = ep,
                moveHistory = hist,
                lastMove = hist.lastOrNull(),
                status = ChessStatus.valueOf(root.optString("status", "IN_PROGRESS")),
                winner = winnerStr.takeIf { it.isNotBlank() }?.let { PieceColor.valueOf(it) }
            )
        } catch (_: Throwable) {
            ChessEngine.initialBoardState()
        }
    }

    // ---- WORD GUESS ----
    fun encodeWordGuess(s: WordGuessState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("score", p.score)
                    })
                }
            })
            put("difficulty", s.difficulty.name)
            put("selectedCategory", s.selectedCategory.name)
            put("activeCategory", s.activeCategory.name)
            put("totalRounds", s.totalRounds)
            put("currentRound", s.currentRound)
            put("currentPlayerIndex", s.currentPlayerIndex)
            put("phase", s.phase.name)
            put("startingLetter", s.startingLetter.toString())
            put("requiredLetter", s.requiredLetter.toString())
            put("chain", JSONArray().apply {
                s.chain.forEach { c ->
                    put(JSONObject().apply {
                        put("playerName", c.playerName)
                        put("word", c.word)
                        put("startLetter", c.startLetter.toString())
                        put("endLetter", c.endLetter.toString())
                        put("pointsEarned", c.pointsEarned)
                        put("categoryLabel", c.categoryLabel)
                    })
                }
            })
            put("usedWords", JSONArray(s.usedWords.toList()))
            put("remainingSeconds", s.remainingSeconds)
            put("lastEliminatedOrPassed", s.lastEliminatedOrPassed ?: "")
        }.toString()
    }

    fun decodeWordGuess(json: String, fallbackNames: List<String>): WordGuessState {
        return try {
            val o = JSONObject(json)
            val playersArr = o.getJSONArray("players")
            val players = List(playersArr.length()) { i ->
                val p = playersArr.getJSONObject(i)
                WordPlayerScore(p.getString("name"), p.getInt("score"))
            }
            val chainArr = o.optJSONArray("chain") ?: JSONArray()
            val chain = List(chainArr.length()) { i ->
                val c = chainArr.getJSONObject(i)
                WordChainEntry(
                    playerName = c.getString("playerName"),
                    word = c.getString("word"),
                    startLetter = c.getString("startLetter").firstOrNull() ?: 'A',
                    endLetter = c.getString("endLetter").firstOrNull() ?: 'A',
                    pointsEarned = c.getInt("pointsEarned"),
                    categoryLabel = c.optString("categoryLabel", "")
                )
            }
            val usedArr = o.optJSONArray("usedWords") ?: JSONArray()
            val used = buildSet { for (i in 0 until usedArr.length()) add(usedArr.getString(i)) }
            val selCat = runCatching {
                WordChainCategory.valueOf(o.optString("selectedCategory", "RANDOM"))
            }.getOrDefault(WordChainCategory.RANDOM)
            val actCat = runCatching {
                WordChainCategory.valueOf(o.optString("activeCategory", "ANIMALS"))
            }.getOrDefault(WordChainCategory.ANIMALS)
            WordGuessState(
                players = players,
                difficulty = WordDifficulty.valueOf(o.optString("difficulty", "MEDIUM")),
                totalRounds = o.optInt("totalRounds", 5),
                currentRound = o.optInt("currentRound", 1),
                currentPlayerIndex = o.optInt("currentPlayerIndex", 0),
                phase = WordPhase.valueOf(o.optString("phase", "ACTIVE_TURN")),
                selectedCategory = selCat,
                activeCategory = if (actCat == WordChainCategory.RANDOM) WordChainCategory.ANIMALS else actCat,
                startingLetter = o.optString("startingLetter", "D").firstOrNull() ?: 'D',
                requiredLetter = o.optString("requiredLetter", "D").firstOrNull() ?: 'D',
                chain = chain,
                usedWords = used,
                remainingSeconds = o.optInt("remainingSeconds", 40),
                lastEliminatedOrPassed = o.optString("lastEliminatedOrPassed").takeIf { it.isNotBlank() }
            )
        } catch (_: Throwable) {
            WordGuessEngine.createInitialState(fallbackNames, WordDifficulty.MEDIUM, 5)
        }
    }

    // ---- UNO ----
    private fun encodeUnoCard(c: UnoCard) = JSONObject().apply {
        put("id", c.id)
        put("c", c.color.name)
        put("v", c.value.name)
    }

    private fun decodeUnoCard(o: JSONObject) = UnoCard(
        id = o.getInt("id"),
        color = PartyCardColor.valueOf(o.getString("c")),
        value = UnoValue.valueOf(o.getString("v"))
    )

    fun encodeUno(s: UnoGameState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("calledUno", p.calledUno)
                        put("hand", JSONArray().apply { p.hand.forEach { put(encodeUnoCard(it)) } })
                    })
                }
            })
            put("drawPile", JSONArray().apply { s.drawPile.forEach { put(encodeUnoCard(it)) } })
            put("discardPile", JSONArray().apply { s.discardPile.forEach { put(encodeUnoCard(it)) } })
            put("activeColor", s.activeColor.name)
            put("currentPlayerIndex", s.currentPlayerIndex)
            put("direction", s.direction)
            put("pendingDrawPenalty", s.pendingDrawPenalty)
            put("waitingForColorChoice", s.waitingForColorChoice)
            put("lastActionLog", s.lastActionLog)
            put("winnerIndex", s.winnerIndex ?: -1)
        }.toString()
    }

    fun decodeUno(json: String, fallbackNames: List<String>): UnoGameState {
        return try {
            val o = JSONObject(json)
            val pArr = o.getJSONArray("players")
            val players = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                val hArr = po.getJSONArray("hand")
                UnoPlayer(
                    name = po.getString("name"),
                    isBot = false,
                    hand = List(hArr.length()) { j -> decodeUnoCard(hArr.getJSONObject(j)) },
                    calledUno = po.optBoolean("calledUno", false)
                )
            }
            val dArr = o.getJSONArray("drawPile")
            val draw = List(dArr.length()) { decodeUnoCard(dArr.getJSONObject(it)) }
            val disArr = o.getJSONArray("discardPile")
            val discard = List(disArr.length()) { decodeUnoCard(disArr.getJSONObject(it)) }
            val w = o.optInt("winnerIndex", -1)
            UnoGameState(
                players = players,
                drawPile = draw,
                discardPile = discard,
                activeColor = PartyCardColor.valueOf(o.getString("activeColor")),
                currentPlayerIndex = o.optInt("currentPlayerIndex", 0),
                direction = o.optInt("direction", 1),
                pendingDrawPenalty = o.optInt("pendingDrawPenalty", 0),
                rules = UnoRulesConfig(allowDrawStacking = true, enforceUnoPenalty = true),
                waitingForColorChoice = o.optBoolean("waitingForColorChoice", false),
                waitingForHandoff = false,
                lastActionLog = o.optString("lastActionLog", ""),
                winnerIndex = if (w >= 0) w else null
            )
        } catch (_: Throwable) {
            UnoEngine.startNewGame(fallbackNames.map { it to false }).copy(waitingForHandoff = false)
        }
    }

    // ---- UNO FLIP ----
    private fun encodeFlipCard(c: FlipCard) = JSONObject().apply {
        put("id", c.id)
        put("lc", c.light.color.name)
        put("lv", c.light.value.name)
        put("dc", c.dark.color.name)
        put("dv", c.dark.value.name)
    }

    private fun decodeFlipCard(o: JSONObject) = FlipCard(
        id = o.getInt("id"),
        light = FlipFace(PartyCardColor.valueOf(o.getString("lc")), FlipValue.valueOf(o.getString("lv"))),
        dark = FlipFace(PartyCardColor.valueOf(o.getString("dc")), FlipValue.valueOf(o.getString("dv")))
    )

    fun encodeUnoFlip(s: UnoFlipState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("calledUno", p.calledUno)
                        put("hand", JSONArray().apply { p.hand.forEach { put(encodeFlipCard(it)) } })
                    })
                }
            })
            put("drawPile", JSONArray().apply { s.drawPile.forEach { put(encodeFlipCard(it)) } })
            put("discardPile", JSONArray().apply { s.discardPile.forEach { put(encodeFlipCard(it)) } })
            put("darkSide", s.isDarkSide)
            put("activeColor", s.activeColor.name)
            put("currentPlayerIndex", s.currentPlayerIndex)
            put("direction", s.direction)
            put("waitingForColorChoice", s.waitingForColorChoice)
            put("flipCount", s.flipAnimationCount)
            put("lastActionLog", s.lastActionLog)
            put("winnerIndex", s.winnerIndex ?: -1)
        }.toString()
    }

    fun decodeUnoFlip(json: String, fallbackNames: List<String>): UnoFlipState {
        return try {
            val o = JSONObject(json)
            val pArr = o.getJSONArray("players")
            val players = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                val hArr = po.getJSONArray("hand")
                FlipPlayer(
                    name = po.getString("name"),
                    isBot = false,
                    hand = List(hArr.length()) { j -> decodeFlipCard(hArr.getJSONObject(j)) },
                    calledUno = po.optBoolean("calledUno", false)
                )
            }
            val dArr = o.getJSONArray("drawPile")
            val draw = List(dArr.length()) { decodeFlipCard(dArr.getJSONObject(it)) }
            val disArr = o.getJSONArray("discardPile")
            val discard = List(disArr.length()) { decodeFlipCard(disArr.getJSONObject(it)) }
            val w = o.optInt("winnerIndex", -1)
            UnoFlipState(
                players = players,
                drawPile = draw,
                discardPile = discard,
                isDarkSide = o.optBoolean("darkSide", false),
                activeColor = PartyCardColor.valueOf(o.getString("activeColor")),
                currentPlayerIndex = o.optInt("currentPlayerIndex", 0),
                direction = o.optInt("direction", 1),
                waitingForColorChoice = o.optBoolean("waitingForColorChoice", false),
                waitingForHandoff = false,
                flipAnimationCount = o.optInt("flipCount", 0),
                lastActionLog = o.optString("lastActionLog", ""),
                winnerIndex = if (w >= 0) w else null
            )
        } catch (_: Throwable) {
            UnoFlipEngine.startNewGame(fallbackNames.map { it to false }).copy(waitingForHandoff = false)
        }
    }

    // ---- UNO NO MERCY ----
    private fun encodeNoMercyCard(c: NoMercyCard) = JSONObject().apply {
        put("id", c.id)
        put("c", c.color.name)
        put("v", c.value.name)
    }

    private fun decodeNoMercyCard(o: JSONObject) = NoMercyCard(
        id = o.getInt("id"),
        color = PartyCardColor.valueOf(o.getString("c")),
        value = NoMercyValue.valueOf(o.getString("v"))
    )

    fun encodeUnoNoMercy(s: UnoNoMercyState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("eliminated", p.isEliminated)
                        put("calledUno", p.calledUno)
                        put("hand", JSONArray().apply { p.hand.forEach { put(encodeNoMercyCard(it)) } })
                    })
                }
            })
            put("drawPile", JSONArray().apply { s.drawPile.forEach { put(encodeNoMercyCard(it)) } })
            put("discardPile", JSONArray().apply { s.discardPile.forEach { put(encodeNoMercyCard(it)) } })
            put("activeColor", s.activeColor.name)
            put("currentPlayerIndex", s.currentPlayerIndex)
            put("direction", s.direction)
            put("pendingPenalty", s.pendingPenalty)
            put("pendingMinDrawPower", s.pendingMinDrawPower)
            put("waitingForColorChoice", s.waitingForColorChoice)
            put("waitingForSwapTarget", s.waitingForSwapTarget)
            put("lastActionLog", s.lastActionLog)
            put("winnerIndex", s.winnerIndex ?: -1)
        }.toString()
    }

    fun decodeUnoNoMercy(json: String, fallbackNames: List<String>): UnoNoMercyState {
        return try {
            val o = JSONObject(json)
            val pArr = o.getJSONArray("players")
            val players = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                val hArr = po.getJSONArray("hand")
                NoMercyPlayer(
                    name = po.getString("name"),
                    isBot = false,
                    hand = List(hArr.length()) { j -> decodeNoMercyCard(hArr.getJSONObject(j)) },
                    isEliminated = po.optBoolean("eliminated", false),
                    calledUno = po.optBoolean("calledUno", false)
                )
            }
            val dArr = o.getJSONArray("drawPile")
            val draw = List(dArr.length()) { decodeNoMercyCard(dArr.getJSONObject(it)) }
            val disArr = o.getJSONArray("discardPile")
            val discard = List(disArr.length()) { decodeNoMercyCard(disArr.getJSONObject(it)) }
            val w = o.optInt("winnerIndex", -1)
            UnoNoMercyState(
                players = players,
                drawPile = draw,
                discardPile = discard,
                activeColor = PartyCardColor.valueOf(o.getString("activeColor")),
                currentPlayerIndex = o.optInt("currentPlayerIndex", 0),
                direction = o.optInt("direction", 1),
                pendingPenalty = o.optInt("pendingPenalty", 0),
                pendingMinDrawPower = o.optInt("pendingMinDrawPower", 0),
                config = NoMercyConfig(25, true),
                waitingForColorChoice = o.optBoolean("waitingForColorChoice", false),
                waitingForSwapTarget = o.optBoolean("waitingForSwapTarget", false),
                waitingForHandoff = false,
                lastActionLog = o.optString("lastActionLog", ""),
                winnerIndex = if (w >= 0) w else null
            )
        } catch (_: Throwable) {
            UnoNoMercyEngine.startNewGame(fallbackNames.map { it to false }).copy(waitingForHandoff = false)
        }
    }

    // ---- DRAW GUESS ----
    fun encodeDrawGuess(s: DrawGuessState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("teamIndex", p.teamIndex)
                        put("score", p.score)
                    })
                }
            })
            put("totalRounds", s.totalRounds)
            put("currentRound", s.currentRound)
            put("phase", s.phase.name)
            put("promptPickerIndex", s.promptPickerIndex)
            put("drawerIndex", s.drawerIndex)
            put("prompts", JSONObject().apply {
                s.playerPrompts.forEach { (k, v) -> put(k.toString(), v) }
            })
            put("drawings", JSONArray().apply {
                s.completedDrawings.forEach { cd ->
                    put(JSONObject().apply {
                        put("drawerIndex", cd.drawerIndex)
                        put("drawerName", cd.drawerName)
                        put("secretPrompt", cd.secretPrompt)
                        put("strokes", JSONArray().apply {
                            cd.strokes.forEach { st ->
                                put(JSONObject().apply {
                                    put("color", st.color.toArgb())
                                    put("w", st.strokeWidth.toDouble())
                                    put("pts", JSONArray().apply {
                                        // Downsample dense strokes slightly to fit Firestore 200KB cap comfortably
                                        val step = if (st.points.size > 40) 2 else 1
                                        for (idx in st.points.indices step step) {
                                            put(st.points[idx].x.toInt())
                                            put(st.points[idx].y.toInt())
                                        }
                                    })
                                })
                            }
                        })
                    })
                }
            })
            put("guessingDrawingIndex", s.guessingDrawingIndex)
            put("guessedBy", s.guessedByPlayerName ?: "")
            put("roundPts", s.roundPointsAwarded)
        }.toString()
    }

    fun decodeDrawGuess(json: String, fallbackNames: List<String>): DrawGuessState {
        return try {
            val o = JSONObject(json)
            val pArr = o.getJSONArray("players")
            val players = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                DrawPlayer(po.getString("name"), po.optInt("teamIndex", i % 2), po.optInt("score", 0))
            }
            val promptsObj = o.optJSONObject("prompts") ?: JSONObject()
            val promptMap = buildMap {
                val keys = promptsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    k.toIntOrNull()?.let { put(it, promptsObj.getString(k)) }
                }
            }
            val drawingsArr = o.optJSONArray("drawings") ?: JSONArray()
            val drawings = List(drawingsArr.length()) { i ->
                val d = drawingsArr.getJSONObject(i)
                val sArr = d.optJSONArray("strokes") ?: JSONArray()
                val strokes = List(sArr.length()) { j ->
                    val so = sArr.getJSONObject(j)
                    val ptsArr = so.getJSONArray("pts")
                    val pts = buildList {
                        var idx = 0
                        while (idx + 1 < ptsArr.length()) {
                            add(Offset(ptsArr.getInt(idx).toFloat(), ptsArr.getInt(idx + 1).toFloat()))
                            idx += 2
                        }
                    }
                    DrawStroke(
                        points = pts,
                        color = Color(so.getInt("color")),
                        strokeWidth = so.optDouble("w", 10.0).toFloat()
                    )
                }
                CompletedDrawing(
                    drawerIndex = d.getInt("drawerIndex"),
                    drawerName = d.getString("drawerName"),
                    secretPrompt = d.getString("secretPrompt"),
                    strokes = strokes
                )
            }
            DrawGuessState(
                mode = DrawGuessMode.INDIVIDUAL,
                players = players,
                totalRounds = o.optInt("totalRounds", 5),
                currentRound = o.optInt("currentRound", 1),
                phase = DrawPhase.valueOf(o.optString("phase", "HANDOFF_TO_PROMPT")),
                promptPickerIndex = o.optInt("promptPickerIndex", 0),
                promptChoices = DrawGuessEngine.pickPromptChoices(emptySet()),
                playerPrompts = promptMap,
                drawerIndex = o.optInt("drawerIndex", 0),
                completedDrawings = drawings,
                guessingDrawingIndex = o.optInt("guessingDrawingIndex", 0),
                guessedByPlayerName = o.optString("guessedBy").takeIf { it.isNotBlank() },
                roundPointsAwarded = o.optInt("roundPts", 0)
            )
        } catch (_: Throwable) {
            DrawGuessEngine.createInitialState(fallbackNames, DrawGuessMode.INDIVIDUAL, 5)
        }
    }

    // ---- CAPSA BANTING / BIG TWO (route: poker) ----
    private fun encodePlayingCard(c: PlayingCard): String = "${c.suit.name}:${c.rank.name}"

    private fun decodePlayingCard(token: String): PlayingCard {
        val parts = token.split(":")
        return PlayingCard(Suit.valueOf(parts[0]), Rank.valueOf(parts[1]))
    }

    fun encodePoker(s: PokerGameState): String {
        return JSONObject().apply {
            put("players", JSONArray().apply {
                s.players.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("last", p.lastActionLabel)
                        put("rank", p.finishRank ?: -1)
                        put("hand", JSONArray().apply { p.hand.forEach { put(encodePlayingCard(it)) } })
                    })
                }
            })
            put("turn", s.currentPlayerIndex)
            put("combo", JSONArray().apply { s.currentCombo?.cards?.forEach { put(encodePlayingCard(it)) } })
            put("lastBy", s.lastPlayByIndex ?: -1)
            put("passed", JSONArray().apply { s.passedIndices.forEach { put(it) } })
            put("hidden", s.discardedHiddenCard?.let { encodePlayingCard(it) } ?: "")
            put("must3D", s.mustPlayThreeDiamonds)
            put("street", s.street.name)
            put("finish", JSONArray().apply { s.finishOrder.forEach { put(it) } })
            put("round", s.roundNumber)
            put("trick", s.trickCount)
            put("log", s.lastActionLog)
        }.toString()
    }

    fun decodePoker(json: String, fallbackNames: List<String>): PokerGameState {
        return try {
            val o = JSONObject(json)
            val pArr = o.getJSONArray("players")
            val players = List(pArr.length()) { i ->
                val po = pArr.getJSONObject(i)
                val hArr = po.optJSONArray("hand") ?: JSONArray()
                val fr = po.optInt("rank", -1)
                PokerPlayer(
                    name = po.getString("name"),
                    isBot = false,
                    hand = List(hArr.length()) { j -> decodePlayingCard(hArr.getString(j)) }.sorted(),
                    lastActionLabel = po.optString("last", ""),
                    finishRank = if (fr > 0) fr else null
                )
            }
            val comboArr = o.optJSONArray("combo") ?: JSONArray()
            val comboCards = List(comboArr.length()) { decodePlayingCard(comboArr.getString(it)) }
            val currentCombo = if (comboCards.isNotEmpty()) PokerEngine.evaluateCombo(comboCards) else null
            val passedArr = o.optJSONArray("passed") ?: JSONArray()
            val passed = buildSet { for (i in 0 until passedArr.length()) add(passedArr.getInt(i)) }
            val finishArr = o.optJSONArray("finish") ?: JSONArray()
            val finishOrder = List(finishArr.length()) { finishArr.getInt(it) }
            val hiddenStr = o.optString("hidden", "")
            val lastBy = o.optInt("lastBy", -1)
            PokerGameState(
                players = players,
                currentPlayerIndex = o.optInt("turn", 0),
                currentCombo = currentCombo,
                lastPlayByIndex = if (lastBy >= 0) lastBy else null,
                passedIndices = passed,
                discardedHiddenCard = hiddenStr.takeIf { it.isNotBlank() }?.let { decodePlayingCard(it) },
                mustPlayThreeDiamonds = o.optBoolean("must3D", false),
                street = runCatching { PokerStreet.valueOf(o.optString("street", "PLAYING")) }.getOrDefault(PokerStreet.PLAYING),
                finishOrder = finishOrder,
                roundNumber = o.optInt("round", 1),
                trickCount = o.optInt("trick", 1),
                waitingForHandoff = false,
                lastActionLog = o.optString("log", "")
            )
        } catch (_: Throwable) {
            PokerEngine.startNewGame(fallbackNames.map { it to false }, requireHandoff = false)
        }
    }
}
