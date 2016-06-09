package com.tsiemens.bridgescore

import android.util.LongSparseArray
import com.tsiemens.bridgescore.orm.BridgeBoard
import java.util.*

fun duplicateBoardVulnerability(boardNo: Int): Vulnerability {
    return when((boardNo - 1) % 16) {
        0, 7, 10, 13 -> Vulnerability.none
        1, 4, 11, 14 -> Vulnerability.ns
        2, 5, 8, 15 -> Vulnerability.ew
        3, 6, 9, 12 -> Vulnerability.both
        else -> throw AssertionError(boardNo.toString())
    }
}

fun duplicateContractVulnerability(board: BridgeBoard): Boolean {
    val vulTeams = duplicateBoardVulnerability(board.boardNumber)
    return vulTeams == Vulnerability.both || when(board.declarer) {
        Seat.invalid -> throw IllegalStateException()
        Seat.north -> vulTeams == Vulnerability.ns
        Seat.east -> vulTeams == Vulnerability.ew
        Seat.south -> vulTeams == Vulnerability.ns
        Seat.west -> vulTeams == Vulnerability.ew
    }
}

fun bridgeContractPoints(board: BridgeBoard): Int {
    val contractTricks = if(board.relativeTricks() >= 0) board.level else 0

    var contractTrickPoints =  when(board.suit) {
        Suit.invalid -> throw IllegalStateException()
        Suit.clubs, Suit.diamonds -> 20 * contractTricks
        Suit.hearts, Suit.spades -> 30 * contractTricks
        Suit.noTrumps -> if(contractTricks > 0) ( 30 * contractTricks ) + 10 else 0
    }
    if(board.doubled == Doubled.doubled) {
        contractTrickPoints *= 2
    } else if (board.doubled == Doubled.redoubled) {
        contractTrickPoints *= 4
    }
    return contractTrickPoints
}

fun bridgeOtherAboveLineScore(board: BridgeBoard, vulnerable: Boolean): Int {
    doAssert(board.doubled != Doubled.invalid)

    val relTricks = board.relativeTricks()
    val overTricks = if(relTricks > 0) relTricks else 0
    val underTricks = if(relTricks < 0) -1 * relTricks else 0

    var overTrickPoints: Int
    if(board.doubled == Doubled.undoubled) {
        overTrickPoints = when(board.suit) {
            Suit.invalid -> throw IllegalStateException()
            Suit.clubs, Suit.diamonds -> 20 * overTricks
            Suit.hearts, Suit.spades, Suit.noTrumps -> 30 * overTricks
        }
    } else if (board.doubled == Doubled.doubled) {
        overTrickPoints = 100 * overTricks
    } else {
        doAssert(board.doubled == Doubled.redoubled)
        overTrickPoints = 200 * overTricks
    }

    if(vulnerable &&
            (board.doubled == Doubled.doubled || board.doubled == Doubled.redoubled)) {
        overTrickPoints *= 2
    }

    var underTrickPoints: Int
    if(board.doubled == Doubled.undoubled) {
        // 50 for each undertrick
        underTrickPoints = -50 * underTricks
        if(vulnerable) {
            // 100 for each undertrick
            underTrickPoints *= 2
        }
    } else if(!vulnerable) {
        // 100 for first. 200 for 2nd and 3rd, 300 after that
        underTrickPoints = -100 * underTricks
        if(underTricks > 1) {
            underTrickPoints += -100 * (underTricks - 1)
        }
        if(underTricks > 3) {
            underTrickPoints += -100 * (underTricks - 3)
        }
    } else {
        // 200 for first. 300 after
        underTrickPoints = -200 * underTricks
        if(underTricks > 1) {
            underTrickPoints += -100 * (underTricks - 1)
        }
    }

    if(board.doubled == Doubled.redoubled) {
        underTrickPoints *= 2
    }

    var insult = 0
    if(underTricks == 0) {
        insult = when(board.doubled) {
            Doubled.invalid -> throw IllegalStateException()
            Doubled.undoubled -> 0
            Doubled.doubled -> 50
            Doubled.redoubled -> 100
        }
    }

    return overTrickPoints + underTrickPoints + insult
}

fun duplicateBoardScore(board: BridgeBoard): Int {
    val vul = duplicateContractVulnerability(board)
    val contractPoints = bridgeContractPoints(board)

    var gameBonus = 0
    if(contractPoints >= 100) {
        gameBonus = if(vul) 500 else 300
    } else if(board.relativeTricks() >= 0) {
        gameBonus = 50
    }

    var slamBonus = 0
    if(board.level == 7 && board.tricks == 13) {
        // Grand slam
        slamBonus = if(vul) 1500 else 1000
    } else if(board.level == 6 && board.tricks >= 12) {
        // Slam
        slamBonus = if(vul) 750 else 500
    }

    val total = contractPoints + bridgeOtherAboveLineScore(board, vul) + gameBonus + slamBonus
    return if(board.mySeat.clockwiseDistFrom(board.declarer) % 2 == 0) total else -1 * total
}

/**
 * Returns a map of board ids to matchpoints for that board
 */
fun boardMatchpoints(boards: List<BridgeBoard>): Map<Long, Float> {
    val boardMatchpoints = HashMap<Long, Float>()
    if(boards.size == 0) return boardMatchpoints

    val boardNum = boards[0].boardNumber
    val boardPoints = ArrayList<Pair<Long, Int>>()
    for(board in boards) {
        doAssert(board.boardNumber == boardNum)
        boardPoints.add(Pair(board.id!!, duplicateBoardScore(board)))
    }
    boardPoints.sortBy { p -> p.second }

    var firstWithScore = 0
    var lastWithScore = -1
    var points = boardPoints[0].second
    for(i in 0..boardPoints.size - 1) {
        if(i == boardPoints.size - 1 || boardPoints[i + 1].second > points) {
            lastWithScore = i
            if(i < boardPoints.size - 1) {
                points = boardPoints[i + 1].second
            }
        }
        if(lastWithScore >= firstWithScore) {
            // Crossing the boundary
            for(j in firstWithScore..lastWithScore) {
                boardMatchpoints.put(boardPoints[j].first,
                        firstWithScore + (0.5 * (lastWithScore - firstWithScore)).toFloat())
            }
            firstWithScore = i + 1
        }
    }
    return boardMatchpoints
}