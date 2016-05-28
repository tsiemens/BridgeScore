package com.tsiemens.bridgescore

import android.app.Activity
import android.content.Intent
import android.support.test.espresso.Espresso
import android.support.test.espresso.matcher.ViewMatchers
import android.support.test.rule.ActivityTestRule
import android.support.test.runner.AndroidJUnit4
import android.test.suitebuilder.annotation.LargeTest
import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.orm.Orm
import com.tsiemens.bridgescore.ui.BoardListActivity
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class BoardListActivityTest {

    val sessionId = 1L

    inner class MyActivityTestRule<T: Activity>(activityClass: Class<T>?) :
            ActivityTestRule<T>(activityClass) {

        override fun getActivityIntent(): Intent? {
            val intent = super.getActivityIntent()
            intent.putExtra(BoardListActivity.BRIDGE_SESSION_ID, sessionId)
            return intent
        }

        override fun beforeActivityLaunched() {
            dataSetUp()
            super.beforeActivityLaunched()
        }
    }

    @get:Rule
    val activityRule = MyActivityTestRule(BoardListActivity::class.java)

    fun dataSetUp() {
        Orm.ormIntf = OrmMocksWrapper()
        OrmMockDb.boardTable.entries.clear()
        OrmMockDb.sessTable.entries.clear()

        val sess = BridgeSession()
        sess.id = sessionId
        sess.boardsPerRound = 2
        sess.groupName = "The group"
        sess.mySeatDefault = Seat.north
        sess.type = ContractBridgeType.duplicate
        sess.timestamp = 100
        assertTrue(sess.isValid())
        OrmMockDb.sessTable.entries.put(sess.id!!, sess)

        for(i in 1 .. 7) {
            val board = BridgeBoard()
            board.boardNo = i
            board.declarer = Seat.north
            board.mySeat = Seat.south
            board.doubled = Doubled.undoubled
            board.level = 7
            board.suit = Suit.spades
            board.tricks = 13 - i
            board.sessionId = sessionId
            Orm.save(board)
        }

    }

    @Before
    fun setUp() {
    }

    @Test
    fun basicTest() {
        Espresso.onView(ViewMatchers.withText("-1")).check { view, nvfe ->
            assertNotNull(view)
        }
    }

}