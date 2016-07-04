package com.tsiemens.bridgescore

import android.util.LongSparseArray
import android.util.SparseIntArray
import com.tsiemens.bridgescore.orm.BridgeBoard
import java.util.*

fun matchpointPct(mpts: Float, max: Int): Float {
    return if(max == 0) 50f else mpts / max * 100f
}

class DuplicateBoardAggregator(val boardSets: Map<Long, Map<Int, BridgeBoard>>) {

    val boardNumbers = ArrayList<Int>()
    val teamPositions = LongSparseArray<Direction>()

    /** Total matchpoints per team (indexed by boardSetId) */
    val teamMatchpoints = LongSparseArray<Float>()
    /** Matchpoints awarded for each board (indexed by boardId) */
    val boardMatchpoints = LongSparseArray<Float>()
    /** Maximum matchpoints possible for each board number, played from north/south */
    val maxMatchpointsForBoardNoNS = SparseIntArray()
    /** Maximum matchpoints possible for each board number, played from east/west */
    val maxMatchpointsForBoardNoEW = SparseIntArray()
    /** Maximum matchpoints possible for a team (indexed by boardSetId) */
    val maxMatchpointsForTeam = LongSparseArray<Int>()

    /** IMPs awarded for each board (indexed by boardId) */
    val boardIMPs = LongSparseArray<Int>()
    /** Total IMPs awarded for each team (indexed by boardSetId) */
    val teamIMPs = LongSparseArray<Int>()

    /** Total normal duplicate points awarded for each team (indexed by boardId) */
    val teamDuplicatePoints = LongSparseArray<Int>()

    fun boardMatchpointPct(board: BridgeBoard): Float {
        return matchpointPct(boardMatchpoints[board.id!!],
                maxBoardMatchpoints(board))
    }

    fun teamMatchpointPct(boardSetId: Long): Float {
        return matchpointPct(teamMatchpoints[boardSetId],
                maxMatchpointsForTeam[boardSetId])
    }

    fun maxBoardMatchpoints(board: BridgeBoard): Int {
        return if(board.playerIsNorthSouth()) maxMatchpointsForBoardNoNS[board.boardNumber]
        else maxMatchpointsForBoardNoEW[board.boardNumber]
    }

    private fun repopulateBoardNumbersAndTeamDirs() {
        val boardNumberSet = HashSet<Int>()
        for((setId, boards) in boardSets) {
            var nsCnt = 0
            var ewCnt = 0
            for((boardNo, board) in boards) {
                boardNumberSet.add(boardNo)
                if(board.playerIsNorthSouth()) {
                    nsCnt++
                } else {
                    ewCnt++
                }
            }
            // Take the average to get the team's orientation
            teamPositions.put(setId, if(nsCnt >= ewCnt) Direction.ns else Direction.ew)
        }
        boardNumbers.clear()
        boardNumbers.addAll(boardNumberSet)
        Collections.sort(boardNumbers)
    }

    private fun updateBoardMatchpointsAndIMPs(boardNo: Int, boardsOfNumberForDirection: List<BridgeBoard>,
                                              maxMpsForBoardsInDirection: SparseIntArray) {
        // Matchpoints
        maxMpsForBoardsInDirection.put(boardNo, boardsOfNumberForDirection.size - 1)
        val mptsPerBoard = boardMatchpoints(boardsOfNumberForDirection)
        doAssert(mptsPerBoard.size == boardsOfNumberForDirection.size)
        for((bId, mp) in mptsPerBoard) {
            boardMatchpoints.put(bId, mp)
        }

        // IMPs
        if(boardsOfNumberForDirection.size == 2) {
            val imp = boardIMP(duplicateBoardScore(boardsOfNumberForDirection[0]),
                    duplicateBoardScore(boardsOfNumberForDirection[1]))
            boardIMPs.put(boardsOfNumberForDirection[0].id!!, imp)
            boardIMPs.put(boardsOfNumberForDirection[1].id!!, imp * -1)
        }
    }

    private fun repopulateTeamMatchpointsAndIMPs() {
        maxMatchpointsForBoardNoNS.clear()
        maxMatchpointsForBoardNoEW.clear()
        boardMatchpoints.clear()
        boardIMPs.clear()
        val boardsOfNumberNS = ArrayList<BridgeBoard>(boardNumbers.size)
        val boardsOfNumberEW = ArrayList<BridgeBoard>(boardNumbers.size)
        for(boardNo in boardNumbers) {
            for((id, boards) in boardSets) {
                val board = boards[boardNo]
                if(board != null) {
                    if(board.playerIsNorthSouth()) {
                        boardsOfNumberNS.add(board)
                    } else {
                        boardsOfNumberEW.add(board)
                    }
                }
            }
            updateBoardMatchpointsAndIMPs(boardNo, boardsOfNumberNS, maxMatchpointsForBoardNoNS)
            updateBoardMatchpointsAndIMPs(boardNo, boardsOfNumberEW, maxMatchpointsForBoardNoEW)

            boardsOfNumberNS.clear()
            boardsOfNumberEW.clear()
        }

        teamMatchpoints.clear()
        maxMatchpointsForTeam.clear()
        teamDuplicatePoints.clear()
        teamIMPs.clear()
        for((id, boards) in boardSets) {
            var teamMpts = 0f
            var maxTeamMpts = 0
            var teamDupPoints = 0
            var teamIMPTotal: Int? = null

            for(board in boards.values) {
                teamMpts += boardMatchpoints[board.id!!]
                if(board.playerIsNorthSouth()) {
                    maxTeamMpts += maxMatchpointsForBoardNoNS[board.boardNumber]
                } else {
                    maxTeamMpts += maxMatchpointsForBoardNoEW[board.boardNumber]
                }

                teamDupPoints += duplicateBoardScore(board)

                // IMPs
                val boardIMP = boardIMPs.get(board.id!!)
                if(boardIMP != null) {
                    teamIMPTotal = if(teamIMPTotal == null) 0 else teamIMPTotal
                    teamIMPTotal += boardIMP
                }
            }
            teamMatchpoints.put(id, teamMpts)
            maxMatchpointsForTeam.put(id, maxTeamMpts)
            teamDuplicatePoints.put(id, teamDupPoints)

            if(teamIMPTotal != null) {
                teamIMPs.put(id, teamIMPTotal)
            }
        }
    }

    fun notifyBoardSetsChanged() {
        repopulateBoardNumbersAndTeamDirs()
        repopulateTeamMatchpointsAndIMPs()
    }
}