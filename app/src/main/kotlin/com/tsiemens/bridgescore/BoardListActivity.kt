package com.tsiemens.bridgescore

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
import java.util.*

class BoardListActivity : AppCompatActivity() {

    val boardList = ArrayList<BridgeBoard>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_board_list)
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)

        val fab = findViewById(R.id.fab) as FloatingActionButton
        fab.setOnClickListener { view ->
            Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
                    .setAction("Action", null).show()
        }

        val recycler = findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)

        val layoutMgr = LinearLayoutManager(this)
        recycler.layoutManager = layoutMgr

        val board = BridgeBoard(suit = Suit.spades, level = 4, tricks = 11, doubled = Doubled.doubled,
                mySeat = Seat.north, declarer = Seat.south, boardNo = 1)

        for(i in 1 .. 10) {
            boardList.add(board)
        }

        val adapter = MyAdapter(boardList)
        recycler.adapter = adapter


    }

    class MyViewHolder(itemView: View?) : RecyclerView.ViewHolder(itemView) {

    }

    class MyAdapter(val list: List<BridgeBoard>) : RecyclerView.Adapter<MyViewHolder>() {
        override fun getItemCount(): Int {
            return list.size
        }

        override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): MyViewHolder? {
            val view = LayoutInflater.from(parent!!.context).inflate(R.layout.board_list_item, null)
            return MyViewHolder(view)
        }

        override fun onBindViewHolder(holder: MyViewHolder?, position: Int) {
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
        }

        fun getTextView(holder: MyViewHolder?, viewId: Int): TextView {
            return (holder!!.itemView.findViewById(viewId) as TextView)
        }

    }

}
