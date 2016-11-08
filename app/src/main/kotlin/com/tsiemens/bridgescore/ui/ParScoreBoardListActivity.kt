package com.tsiemens.bridgescore.ui

import android.os.Bundle
import android.support.v4.app.FragmentTransaction
import com.tsiemens.bridgescore.*
import com.tsiemens.bridgescore.orm.BridgeBoard

class ParScoreBoardListActivity : BoardListActivity() {

    override fun contentLayoutId() = R.layout.activity_parscore_board_list

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val listFrag = BoardListFragment()
        supportFragmentManager.beginTransaction().add(R.id.frag_container, listFrag)
                .setTransition(FragmentTransaction.TRANSIT_NONE)
                .commit()
    }

    override fun onResume() {
        super.onResume()
        updateBoardList()
        isWaitingForBoardEditor = false
    }

    override fun updateAllViews() {
        updateBoardList()
        // TODO update IMP totals
    }

    fun getCurrentFragment(): BaseBoardListFragment {
        return supportFragmentManager.findFragmentById(R.id.frag_container) as BaseBoardListFragment
    }

    fun updateBoardList() {
        boardList.clear()
        boardList.addAll(nonDeletedBoards())
        sortBoardList()
        getCurrentFragment().updateBoardsView()
    }

    override fun boardIsVulnerable(board: BridgeBoard): Boolean {
        return duplicateContractVulnerability(board)
    }

    override fun boardDisplayScore(board: BridgeBoard): Int? {
        return duplicateBoardScore(board)
    }

    override fun getContractType(): ContractBridgeType = ContractBridgeType.parScore

    /**
     * Handles deletions of boards from fragments to notify that the boardsList has been modified
     * */
    override fun notifyBoardsListChanged() {
        getCurrentFragment().updateBoardsView()
    }

    /**
     * Get the expected next board number to be created.
     * In par-score duplicate, we can assume it is just the last board + 1
     */
    override fun predictNextBoardNo(): Int? {
        val lastBoard = lastBoardNumber()
        if(lastBoard != null) {
            return lastBoard + 1
        } else {
            return 1
        }
    }
}
