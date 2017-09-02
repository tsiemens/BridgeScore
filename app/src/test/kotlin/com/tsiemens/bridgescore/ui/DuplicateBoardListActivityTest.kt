package com.tsiemens.bridgescore.ui

import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.BridgeSession
import org.junit.Assert.assertEquals
import org.junit.Test


class DuplicateBoardListActivityTest {
    private fun newObj(lastEditBoard: Int,
                       boardNumList: List<Int>,
                       boardsPerRound: Int = 4): DuplicateBoardListActivity {
        val act = DuplicateBoardListActivity()
        act.boards.putAll(boardNumList.map({ Pair(it.toLong(), BridgeBoard(boardNumber = it)) }))
        act.session = BridgeSession(boardsPerRound = boardsPerRound, lastEditBoard = lastEditBoard)
        return act
    }

    @Test
    fun predictNextBoardNo() {
        val verify = { exp: Int?,
                       act: DuplicateBoardListActivity ->
            val session = act!!.session
            val boardNums = act.boards.map { it.value.boardNumber }
            val prediction = act.predictNextBoardNo()
            System.out.println(prediction.toString() + " for boards " + boardNums.toString() +
                    ", last edit " + session!!.lastEditBoard.toString())
            assertEquals(exp, act.predictNextBoardNo())
        }

        // Initially, return null
        verify(null, newObj(0, listOf()))

        // The next highest unedited board number in the current round
        verify(2, newObj(1, listOf(1)))
        verify(3, newObj(2, listOf(1, 2)))
        verify(4, newObj(3, listOf(1, 2, 3)))

        // The round is complete, return null
        verify(null, newObj(4, listOf(1, 2, 3, 4)))

        // Fill in the gaps
        verify(1, newObj(1, listOf(2, 3, 4)))
        verify(2, newObj(1, listOf(1, 3, 4)))
        verify(3, newObj(1, listOf(1, 2, 4)))

        // Later round in the session, 3 boards per round
        verify(23, newObj(22, listOf(22), 3))

        // All boards in the round were deleted, don't care about last-edited in this case
        verify(null, newObj(22, listOf(), 3))
    }
}
