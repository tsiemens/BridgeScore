package com.tsiemens.bridgescore.ui

import android.os.AsyncTask
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.preference.PreferenceManager
import android.support.design.widget.FloatingActionButton
import android.support.v4.app.Fragment
import android.support.v4.app.FragmentTransaction
import android.util.Log
import android.view.*
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.api.ApiSession
import com.tsiemens.bridgescore.api.getSessions
import com.tsiemens.bridgescore.api.newSession
import com.tsiemens.bridgescore.doAssert
import com.tsiemens.bridgescore.funcTag
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.orm.Orm
import com.tsiemens.bridgescore.preference.PREF_DEFAULT_SYNC_SERVER
import com.tsiemens.bridgescore.preference.PREF_DEFAULT_SYNC_SERVER_PASSWORD

class SyncConfigActivity : AppCompatActivity() {

    companion object {
        val BRIDGE_SESSION_ID = "session_id"
    }

    var session: BridgeSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sync_config)

        supportActionBar!!.setDisplayHomeAsUpEnabled(true)

        val sessionId = intent.getLongExtra("session_id", -1)
        doAssert(sessionId != -1L)
        session = Orm.findById(BridgeSession::class.java, sessionId)

        val hostFrag = HostSelectionFragment()
        hostFrag.activity = this
        supportFragmentManager.beginTransaction().add(R.id.frag_container, hostFrag)
                .addToBackStack(null)
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                .commit()

        val backButton = findViewById(R.id.btn_back) as Button
        backButton.setOnClickListener { view -> supportFragmentManager.popBackStack() }

        val nextButton = findViewById(R.id.btn_next) as Button
        nextButton.setOnClickListener { view ->
            val nextFragCls = getCurrentFragment().onNextPressed()
            if(nextFragCls != null) {
                val nextFrag = nextFragCls.getConstructor().newInstance()
                nextFrag.activity = this@SyncConfigActivity
                supportFragmentManager.beginTransaction().replace(R.id.frag_container, nextFrag)
                        .addToBackStack(null)
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .commit()
            }
        }

        supportFragmentManager.addOnBackStackChangedListener { ->
            if(supportFragmentManager.backStackEntryCount == 0) {
                finish()
            }
        }
    }

    fun getCurrentFragment(): SyncConfigFragment {
        val frags = supportFragmentManager.fragments
        return frags[supportFragmentManager.backStackEntryCount - 1] as SyncConfigFragment
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.sync_config_menu, menu);
        return true;
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        val syncItem = menu!!.findItem(R.id.sync)
        syncItem.isVisible = getCurrentFragment() is SessionSelectionFragment
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            android.R.id.home -> finish()
            R.id.sync -> { RequestSessionsTask().execute() }
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    inner class RequestSessionsTask : AsyncTask<Void, Void, Unit>() {
        override fun doInBackground(vararg params: Void?) {
            val sessions = getSessions(session!!.syncServer!!)
            Log.d(funcTag(), "Done task. got $sessions")
            // TODO
        }
    }

    inner class NewSessionTask : AsyncTask<ApiSession, Void, Unit>() {
        override fun doInBackground(vararg params: ApiSession) {
            val newSessId = newSession(session!!.syncServer!!, session!!.syncServerPassword,
                    params[0])
            Log.d(funcTag(), "Done task. got $newSessId")
            // TODO
        }

    }

    abstract class SyncConfigFragment() : Fragment() {
        var activity: SyncConfigActivity? = null

        override fun onStart() {
            super.onStart()
            activity!!.supportActionBar!!.setTitle(getTitle())
            activity!!.findViewById(R.id.btn_back)!!.visibility =
                    if(prevButtonEnabled()) View.VISIBLE else View.GONE
            (activity!!.findViewById(R.id.btn_next)!! as Button).text =
                    getString(nextButtonTextId())

            activity!!.invalidateOptionsMenu()
        }

        abstract fun onNextPressed(): Class<out SyncConfigFragment>?
        abstract fun getTitle(): Int

        open fun prevButtonEnabled() = true
        open fun nextButtonTextId() = R.string.next
    }

    class HostSelectionFragment() : SyncConfigFragment() {
        var hostText: EditText? = null
        var passwordText: EditText? = null

        override fun onCreateView(inflater: LayoutInflater?, container: ViewGroup?,
                                  savedInstanceState: Bundle?): View? {
            val v = inflater!!.inflate(R.layout.fragment_sync_config_host, container, false)
            val prefs = PreferenceManager.getDefaultSharedPreferences(activity)
            val session = activity!!.session!!
            hostText = v.findViewById(R.id.et_sync_domain) as EditText
            hostText!!.text.clear()
            hostText!!.text.append(if(session.syncServer != null) session.syncServer
                    else prefs.getString(PREF_DEFAULT_SYNC_SERVER, ""))

            passwordText = v.findViewById(R.id.et_sync_domain_password) as EditText
            passwordText!!.text.clear()
            passwordText!!.text.append(
                    if(session.syncServerPassword != null) session.syncServerPassword
                    else prefs.getString(PREF_DEFAULT_SYNC_SERVER_PASSWORD, ""))
            return v
        }

        override fun onNextPressed(): Class<out SyncConfigFragment>? {
            if(hostText!!.text.toString().isEmpty()) {
                Toast.makeText(activity, R.string.sync_host_required, Toast.LENGTH_SHORT).show()
                return null
            }
            activity!!.session!!.syncServer = hostText!!.text.toString()
            val password = passwordText!!.text.toString()
            activity!!.session!!.syncServerPassword = if(password.isEmpty()) null else password
            return SessionSelectionFragment::class.java
        }

        override fun getTitle() = R.string.sync_frag_title_host
        override fun prevButtonEnabled() = false
    }

    class SessionSelectionFragment() : SyncConfigFragment() {
        override fun onCreateView(inflater: LayoutInflater?, container: ViewGroup?,
                                  savedInstanceState: Bundle?): View? {
            val v = inflater!!.inflate(R.layout.fragment_sync_config_list, container, false)
            val fab = v.findViewById(R.id.fab) as FloatingActionButton
            fab.setOnClickListener { v -> onAddSessionFabClick() }
            return v
        }

        override fun onNextPressed(): Class<out SyncConfigFragment>? {
            return SyncModeSelectionFragment::class.java
        }

        override fun getTitle() = R.string.sync_frag_title_session

        fun onAddSessionFabClick() {
            val dialog = NewRemoteSessionDialogFragment(activity!!.session)
            dialog.onDoneAction = { sess ->
                activity!!.NewSessionTask().execute(sess) }
            dialog.show(activity!!.fragmentManager, "new_session_dialog")
        }
    }

    class SyncModeSelectionFragment() : SyncConfigFragment() {
        override fun onCreateView(inflater: LayoutInflater?, container: ViewGroup?,
                                  savedInstanceState: Bundle?): View? {
            val v = inflater!!.inflate(R.layout.fragment_sync_config_mode, container, false)
            return v
        }

        override fun onNextPressed(): Class<out SyncConfigFragment>? {
            return null
        }

        override fun getTitle() = R.string.sync_frag_title_mode
        override fun nextButtonTextId() = R.string.done
    }
}
