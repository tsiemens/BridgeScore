package com.tsiemens.bridgescore.ui

import android.os.Bundle
import android.support.design.widget.CoordinatorLayout
import android.support.design.widget.Snackbar
import android.support.v7.view.ActionMode
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.view.*
import com.tsiemens.bridgescore.ContractBridgeType
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.duplicateBoardScore
import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.parScoreBoardIMPs
import java.util.*

class BoardListFragment : BaseBoardListFragment() {
    val selectedBoards = HashSet<Long>()

    var mAdapter: BoardListAdapter? = null
    val adapter: BoardListAdapter
        get() = mAdapter!!

    var actionMode: ActionMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mAdapter = BoardListAdapter(brdActvity.boardList, selectedBoards)
    }

    override fun onCreateView(inflater: LayoutInflater?, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        val v = inflater!!.inflate(R.layout.fragment_board_list, container, false)

        val recycler = v.findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)
        val layoutMgr = LinearLayoutManager(brdActvity)
        recycler.layoutManager = layoutMgr

        adapter.circleDataViewId = R.id.tv_board_number
        adapter.onItemClick = { v, i -> brdActvity.startBoardEditor(boardList[i].id) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedBoards.contains(boardList[i].id)) {
                selectedBoards.remove(boardList[i].id)
                if(selectedBoards.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                selectedBoards.add(boardList[i].id!!)
                if(actionMode == null) {
                    actionMode = brdActvity.startSupportActionMode(BoardsActionModeCb())
                }
            }
        }
        recycler.adapter = adapter

        val params = brdActvity.findViewById(R.id.fab)!!.layoutParams as CoordinatorLayout.LayoutParams
        params.anchorId = R.id.list
        brdActvity.findViewById(R.id.fab)!!.layoutParams = params

        return v
    }

    override fun onResume() {
        super.onResume()
        updateBoardsView()
    }

    override fun updateBoardsView() {
        adapter.notifyDataSetChanged()
    }

    inner class BoardsActionModeCb() : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            MenuInflater(brdActvity).inflate(R.menu.delete_action_menu, menu)
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            return false
        }

        override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
            if(item!!.itemId == R.id.delete) {
                // Clear previous delete queue
                brdActvity.processPendingDeletes(true)

                for(board in boardList) {
                    if(selectedBoards.contains(board.id)) {
                        brdActvity.boardsToDelete.add(board.id!!)
                    }
                }

                boardList.removeAll { board -> brdActvity.boardsToDelete.contains(board.id) }
                brdActvity.notifyBoardsListChanged()

                val fab = brdActvity.findViewById(R.id.fab)!!
                Snackbar.make(fab, fmtString(brdActvity, R.string.board_list_deleted_boards_fmt,
                        brdActvity.boardsToDelete.size), 5000)
                        .setCallback(object: Snackbar.Callback() {
                            override fun onDismissed(snackbar: Snackbar?, event: Int) {
                                (activity as BoardListActivity?)?.processPendingDeletes(event !=
                                        Snackbar.Callback.DISMISS_EVENT_ACTION)
                            }
                        })
                        .setAction(R.string.undo, { v -> }).show()
                actionMode!!.finish()
                return true
            }
            return false
        }

        override fun onDestroyActionMode(mode: ActionMode?) {
            actionMode = null
            adapter.notifyDataSetChanged()
            selectedBoards.clear()
        }
    }

    inner class BoardListAdapter(list: List<BridgeBoard>, selections: Set<Long>) :
            CircleCheckListAdapter<BridgeBoard>(list, selections, R.layout.board_list_item) {

        override fun onBindViewHolder(holder: CircleCheckViewHolder<BridgeBoard>?, position: Int) {
            val board = list[position]
            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE

            getTextView(holder, R.id.tv_board_number).text = board.boardNumber.toString()

            val myPosTv = getTextView(holder, R.id.tv_my_position)
            if(board.level == 0) {
                myPosTv.text = ""
            } else {
                myPosTv.text =
                        getString(when (board.mySeat.clockwiseDistFrom(board.declarer)) {
                            0 -> R.string.declarer
                            1, 3 -> R.string.defence
                            2 -> R.string.dummy
                            else -> throw IllegalStateException(
                                    "Unexpected dist from declarer. My Seat: " + board.mySeat +
                                            "Decl: " + board.declarer + "dist: " +
                                            board.mySeat.clockwiseDistFrom(board.declarer))
                        })
            }

            // This will center the "No Bid" view
            holder.itemView.findViewById(R.id.ll_tricks_and_position).visibility =
                if(board.level == 0) View.GONE else View.VISIBLE

            val isParScoreMode = brdActvity.session!!.type == ContractBridgeType.parScore
            holder.itemView.findViewById(R.id.ll_par_score).visibility =
                    if(isParScoreMode) View.VISIBLE else View.GONE
            holder.itemView.findViewById(R.id.tv_score).visibility =
                    if(isParScoreMode) View.GONE else View.VISIBLE
            holder.itemView.findViewById(R.id.ll_scoring_line).visibility =
                    if(isParScoreMode) View.VISIBLE else View.GONE
            if(isParScoreMode) {
                val imps = parScoreBoardIMPs(board)
                val impsTv = getTextView(holder, R.id.tv_imps)
                impsTv.text = Math.abs(imps).toString()
                impsTv.setTextColor(getPointsDisplayColor(context, imps))

                val scoreTv = getTextView(holder, R.id.tv_score_sub)
                setBoardPointsText(scoreTv, duplicateBoardScore(board), "(%s)")
            }
            bindBoardContractViewHolder(holder, board, getString(R.string.made),
                    brdActvity.boardDisplayScore(board), brdActvity.boardIsVulnerable(board))

            onBindViewHolderCommon(holder, board)
        }
    }
}