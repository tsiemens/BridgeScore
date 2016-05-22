package com.tsiemens.bridgescore.ui

import android.content.Intent
import android.os.Bundle
import android.support.design.widget.FloatingActionButton
import android.support.design.widget.Snackbar
import android.support.v7.app.AppCompatActivity
import android.support.v7.view.ActionMode
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.support.v7.widget.Toolbar
import android.view.*
import android.widget.ImageView
import android.widget.TextView
import com.orm.SugarRecord
import com.tsiemens.bridgescore.*
import java.util.*

class BoardListActivity : AppCompatActivity() {

    companion object Consts {
        val BRIDGE_SESSION_ID = "session_id"
    }

    val selectedBoards = HashSet<Long>()
    var boardsToDelete = HashSet<BridgeBoard>()

    var session: BridgeSession? = null
    val boardList = ArrayList<BridgeBoard>()
    val adapter = BoardListAdapter(boardList, selectedBoards)

    var actionMode: ActionMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_board_list)
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)

        val fab = findViewById(R.id.fab) as FloatingActionButton
        fab.setOnClickListener { view ->
            startBoardEditor()
        }

        val recycler = findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)

        val layoutMgr = LinearLayoutManager(this)
        recycler.layoutManager = layoutMgr

        val sessionId = intent.getLongExtra(BRIDGE_SESSION_ID, 0L)
        doAssert(sessionId != 0L)
        session = SugarRecord.findById(BridgeSession::class.java, sessionId)
        doAssert(session != null)

        adapter.circleDataViewId = R.id.tv_board_number
        adapter.onItemClick = { v, i -> startBoardEditor(boardList[i].id) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedBoards.contains(boardList[i].id)) {
                selectedBoards.remove(boardList[i].id)
                if(selectedBoards.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                selectedBoards.add(boardList[i].id)
                if(actionMode == null) {
                    actionMode = startSupportActionMode(BoardsActionModeCb(this))
                }
            }
        }
        recycler.adapter = adapter

        updateBoardList()
    }

    inner class BoardsActionModeCb(val activity: BoardListActivity) : ActionMode.Callback {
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
                processPendingDeletes(true)

                for(board in boardList) {
                    if(selectedBoards.contains(board.id)) {
                        boardsToDelete.add(board)
                    }
                }

                boardList.removeAll(boardsToDelete)
                adapter.notifyDataSetChanged()

                val fab = activity.findViewById(R.id.fab)!!

                Snackbar.make(fab, "Deleted " + boardsToDelete.size + " boards", 5000)
                        .setCallback(object: Snackbar.Callback() {
                            override fun onDismissed(snackbar: Snackbar?, event: Int) {
                                processPendingDeletes(event !=
                                        Snackbar.Callback.DISMISS_EVENT_ACTION)
                            }
                        })
                        .setAction("UNDO", { v -> }).show()
                activity.actionMode!!.finish()
                return true
            }
            return false
        }

        override fun onDestroyActionMode(mode: ActionMode?) {
            activity.actionMode = null
            activity.adapter.notifyDataSetChanged()
            activity.selectedBoards.clear()
        }
    }

    fun processPendingDeletes(delete: Boolean) {
        if(boardsToDelete.isEmpty()) return
        if(!delete) {
            boardList.addAll(boardsToDelete)
        } else {
            for(board in boardsToDelete) {
                board.delete()
            }
        }
        boardsToDelete.clear()
        sortBoardList()
        adapter.notifyDataSetChanged()
    }

    fun updateBoardList() {
        boardList.clear()
        boardList.addAll(session!!.boards())
        adapter.notifyDataSetChanged()
    }

    fun sortBoardList() {
        Collections.sort(boardList, { s1, s2 -> Integer.compare(s1.boardNo, s2.boardNo) })
    }

    override fun onResume() {
        super.onResume()
        updateBoardList()
    }

    override fun onPause() {
        processPendingDeletes(true)
        super.onPause()
    }

    class BoardItemHolder(val adapter: BoardListAdapter1, itemView: View?) :
            RecyclerView.ViewHolder(itemView), View.OnClickListener {
        override fun onClick(v: View?) {
            adapter.onItemClick!!(v, adapterPosition)
        }
    }

    class BoardListAdapter(list: List<BridgeBoard>, selections: Set<Long>) :
            CircleCheckListAdapter<BridgeBoard>(list, selections, R.layout.board_list_item) {

        override fun onBindViewHolder(holder: CircleCheckViewHolder<BridgeBoard>?, position: Int) {
            val board = list[position]
            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE

            getTextView(holder, R.id.tv_my_position).text = board.mySeat.name
            // TODO account for many boards
            getTextView(holder, R.id.tv_board_number).text = board.boardNo.toString()
            getTextView(holder, R.id.tv_my_position).text =
                    when(board.mySeat.clockwiseDistFrom(board.declarer)) {
                        0 -> "Declarer"
                        1, 3 -> "Defence"
                        2 -> "Dummy"
                        else -> throw IllegalStateException(
                                "Unexpected dist from declarer. My Seat: " + board.mySeat +
                                        "Decl: " + board.declarer + "dist: " +
                                        board.mySeat.clockwiseDistFrom(board.declarer))
                    }
            (holder.itemView.findViewById(R.id.iv_suit) as ImageView).setImageResource(
                    suitImageResId(board.suit))
            getTextView(holder, R.id.tv_level).text = board.level.toString()

            val relTricks = board.relativeTricks()
            getTextView(holder, R.id.tv_tricks).text = when {
                relTricks > 0 -> "+" + relTricks.toString()
                relTricks < 0 -> relTricks.toString()
                else -> "made"
            }

            getTextView(holder, R.id.tv_doubled).text = when(board.doubled) {
                Doubled.invalid -> throw IllegalStateException("Invalid doubled")
                Doubled.undoubled -> ""
                Doubled.doubled -> "X"
                Doubled.redoubled -> "XX"
            }

            onBindViewHolderCommon(holder, board)
        }
    }

    class BoardListAdapter1(val list: List<BridgeBoard>) : RecyclerView.Adapter<BoardItemHolder>() {
        var onItemClick: ((v: View?, index: Int) -> Unit)? = null

        override fun getItemCount(): Int {
            return list.size
        }

        override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): BoardItemHolder? {
            val view = LayoutInflater.from(parent!!.context).inflate(R.layout.board_list_item, null)
            return BoardItemHolder(this, view)
        }

        override fun onBindViewHolder(holder: BoardItemHolder?, position: Int) {
            // populate the view
            val board = list[position]
            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE

            getTextView(holder, R.id.tv_my_position).text = board.mySeat.name
            // TODO account for many boards
            getTextView(holder, R.id.tv_board_number).text = board.boardNo.toString()
            getTextView(holder, R.id.tv_my_position).text =
                    when(board.mySeat.clockwiseDistFrom(board.declarer)) {
                        0 -> "Declarer"
                        1, 3 -> "Defence"
                        2 -> "Dummy"
                        else -> throw IllegalStateException(
                                "Unexpected dist from declarer. My Seat: " + board.mySeat +
                                        "Decl: " + board.declarer + "dist: " +
                                        board.mySeat.clockwiseDistFrom(board.declarer))
            }
            (holder.itemView.findViewById(R.id.iv_suit) as ImageView).setImageResource(
                    suitImageResId(board.suit))
            getTextView(holder, R.id.tv_level).text = board.level.toString()

            val relTricks = board.relativeTricks()
            getTextView(holder, R.id.tv_tricks).text = when {
                relTricks > 0 -> "+" + relTricks.toString()
                relTricks < 0 -> relTricks.toString()
                else -> "made"
            }

            getTextView(holder, R.id.tv_doubled).text = when(board.doubled) {
                Doubled.invalid -> throw IllegalStateException("Invalid doubled")
                Doubled.undoubled -> ""
                Doubled.doubled -> "X"
                Doubled.redoubled -> "XX"
            }

            holder.itemView.findViewById(R.id.rl_clickable_item_bg).setOnClickListener(holder)
        }

        fun getTextView(holder: BoardItemHolder?, viewId: Int): TextView {
            return (holder!!.itemView.findViewById(viewId) as TextView)
        }

    }

    fun startBoardEditor(boardId: Long? = null) {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.SESSION_ID, session!!.id)
        if(boardId != null) {
            intent.putExtra(BoardEditActivity.BOARD_ID, boardId)
        }
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, false)
        startActivity(intent)
    }
}
