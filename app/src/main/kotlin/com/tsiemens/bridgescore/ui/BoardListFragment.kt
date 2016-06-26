package com.tsiemens.bridgescore.ui

import android.os.Bundle
import android.support.design.widget.CoordinatorLayout
import android.support.design.widget.Snackbar
import android.support.v7.view.ActionMode
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.view.*
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.orm.BridgeBoard
import java.util.*

class BoardListFragment : BaseBoardListFragment() {
    val selectedBoards = HashSet<Long>()

    var mAdapter: BoardListAdapter? = null
    val adapter: BoardListAdapter
        get() = mAdapter!!

    var actionMode: ActionMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mAdapter = BoardListAdapter(activity.boardList, selectedBoards)
    }

    override fun onCreateView(inflater: LayoutInflater?, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        val v = inflater!!.inflate(R.layout.fragment_board_list, container, false)

        val recycler = v.findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)
        val layoutMgr = LinearLayoutManager(activity)
        recycler.layoutManager = layoutMgr

        adapter.circleDataViewId = R.id.tv_board_number
        adapter.onItemClick = { v, i -> activity.startBoardEditor(boardList[i].id) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedBoards.contains(boardList[i].id)) {
                selectedBoards.remove(boardList[i].id)
                if(selectedBoards.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                selectedBoards.add(boardList[i].id!!)
                if(actionMode == null) {
                    actionMode = activity.startSupportActionMode(BoardsActionModeCb())
                }
            }
        }
        recycler.adapter = adapter

        val params = activity.findViewById(R.id.fab)!!.layoutParams as CoordinatorLayout.LayoutParams
        params.anchorId = R.id.list
        activity.findViewById(R.id.fab)!!.layoutParams = params

        return v
    }

    override fun updateBoardsView() {
        adapter.notifyDataSetChanged()
    }

    inner class BoardsActionModeCb() : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            MenuInflater(activity).inflate(R.menu.delete_action_menu, menu)
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            return false
        }

        override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
            if(item!!.itemId == R.id.delete) {
                // Clear previous delete queue
                activity.processPendingDeletes(true)

                for(board in boardList) {
                    if(selectedBoards.contains(board.id)) {
                        activity.boardsToDelete.add(board.id!!)
                    }
                }

                boardList.removeAll { board -> activity.boardsToDelete.contains(board.id) }
                activity.notifyBoardsListChanged()

                val fab = activity.findViewById(R.id.fab)!!
                Snackbar.make(fab, fmtString(activity, R.string.board_list_deleted_boards_fmt,
                        activity.boardsToDelete.size), 5000)
                        .setCallback(object: Snackbar.Callback() {
                            override fun onDismissed(snackbar: Snackbar?, event: Int) {
                                activity.processPendingDeletes(event !=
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

            getTextView(holder, R.id.tv_my_position).text = board.mySeat.name
            getTextView(holder, R.id.tv_board_number).text = board.boardNumber.toString()
            getTextView(holder, R.id.tv_my_position).text =
                    getString(when(board.mySeat.clockwiseDistFrom(board.declarer)) {
                        0 -> R.string.declarer
                        1, 3 -> R.string.defence
                        2 -> R.string.dummy
                        else -> throw IllegalStateException(
                                "Unexpected dist from declarer. My Seat: " + board.mySeat +
                                        "Decl: " + board.declarer + "dist: " +
                                        board.mySeat.clockwiseDistFrom(board.declarer))
                    })

            bindBoardContractViewHolder(holder, board, getString(R.string.made))

            onBindViewHolderCommon(holder, board)
        }
    }
}