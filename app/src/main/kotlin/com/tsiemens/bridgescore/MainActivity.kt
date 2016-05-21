package com.tsiemens.bridgescore

import android.app.AlertDialog
import android.app.Dialog
import android.app.DialogFragment
import android.content.Intent
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.support.design.widget.FloatingActionButton
import android.support.design.widget.Snackbar
import android.support.v7.view.ActionMode
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.support.v7.widget.Toolbar
import android.util.Log
import android.view.*
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.orm.SugarContext
import com.orm.SugarRecord
import java.util.*

class MainActivity : AppCompatActivity() {

    val selectedSessions = HashSet<Long>()

    val sessionList = ArrayList<BridgeSession>()
    val adapter = SessionListAdapter(this, sessionList, selectedSessions)

    var actionMode: ActionMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main);
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)

        val fab = findViewById(R.id.fab) as FloatingActionButton
        fab.setOnClickListener { view ->
            NewSessionDialogFragment().show(fragmentManager, "new_session")
        }

        SugarContext.init(this)

        val btn: Button = findViewById(R.id.button_test) as Button
        btn.setOnClickListener({ view -> startBoardEditor() })

        val btn2: Button = findViewById(R.id.button_list_test) as Button
        btn2.setOnClickListener({ view ->

            Snackbar.make(view, "This is disabled right now", Snackbar.LENGTH_LONG)
                    .setAction("<This does nothing>", { view -> }).show()

        })

        val recycler = findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)

        val layoutMgr = LinearLayoutManager(this)
        recycler.layoutManager = layoutMgr

        adapter.onItemClick = { v, i -> startSessionActivity( sessionList[i].id ) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedSessions.contains(sessionList[i].id)) {
                setCircleSelectorChecked(v!!, false)
                selectedSessions.remove(sessionList[i].id)
                if(selectedSessions.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                setCircleSelectorChecked(v!!, true)
                selectedSessions.add(sessionList[i].id)
                if(actionMode == null) {
                    actionMode = startSupportActionMode(SessionsActionModeCb(this))
                }
            }
        }
        recycler.adapter = adapter
    }

    fun setCircleSelectorChecked(container: View, selected: Boolean) {
        val imgView = (container.findViewById(R.id.iv_select_circle) as ImageView)
        val numView = (container.findViewById(R.id.tv_board_number))
        if (selected) {
            imgView.setImageResource(R.drawable.circle_selected)
            numView.visibility = View.INVISIBLE
        } else {
            imgView.setImageResource(R.drawable.circle_unselected)
            numView.visibility = View.VISIBLE
        }
    }

    class SessionsActionModeCb(val activity: MainActivity) : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            MenuInflater(activity).inflate(R.menu.delete_action_menu, menu)
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            return false
        }

        override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
            if(item!!.itemId == R.id.delete) {
                Toast.makeText(activity, "Should delete now...", Toast.LENGTH_SHORT).show()
                return true
            }
            return false
        }

        override fun onDestroyActionMode(mode: ActionMode?) {
            activity.actionMode = null
            activity.adapter.notifyDataSetChanged()
            activity.selectedSessions.clear()
        }
    }

    override fun onResume() {
        super.onResume()
        updateSessionList()
    }

    fun updateSessionList() {
        sessionList.clear()
        for( s in SugarRecord.findAll(BridgeSession::class.java) ) {
            sessionList.add(s)
        }
        adapter.notifyDataSetChanged()
    }

    fun startBoardEditor() {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, false)
        startActivity(intent)
    }

    fun startSessionActivity(sessionId: Long) {
        val intent = Intent(this, BoardListActivity::class.java)
        intent.putExtra(BoardListActivity.BRIDGE_SESSION_ID, sessionId)
        startActivity(intent)
    }

    class NewSessionDialogFragment() : DialogFragment() {
        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog? {
            val builder = AlertDialog.Builder(activity);
            builder.setMessage("New Bridge Session")
                    .setPositiveButton("OK", { dialog, id -> onPositiveButton() })
                    .setNegativeButton("Cancel", null)
                    .setView(activity.layoutInflater.inflate(R.layout.session_dialog, null))

            return builder.create();
        }

        fun onPositiveButton() {
            (activity as MainActivity).createNewBridgeSession()
        }
    }

    fun createNewBridgeSession() {
        val session = BridgeSession(timestamp = System.currentTimeMillis())
        session.save()

        startSessionActivity(session.id)
    }

    class SessionViewHolder(val adapter:SessionListAdapter, itemView: View?) : RecyclerView.ViewHolder(itemView),
            View.OnClickListener {

        override fun onClick(v: View?) {
            if(v!!.id == R.id.rl_circle_container) {
                adapter.onItemSelectorClick!!(itemView, adapterPosition)
            } else {
                adapter.onItemClick!!(itemView, adapterPosition)
            }
        }
    }

    class SessionListAdapter(val activity: MainActivity,  val list: List<BridgeSession>,
                             val selections: Set<Long>) : RecyclerView.Adapter<SessionViewHolder>() {
        var onItemClick: ((v: View?, index: Int) -> Unit)? = null
        var onItemSelectorClick: ((v: View?, index: Int) -> Unit)? = null

        override fun getItemCount(): Int {
            return list.size
        }

        override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): SessionViewHolder? {
            val view = LayoutInflater.from(parent!!.context).inflate(R.layout.session_list_item, null)
            return SessionViewHolder(this, view)
        }

        override fun onBindViewHolder(holder: SessionViewHolder?, position: Int) {
            // populate the view
            val session = list[position]
            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE

            val count = session.boardCount()
            getTextView(holder, R.id.tv_board_count).text =
                    String.format("%d BOARD%s", count, if(count == 1L) "" else "S")

            activity.setCircleSelectorChecked(holder.itemView, selections.contains(session.id))

            holder.itemView.findViewById(R.id.rl_clickable_item_bg).setOnClickListener(holder)
            holder.itemView.findViewById(R.id.rl_circle_container).setOnClickListener(holder)
        }

        fun getTextView(holder: SessionViewHolder?, viewId: Int): TextView {
            return (holder!!.itemView.findViewById(viewId) as TextView)
        }

    }
}
