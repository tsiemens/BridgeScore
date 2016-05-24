package com.tsiemens.bridgescore.ui

import android.app.Dialog
import android.app.DialogFragment
import android.content.Intent
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.support.design.widget.FloatingActionButton
import android.support.design.widget.Snackbar
import android.support.v7.app.AlertDialog
import android.support.v7.view.ActionMode
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.support.v7.widget.Toolbar
import android.view.*
import com.orm.SugarContext
import com.orm.SugarRecord
import com.tsiemens.bridgescore.BridgeSession
import com.tsiemens.bridgescore.ContractBridgeType
import com.tsiemens.bridgescore.R
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    val selectedSessions = HashSet<Long>()
    var sessionsToDelete = HashSet<BridgeSession>()

    val sessionList = ArrayList<BridgeSession>()
    val adapter = SessionListAdapter(sessionList, selectedSessions)

    var actionMode: ActionMode? = null

    var sessionDialog: EditSessionDialogFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main);
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)

        val fab = findViewById(R.id.fab) as FloatingActionButton
        fab.setOnClickListener { view ->
            sessionDialog = EditSessionDialogFragment()
            sessionDialog!!.onSaveButtonAction = { f -> createNewBridgeSession(f) }
            sessionDialog!!.show(fragmentManager, "new_session")
        }

        SugarContext.init(this)

        val recycler = findViewById(R.id.list) as RecyclerView
        recycler.setHasFixedSize(true)

        val layoutMgr = LinearLayoutManager(this)
        recycler.layoutManager = layoutMgr

        adapter.circleDataViewId = R.id.tv_session_type
        adapter.onItemClick = { v, i -> startSessionActivity( sessionList[i].id ) }
        adapter.onItemSelectorClick = { v, i ->
            if(selectedSessions.contains(sessionList[i].id)) {
                selectedSessions.remove(sessionList[i].id)
                if(selectedSessions.isEmpty()) {
                    actionMode!!.finish()
                }
            } else {
                selectedSessions.add(sessionList[i].id)
                if(actionMode == null) {
                    actionMode = startSupportActionMode(SessionsActionModeCb(this))
                }
            }
        }
        recycler.adapter = adapter
    }

    inner class SessionsActionModeCb(val activity: MainActivity) : ActionMode.Callback {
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

                for(session in sessionList) {
                    if(selectedSessions.contains(session.id)) {
                        sessionsToDelete.add(session)
                    }
                }

                sessionList.removeAll(sessionsToDelete)
                adapter.notifyDataSetChanged()

                val fab = activity.findViewById(R.id.fab)!!

                Snackbar.make(fab, "Deleted " + sessionsToDelete.size + " sessions", 5000)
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
            activity.selectedSessions.clear()
        }
    }

    fun processPendingDeletes(delete: Boolean) {
        if(sessionsToDelete.isEmpty()) return
        if(!delete) {
            sessionList.addAll(sessionsToDelete)
        } else {
            for(session in sessionsToDelete) {
                session.delete()
            }
        }
        sessionsToDelete.clear()
        sortSessionList()
        adapter.notifyDataSetChanged()
    }

    override fun onResume() {
        super.onResume()
        updateSessionList()
    }

    override fun onPause() {
        processPendingDeletes(true)
        super.onPause()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.main_activity_menu, menu);
        return true;
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            R.id.about -> showAboutDialog()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    fun updateSessionList() {
        sessionList.clear()
        for( s in SugarRecord.findAll(BridgeSession::class.java) ) {
            sessionList.add(s)
        }
        sortSessionList()
        adapter.notifyDataSetChanged()
    }

    fun sortSessionList() {
        Collections.sort(sessionList, { s1, s2 -> java.lang.Long.compare(s1.id, s2.id) })
    }

    fun startSessionActivity(sessionId: Long) {
        val intent = Intent(this, BoardListActivity::class.java)
        intent.putExtra(BoardListActivity.BRIDGE_SESSION_ID, sessionId)
        startActivity(intent)
    }

    fun createNewBridgeSession(sessFrag: EditSessionDialogFragment) {
        val session = BridgeSession(timestamp = System.currentTimeMillis())
        if(sessFrag.writeToSession(session)) {
            session.save()
            startSessionActivity(session.id)
        }
    }

    class SessionListAdapter(list: List<BridgeSession>, selections: Set<Long>) :
            CircleCheckListAdapter<BridgeSession>(list, selections, R.layout.session_list_item) {

        override fun onBindViewHolder(holder: CircleCheckViewHolder<BridgeSession>?, position: Int) {
            val session = list[position]

            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE


            getTextView(holder, R.id.tv_session_type).text = when(session.type) {
                ContractBridgeType.invalid -> throw IllegalStateException()
                ContractBridgeType.duplicate -> "D"
                ContractBridgeType.rubber -> "R"
            }

            val count = session.boardCount()
            getTextView(holder, R.id.tv_board_count).text =
                    String.format("%d BOARD%s", count, if(count == 1L) "" else "S")

            val cal = Calendar.getInstance()
            cal.timeInMillis = session.timestamp
            val tz = cal.timeZone

            val dateFmt = SimpleDateFormat.getDateInstance()
            dateFmt.timeZone = tz

            var timeOfDay: String? = null
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            if(hour == 24 || hour <= 11) {
                timeOfDay = "Morning"
            } else if(hour <= 5) {
                timeOfDay = "Afternoon"
            } else {
                timeOfDay = "Evening"
            }

            getTextView(holder, R.id.tv_date).text = timeOfDay + " " + dateFmt.format(cal.time)

            getTextView(holder, R.id.tv_group).text = session.groupName

            onBindViewHolderCommon(holder, session)
        }
    }

    fun showAboutDialog() {
        AboutDialogFragment().show(fragmentManager, "about")
    }

    class AboutDialogFragment() : DialogFragment() {

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog? {
            val packageInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)

            val builder = AlertDialog.Builder(activity);
            builder.setTitle("About " + resources.getString(R.string.app_name))
                    .setMessage(String.format("v%s (build %d)\n\n%s", packageInfo.versionName,
                            packageInfo.versionCode, resources.getString(R.string.copyright)))
                    .setPositiveButton("OK", null)

            return builder.create();
        }
    }
}
