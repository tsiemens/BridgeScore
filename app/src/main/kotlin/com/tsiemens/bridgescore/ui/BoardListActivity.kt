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
import com.tsiemens.bridgescore.*
import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.orm.Orm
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
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)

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
        session = Orm.findById(BridgeSession::class.java, sessionId)
        doAssert(session != null)

        toolbar.subtitle = sessionDateString(session!!)

        adapter.circleDataViewId = R.id.tv_board_number
        adapter.onItemClick = { v, i -> startBoardEditor(boardList[i].id) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedBoards.contains(boardList[i].id)) {
                selectedBoards.remove(boardList[i].id)
                if(selectedBoards.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                selectedBoards.add(boardList[i].id!!)
                if(actionMode == null) {
                    actionMode = startSupportActionMode(BoardsActionModeCb(this))
                }
            }
        }
        recycler.adapter = adapter

        updateBoardList()
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            android.R.id.home -> finish()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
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
                Orm.delete(board)
            }
        }
        boardsToDelete.clear()
        sortBoardList()
        adapter.notifyDataSetChanged()
    }

    fun updateBoardList() {
        boardList.clear()
        boardList.addAll(session!!.boards())
        sortBoardList()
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

    inner class BoardListAdapter(list: List<BridgeBoard>, selections: Set<Long>) :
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
                else -> "Made"
            }

            getTextView(holder, R.id.tv_vul).visibility =
                    if(duplicateContractVulnerability(board)) View.VISIBLE else View.GONE

            getTextView(holder, R.id.tv_doubled).text = when(board.doubled) {
                Doubled.invalid -> throw IllegalStateException("Invalid doubled")
                Doubled.undoubled -> ""
                Doubled.doubled -> "X"
                Doubled.redoubled -> "XX"
            }

            val score = duplicateBoardScore(board)
            val scoreTv = getTextView(holder, R.id.tv_score)
            scoreTv.text = String.format("%s%d", if(score >= 0) "+" else "", score)
            val color = this@BoardListActivity.resources!!
                    .getColor(if(score >= 0) R.color.posGreen else R.color.negRed,
                              this@BoardListActivity.theme)
            scoreTv.setTextColor(color)

            onBindViewHolderCommon(holder, board)
        }
    }

    fun startBoardEditor(boardId: Long? = null) {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.SESSION_ID, session!!.id)
        if(boardId != null) {
            intent.putExtra(BoardEditActivity.BOARD_ID, boardId)
        }
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, true)
        intent.putExtra(BoardEditActivity.MY_SEAT_KEY, session!!.mySeatDefault.toString())
        startActivity(intent)
    }
}
