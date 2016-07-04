package com.tsiemens.bridgescore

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
        Seat.none -> false
        Seat.north -> vulTeams == Vulnerability.ns
        Seat.east -> vulTeams == Vulnerability.ew
        Seat.south -> vulTeams == Vulnerability.ns
        Seat.west -> vulTeams == Vulnerability.ew
    }
}

fun bridgeContractPoints(board: BridgeBoard): Int {
    val contractTricks = if(board.relativeTricks() >= 0) board.level else 0

    var contractTrickPoints =  when(board.suit) {
        Suit.none -> throw IllegalStateException()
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
    val relTricks = board.relativeTricks()
    val overTricks = if(relTricks > 0) relTricks else 0
    val underTricks = if(relTricks < 0) -1 * relTricks else 0

    var overTrickPoints: Int
    if(board.doubled == Doubled.undoubled) {
        overTrickPoints = when(board.suit) {
            Suit.none -> throw IllegalStateException()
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
            Doubled.undoubled -> 0
            Doubled.doubled -> 50
            Doubled.redoubled -> 100
        }
    }

    return overTrickPoints + underTrickPoints + insult
}

fun slamBonus(board: BridgeBoard, vul: Boolean): Int {
    var slamBonus = 0
    if(board.level == 7 && board.tricks == 13) {
        // Grand slam
        slamBonus = if(vul) 1500 else 1000
    } else if(board.level == 6 && board.tricks >= 12) {
        // Slam
        slamBonus = if(vul) 750 else 500
    }
    return slamBonus
}

fun duplicateBoardScore(board: BridgeBoard): Int {
    if(board.level == 0) return 0 // No bid made

    val vul = duplicateContractVulnerability(board)
    val contractPoints = bridgeContractPoints(board)

    var gameBonus = 0
    if(contractPoints >= 100) {
        gameBonus = if(vul) 500 else 300
    } else if(board.relativeTricks() >= 0) {
        gameBonus = 50
    }

    val slamBonus = slamBonus(board, vul)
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

/**
 * Calculate the IMP score for a duplicate score point difference.
 *
 * The ranges are based on this table (from http://www.math.cornell.edu/~belk/impmp.htm)
 *
 * Diff. in Pts.	    IMPs
 * 20 - 40  	1
 * 50 - 80  	2
 * 90 - 120  	3
 * 130 - 160  	4
 * 170 - 210  	5
 * 220 - 260  	6
 * 270 - 310  	7
 * 320 - 360  	8
 * 370 - 420  	9
 * 430 - 490  	10
 * 500 - 590  	11
 * 600 - 740  	12
 * 750 - 890 	13
 * 900 - 1090 	14
 * 1100 - 1290 	15
 * 1300 - 1490 	16
 * 1500 - 1740 	17
 * 1750 - 1990 	18
 * 2000 - 2240	19
 * 2250 - 2490	20
 * 2500 - 2990	21
 * 3000 - 3490	22
 * 3500 - 3990	23
 * 4000 and up	24
 *
 */

private val IMP_RANGE_STARTS = intArrayOf(0, 20, 50, 90, 130, 170, 220, 270, 320, 370, 430,
        500, 600, 750, 900, 1100, 1300, 1500, 1750, 2000, 2250, 2500, 3000, 3500, 4000)

private fun binSearchInImpRanges(v: Int, arr: IntArray): Int {
    var upperI = arr.size
    var lowerI = 0

    var i: Int = lowerI + ((upperI - lowerI) / 2)

    while(true) {
        if(v < arr[i]) {
            upperI = i
        } else {
            lowerI = i
        }

        if((upperI - lowerI) == 1) {
            return lowerI
        } else {
            i = lowerI + ((upperI - lowerI) / 2)
        }
    }
}

fun boardIMP(boardScore1: Int, boardScore2: Int): Int {
    val diff = Math.abs(boardScore1 - boardScore2)
    val imp = binSearchInImpRanges(diff, IMP_RANGE_STARTS)
    return if(boardScore1 >= boardScore2) imp else -1 * imp
}

data class RubberBridgeBoardScore(val weBelow: Int, val weAbove: Int,
                                  val theyBelow: Int, val theyAbove: Int)

fun rubberBoardScore(board: BridgeBoard, vul: Boolean): RubberBridgeBoardScore {
    val contractPoints = bridgeContractPoints(board)

    val honors = when(board.honors) {
        Honors.none -> 0
        Honors.all -> 150
        Honors.partial -> 100
        Honors.allDef -> -150
        Honors.partialDef -> -100
    }
    val weDeclare = board.mySeat.clockwiseDistFrom(board.declarer) % 2 == 0

    var declAbove = if(honors > 0) honors else 0
    var defAbove = if(honors < 0) Math.abs(honors) else 0

    val slamBonus = slamBonus(board, vul)
    declAbove += slamBonus

    val aboveLine = bridgeOtherAboveLineScore(board, vul)
    if(aboveLine > 0) {
        declAbove += aboveLine
    } else {
        defAbove -= aboveLine
    }

    val weAbove = if(weDeclare) declAbove else defAbove
    val theyAbove = if(weDeclare) defAbove else declAbove

    val weBelow = if(weDeclare) contractPoints else 0
    val theyBelow = if(!weDeclare) contractPoints else 0
    doAssert(weBelow + theyBelow == contractPoints)

    return RubberBridgeBoardScore(weBelow = weBelow, weAbove = weAbove,
            theyBelow = theyBelow, theyAbove = theyAbove)
}

data class RubberBelowScore(val points: Int, val we: Boolean, val endOfGame: Boolean,
                            val endOfRubber: Boolean)

class RubberScoreboard {
    companion object {
        val PTS_TO_GAME = 100
    }

    val weAbove = ArrayList<Int>()
    val theyAbove = ArrayList<Int>()
    val below = ArrayList<RubberBelowScore>()
    val boardVuln = HashMap<Int, Boolean>()

    private var weGamesInRubber = 0
    private var theyGamesInRubber = 0

    private var wePtsToGame = PTS_TO_GAME
    private var theyPtsToGame = PTS_TO_GAME

    fun addBoard(board: BridgeBoard) {
        val weDeclare = board.mySeat.clockwiseDistFrom(board.declarer) % 2 == 0
        val vul = (weDeclare && weGamesInRubber > 0) || (!weDeclare && theyGamesInRubber > 0)
        val scores = rubberBoardScore(board, vul)
        boardVuln.put(board.boardNumber, vul)

        if(scores.weAbove > 0) {
            weAbove.add(scores.weAbove)
        }
        if(scores.theyAbove > 0) {
            theyAbove.add(scores.theyAbove)
        }

        if(scores.weBelow > 0 || scores.theyBelow > 0) {
            wePtsToGame -= scores.weBelow
            theyPtsToGame -= scores.theyBelow

            val belowPoints = if (scores.weBelow > 0) scores.weBelow else scores.theyBelow
            val we = scores.weBelow > 0
            val endOfGame = wePtsToGame <= 0 || theyPtsToGame <= 0
            var endOfRubber = false

            // Cut off the legs and check for rubber
            if(endOfGame) {
                doAssert(scores.weBelow > 0 != scores.theyBelow > 0)
                wePtsToGame = PTS_TO_GAME
                theyPtsToGame = PTS_TO_GAME

                if(scores.weBelow > 0) {
                    weGamesInRubber++
                } else {
                    theyGamesInRubber++
                }

                if(weGamesInRubber == 2) {
                    weAbove.add(if(theyGamesInRubber == 0) 700 else 500)
                } else if(theyGamesInRubber == 2) {
                    theyAbove.add(if(weGamesInRubber == 0) 700 else 500)
                }

                if(weGamesInRubber == 2 || theyGamesInRubber == 2) {
                    weGamesInRubber = 0
                    theyGamesInRubber = 0
                    endOfRubber = true
                }
            }

            val belowScore = RubberBelowScore(belowPoints, we, endOfGame, endOfRubber)
            below.add(belowScore)
        }
    }
}

fun rubberScoreboard(boards: List<BridgeBoard>): RubberScoreboard {
    val scoreboard = RubberScoreboard()
    for(board in boards) {
        scoreboard.addBoard(board)
    }
    return scoreboard
}