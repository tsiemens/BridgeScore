package com.tsiemens.bridgescore.ui

import android.support.v4.app.Fragment
import com.tsiemens.bridgescore.orm.BridgeBoard
import java.util.*

abstract class BaseBoardListFragment : Fragment() {
    private var mActivity: BoardListActivity? = null
    var activity: BoardListActivity
        get() = mActivity!!
        set(a) { mActivity = a }

    val boardList: ArrayList<BridgeBoard>
        get() = activity.boardList

    abstract fun updateBoardsView()
}