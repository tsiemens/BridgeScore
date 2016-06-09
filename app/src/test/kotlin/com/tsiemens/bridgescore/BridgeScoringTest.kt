package com.tsiemens.bridgescore

import com.tsiemens.bridgescore.orm.BridgeBoard
import org.junit.Test
import org.junit.Assert.*
import java.util.*


class BridgeScoringTest {

    val N = Seat.north
    val S = Seat.south
    val E = Seat.east
    val W = Seat.west

    val SP = Suit.spades
    val H = Suit.hearts
    val D = Suit.diamonds
    val C = Suit.clubs
    val NT = Suit.noTrumps

    val U = Doubled.undoubled
    val X = Doubled.doubled
    val XX = Doubled.redoubled

    fun board(boardNo: Int, level: Int, suit: Suit, doubled: Doubled, plusOrMinus: Int,
                        declarer: Seat, mySeat: Seat, id: Long = 0L) : BridgeBoard {
        val board = BridgeBoard(boardNumber = boardNo,
                level = level,
                suit = suit,
                doubled = doubled,
                tricks = 6 + level + plusOrMinus,
                declarer = declarer,
                mySeat = mySeat)
        board.id = id
        return board
    }

    @Test
    fun testDuplicateScore() {

        val boards = arrayOf(
                Pair( board(1, 4, SP, U, 0, N, N), 420 ), // game
                Pair( board(2, 4, SP, U, 0, N, N), 620 ), // vul game
                Pair( board(1, 5, C, X, 0, N, N), 550 ), // game doubled
                Pair( board(1, 5, C, XX, 2, N, N), 1200 ), // game redoubled with overtricks
                Pair( board(4, 5, C, XX, 2, N, N), 1800 ), // game redoubled v with overtricks

                Pair( board(1, 1, D, U, 0, N, N), 70 ), // part score minor
                Pair( board(1, 1, H, U, 0, N, E), -80 ), // part score major
                Pair( board(1, 1, NT, U, 0, N, N), 90 ), // part score no trumps
                Pair( board(1, 1, D, U, -2, N, N), -100 ), // part score minor down
                Pair( board(1, 1, D, X, 0, N, N), 140 ), // part score minor doubled
                Pair( board(1, 3, D, X, 0, N, N), 470 ), // part score minor doubled into game
                Pair( board(1, 2, D, XX, 0, N, N), 560 ), // part score minor redoubled into game
                Pair( board(4, 1, D, XX, 3, N, N), 1430 ), // part score minor redoubled v

                Pair( board(1, 2, H, U, 2, N, S), 170 ), // part score major overtricks
                Pair( board(4, 2, H, U, 2, N, S), 170 ), // part score major overtricks v
                Pair( board(1, 2, H, X, 2, N, S), 670 ), // part score major overtricks x
                Pair( board(4, 2, H, X, 2, N, S), 1070 ), // part score major overtricks v x
                Pair( board(1, 2, H, XX, 2, N, E), -1040 ), // part score major overtricks xx
                Pair( board(4, 2, H, XX, 2, N, S), 1640 ), // part score major overtricks v xx

                Pair( board(1, 4, H, U, -1, E, N), 50 ), // -1
                Pair( board(1, 4, H, U, -4, E, W), -200 ), // -4
                Pair( board(4, 2, H, U, -1, E, W), -100 ), // -1 v
                Pair( board(1, 2, H, X, -1, E, W), -100 ), // -1 X
                Pair( board(4, 2, H, X, -2, E, W), -500 ), // -1 v X
                Pair( board(1, 2, H, XX, -6, E, W), -2800 ), // -1 XX
                Pair( board(4, 2, H, XX, -6, E, W), -3400 ), // -1 v XX

                Pair( board(3, 6, NT, U, 0, N, S), 990 ), // small slam
                Pair( board(3, 6, NT, U, 1, E, W), 1470 ), // small slam vul
                Pair( board(8, 7, D, U, 0, S, N), 1440 ), // vs grand slam
                Pair( board(4, 7, D, U, 0, N, E), -2140 ) // vs grand slam vul
        )

        for(b in boards) {
            System.out.println("Test Duplicate score for " + b.first.toString())
            assertEquals(b.second, duplicateBoardScore(b.first))
        }
    }

    @Test
    fun matchpointTest() {
        val boards = ArrayList<BridgeBoard>()
        boards.add( board(1, 4, SP, U, 0, N, N, id=1) )
        boards.add( board(1, 4, SP, U, 1, N, N, id=2) )
        boards.add( board(1, 4, SP, U, 2, N, N, id=3) )

        val matchpoints = boardMatchpoints(boards)
        assertEquals(matchpoints[1], 0.0f)
        assertEquals(matchpoints[2], 1.0f)
        assertEquals(matchpoints[3], 2.0f)
    }

    @Test
    fun matchpointTestEqual() {
        val boards = ArrayList<BridgeBoard>()
        boards.add( board(1, 4, SP, U, 0, N, N, id=1) )
        boards.add( board(1, 4, SP, U, 2, N, N, id=2) )
        boards.add( board(1, 4, SP, U, 1, N, N, id=3) )
        boards.add( board(1, 4, SP, U, 2, N, N, id=4) )
        boards.add( board(1, 4, SP, U, -1, N, N, id=5) )
        boards.add( board(1, 4, SP, U, 1, N, N, id=6) )

        val matchpoints = boardMatchpoints(boards)
        assertEquals(matchpoints[1], 1.0f)
        assertEquals(matchpoints[2], 4.5f)
        assertEquals(matchpoints[3], 2.5f)
        assertEquals(matchpoints[4], 4.5f)
        assertEquals(matchpoints[5], 0.0f)
        assertEquals(matchpoints[6], 2.5f)
    }

    @Test
    fun matchpointTestSingle() {
        val boards = ArrayList<BridgeBoard>()
        boards.add( board(1, 4, SP, U, 0, N, N, id=1) )

        val matchpoints = boardMatchpoints(boards)
        assertEquals(matchpoints[1], 0.0f)
    }

    @Test
    fun matchpointTestAllSame() {
        val boards = ArrayList<BridgeBoard>()
        boards.add( board(1, 4, SP, U, 0, N, N, id=1) )
        boards.add( board(1, 4, SP, U, 0, N, N, id=2) )
        boards.add( board(1, 4, SP, U, 0, N, N, id=3) )

        val matchpoints = boardMatchpoints(boards)
        assertEquals(matchpoints[1], 1.0f)
        assertEquals(matchpoints[2], 1.0f)
        assertEquals(matchpoints[3], 1.0f)
    }
}
