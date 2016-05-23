package com.tsiemens.bridgescore

import org.junit.Test
import org.junit.Assert.*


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
                        declarer: Seat, mySeat: Seat) :BridgeBoard {
        return BridgeBoard(boardNo = boardNo,
                level = level,
                suit = suit,
                doubled = doubled,
                tricks = 6 + level + plusOrMinus,
                declarer = declarer,
                mySeat = mySeat)
    }

    @Test
    fun testDuplicateScore() {

        val boards = arrayOf(
                Pair( board(1, 4, SP, U, 0, N, N), 420 ), // game
                Pair( board(2, 4, SP, U, 0, N, N), 620 ), // vul game
                Pair( board(1, 5, C, X, 0, N, N), 550 ), // game doubled
                Pair( board(1, 5, C, XX, 2, N, N), 1200 ), // game redoubled with overtricks
                Pair( board(4, 5, C, XX, 2, N, N), 1800 ), // game redoubled v with overtricks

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
}
