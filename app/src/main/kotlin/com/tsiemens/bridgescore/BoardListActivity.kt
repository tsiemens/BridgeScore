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

        boardList.add(BridgeBoard())
        boardList.add(BridgeBoard())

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
        }

    }

}
