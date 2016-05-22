package com.tsiemens.bridgescore.ui

import android.content.Intent
import android.os.Bundle
import android.support.design.widget.FloatingActionButton
import android.support.design.widget.Snackbar
import android.support.v7.app.AppCompatActivity
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.support.v7.widget.Toolbar
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.orm.SugarRecord
import com.tsiemens.bridgescore.*
import java.util.*

class BoardListActivity : AppCompatActivity() {

    companion object Consts {
        val BRIDGE_SESSION_ID = "session_id"
    }

    var session: BridgeSession? = null
    val boardList = ArrayList<BridgeBoard>()
    val adapter = BoardListAdapter(boardList)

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

        adapter.onItemClick = { v, i -> startBoardEditor(boardList[i].id) }
        recycler.adapter = adapter

        updateBoardList()
    }

    fun updateBoardList() {
        boardList.clear()
        boardList.addAll(session!!.boards())
        adapter.notifyDataSetChanged()
    }

    override fun onResume() {
        super.onResume()
        updateBoardList()
    }

    class BoardItemHolder(val adapter: BoardListAdapter, itemView: View?) :
            RecyclerView.ViewHolder(itemView), View.OnClickListener {
        override fun onClick(v: View?) {
            adapter.onItemClick!!(v, adapterPosition)
        }

    }

    class BoardListAdapter(val list: List<BridgeBoard>) : RecyclerView.Adapter<BoardItemHolder>() {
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
