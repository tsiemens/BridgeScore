package com.tsiemens.bridgescore.ui

import android.content.Intent
import android.os.Bundle
import android.support.v7.app.AppCompatActivity
import android.support.v7.widget.LinearLayoutManager
import android.support.v7.widget.RecyclerView
import android.support.v7.widget.Toolbar
import android.util.LongSparseArray
import android.util.SparseIntArray
import android.view.*
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import com.tsiemens.bridgescore.*
import com.tsiemens.bridgescore.orm.*

import java.util.*

class DuplicateComparisonActivity : AppCompatActivity() {

    companion object {
        val BRIDGE_SESSION_ID = "session_id"

        private val SAVED_SPINNER_SELECTION = "spinner_idx"
    }

    var lastSavedInstanceState: Bundle? = null

    var sessionId: Long = -1
    var session: BridgeSession? = null
    val boardSets = ArrayList<BridgeBoardSet>()
    val boardSetsById = LongSparseArray<BridgeBoardSet>()
    val boardNumbers = ArrayList<Int>()

    // Used just for recycler data
    val roundBoards = ArrayList<BridgeBoard>()
    val roundBoardsAdapter = BoardListAdapter(roundBoards)

    val teamPositions = LongSparseArray<Direction>()

    val teamMatchpoints = LongSparseArray<Float>() // Indexed by boardSetId
    val boardMatchpoints = LongSparseArray<Float>() // Indexed by boardId
    val maxMatchpointsForBoardNo = SparseIntArray()
    val maxMatchpointsForTeam = LongSparseArray<Int>() // Indexed by boardSetId

    val boardSetAdapter = TeamListAdapter(boardSets)

    var boardSpinner: Spinner? = null
    val boardsSpinnerList = ArrayList<String>()
    var boardSpinnerAdapter: ArrayAdapter<String>? = null

    var recycler: RecyclerView? = null

    var updatingSpinner = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_duplicate_comparison)
        val toolbar = findViewById(R.id.toolbar) as Toolbar?
        setSupportActionBar(toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
        supportActionBar!!.setDisplayShowTitleEnabled(false)

        sessionId = intent.getLongExtra("session_id", -1)
        doAssert(sessionId != -1L)

        boardSpinner = findViewById(R.id.spinner_board) as Spinner
        boardSpinnerAdapter = ArrayAdapter(this, R.layout.appbar_spinner_item, boardsSpinnerList)
        boardSpinnerAdapter!!.setDropDownViewResource(R.layout.simple_spinner_item)
        boardSpinner!!.adapter = boardSpinnerAdapter
        boardSpinner!!.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if(!updatingSpinner) {
                    updateRecyclerContents()
                }
            }
        }

        recycler = findViewById(R.id.list) as RecyclerView
        recycler!!.setHasFixedSize(true)
        val layoutMgr = LinearLayoutManager(this)
        recycler!!.layoutManager = layoutMgr

        recycler!!.adapter = boardSetAdapter
    }

    // TODO delete all this, or re-use it with the sync server
    /*
    class BoardsNdefPayload(val set: BridgeBoardSet, val boards: List<BridgeBoard>) {}

    class NdefParseException(msg: String) : Exception(msg) {}

    fun getNdefBoardSet(): BoardsNdefPayload? {
        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.action)) {
            val msgs = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES);
            if(msgs.size == 0) {
                throw NdefParseException("NdefMessage Array was length 0")
            }
            try {
                val msg = msgs[0] as NdefMessage
                if (msg.records.size < 2) {
                    throw NdefParseException("NdefMessage has only " + msg.records.size + " records")
                }

                val payload = String(msg.records[0]!!.payload)
                val payloadObj = Gson().fromJson<BoardsNdefPayload>(payload, BoardsNdefPayload::class.java)
                if(payloadObj.set.publisherId == null) {
                    throw NdefParseException("Publisher Id is null")
                }
            } catch(e: ClassCastException) {
                Log.e(funcTag(), e.toString())
            } catch(e: JsonSyntaxException) {
                Log.e(funcTag(), e.toString())
            } catch(e: NdefParseException) {
                Log.e(funcTag(), e.toString())
            }

            Toast.makeText(this, "Error: Malformed NDEF message", Toast.LENGTH_LONG)
        }
        return null
    }


    fun updateNdefMessage() {
        val mimeType = "application/com.tsiemens.bridgecore.boardset"
        if(nfcAdapter != null) {
            val myBoardSet = session!!.myBoardSet()
            myBoardSet.publisherId = getDeviceId(this)
            val payload = BoardsNdefPayload(myBoardSet, myBoardSet.boards())
            val json = Gson().toJson(payload)
            val boardSetMimeRecord = NdefRecord.createMime(mimeType,
                    json.toByteArray(Charset.forName("US-ASCII")))
            val msg = NdefMessage(arrayOf(boardSetMimeRecord))
            nfcAdapter!!.setNdefPushMessage(msg, this)
        }
    }
*/

    override fun onResume() {
        super.onResume()
        // TODO delete all this, or re-use it with the sync server
/*        if(session == null) {
            // First resume. Get session from intent
            val sessionId = intent.getLongExtra("session_id", -1)

            if(sessionId == -1L) {
                var recentSession: BridgeSession? = null
                for(sess in Orm.findAll(BridgeSession::class.java)) {
                    if(recentSession == null) {
                        recentSession = sess
                    } else if(sess.id!! > recentSession.id!!) {
                        recentSession = sess
                    }
                }
                session = recentSession
                if(session == null) {
                    // At least one session should exist.
                    finish()
                }

                val ndefPayload = getNdefBoardSet()
                if(ndefPayload != null) {
                    var boardSetToReplace: BridgeBoardSet? = null
                    for(bs in session!!.boardSets()) {
                        if(bs.publisherId.equals(ndefPayload.set.publisherId)) {
                            boardSetToReplace = bs
                            break
                        }
                    }

                    ndefPayload.set.id = null
                    ndefPayload.set.sessionId = session!!.id
                    Orm.doInTransaction {
                        if(boardSetToReplace != null) {
                            Orm.deleteBoardSetAndBoards(boardSetToReplace!!)
                        }

                        Orm.save(ndefPayload.set)

                        for(b in ndefPayload.boards) {
                            b.boardSetId = ndefPayload.set.id
                            Orm.save(b)
                        }
                    }
                }
                // Else the toast is left to be shown.

            } else {
                session = Orm.findById(BridgeSession::class.java, sessionId)
                doAssert(session != null)
            }
        }*/
        // updateNdefMessage()

        val isfirstResume = session == null
        session = Orm.findById(BridgeSession::class.java, sessionId)
        if(session!!.syncMode == SessionSyncMode.noSync) {
            if(isfirstResume) {
                startSyncSettings()
            } else {
                finish()
            }
            return
        }
        updateBoardSets()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.duplicate_comparison_menu, menu);

        menu!!.findItem(R.id.generate).isVisible = BuildConfig.DEBUG
        return true;
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            android.R.id.home -> finish()
            R.id.clear -> clearRemoteBoards()
            R.id.sync_settings -> startSyncSettings()
            R.id.generate -> testGenerateOpponents()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    fun updateBoardsSpinner() {
        updatingSpinner = true
        boardsSpinnerList.clear()
        boardsSpinnerList.add(getString(R.string.total))
        for(n in boardNumbers) {
            boardsSpinnerList.add(format(this, R.string.board_number_fmt, n))
        }
        boardSpinnerAdapter!!.notifyDataSetChanged()
        updatingSpinner = false
    }

    fun updateRecyclerContents() {
        val selection = boardSpinner!!.selectedItemPosition
        if(selection == 0) {
            recycler!!.adapter = boardSetAdapter
            boardSetAdapter.notifyDataSetChanged()
        } else if (selection > 0) {
            val boardNumber = boardNumbers[selection - 1]
            roundBoards.clear()
            for(set in boardSets) {
                val board = set.boardWithNumber(boardNumber)
                if(board != null) {
                    roundBoards.add(board)
                }
            }
            recycler!!.adapter = roundBoardsAdapter
            roundBoardsAdapter.notifyDataSetChanged()
        }
        // Otherwise, this should react when the spinner selects
    }

    fun updateBoardSets() {
        boardSets.clear()
        boardSets.addAll(session!!.boardSets())
        boardSetsById.clear()
        for(set in boardSets) {
            boardSetsById.put(set.id!!, set)
        }

        val boardNumberSet = HashSet<Int>()
        for(set in boardSets) {
            for(board in set.boards()) {
                boardNumberSet.add(board.boardNumber)
            }
        }
        boardNumbers.clear()
        boardNumbers.addAll(boardNumberSet)

        repopulateTeamMatchscores()
        updateBoardsSpinner()
        updateRecyclerContents()
    }

    fun clearRemoteBoards() {
        for(set in boardSets) {
            if(!set.isMine()) {
                Orm.deleteBoardSetAndBoards(set)
            }
        }
        updateBoardSets()
    }

    fun testGenerateOpponents() {
        val myboards = session!!.myBoardSet().boards()
        val newBoardSet = BridgeBoardSet(teamName = "Test team", sessionId = session!!.id,
                publisherId = "abcd")
        Orm.save(newBoardSet)
        for(board in myboards) {
            val newBoard = BridgeBoard(boardNumber = board.boardNumber,
                    level = 4, suit = Suit.spades, doubled = Doubled.undoubled,
                    tricks = 10, declarer = Seat.south, mySeat = board.mySeat,
                    boardSetId = newBoardSet.id)
            Orm.save(newBoard)
        }
        updateBoardSets()
        repopulateTeamMatchscores()
        boardSetAdapter.notifyDataSetChanged()
    }

    fun repopulateTeamMatchscores() {
        maxMatchpointsForBoardNo.clear()
        boardMatchpoints.clear()
        val boardsOfNumber = ArrayList<BridgeBoard>(boardNumbers.size)
        for(boardNo in boardNumbers) {
            for(set in boardSets) {
                val board = set.boardWithNumber(boardNo)
                if(board != null) {
                    boardsOfNumber.add(board)
                }
            }
            maxMatchpointsForBoardNo.put(boardNo, boardsOfNumber.size - 1)
            val mpts = boardMatchpoints(boardsOfNumber)
            doAssert(mpts.size == boardsOfNumber.size)
            for((bId, mp) in mpts) {
                boardMatchpoints.put(bId, mp)
            }
            boardsOfNumber.clear()
        }

        teamMatchpoints.clear()
        maxMatchpointsForTeam.clear()
        for(set in boardSets) {
            var teamMpts = 0f
            var maxTeamMpts = 0
            for(board in set.boards()) {
                teamMpts += boardMatchpoints[board.id!!]
                maxTeamMpts += maxMatchpointsForBoardNo[board.boardNumber]
            }
            teamMatchpoints.put(set.id!!, teamMpts)
            maxMatchpointsForTeam.put(set.id!!, maxTeamMpts)
        }
    }

    fun bindViewHolderCommon(holder: ViewHolder?, boardSet: BridgeBoardSet,
                             mpts: Float, maxMpts: Int) {

        getTextView(holder, R.id.tv_team).text = boardSet.teamName
        // Ignore deprecation. New method is only in api 23
        getTextView(holder, R.id.tv_team).setTextColor( resources.getColor(
                if(boardSet.isMine()) R.color.colorAccent else android.R.color.white))

        getTextView(holder, R.id.tv_matchpoints).text = String.format("(%s/%d)",
                prettyRoundedFloat(mpts), maxMpts)

        val pct = if(maxMpts == 0) 50f else mpts / maxMpts * 100
        getTextView(holder, R.id.tv_matchpoint_pct).text = String.format("%s%%",
                prettyRoundedFloat(pct))
    }

    class ViewHolder(iv: View?) : RecyclerView.ViewHolder(iv) {}

    inner class TeamListAdapter(list: List<BridgeBoardSet>) :
            ListAdapter<BridgeBoardSet, ViewHolder>(list) {

        override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): ViewHolder? {
            val view = LayoutInflater.from(parent!!.context)
                    .inflate(R.layout.duplicate_comparison_list_item, null)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder?, position: Int) {
            val boardSet = list[position]

            bindViewHolderCommon(holder, boardSet, teamMatchpoints[boardSet.id!!],
                    maxMatchpointsForTeam[boardSet.id!!])
            getTextView(holder, R.id.tv_direction).text = getString(
                    if(teamPositions[boardSet.id!!] == Direction.ns) R.string.north_south
                    else R.string.east_west)

            holder!!.itemView.findViewById(R.id.ll_contract).visibility = View.GONE
        }
    }

    inner class BoardListAdapter(list: List<BridgeBoard>) :
            ListAdapter<BridgeBoard, ViewHolder>(list) {

        override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): ViewHolder? {
            val view = LayoutInflater.from(parent!!.context)
                    .inflate(R.layout.duplicate_comparison_list_item, null)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder?, position: Int) {
            val board = list[position]
            val boardSet = boardSetsById[board.boardSetId!!]

            bindViewHolderCommon(holder, boardSet, boardMatchpoints[board.id!!],
                    maxMatchpointsForBoardNo[board.boardNumber])

            getTextView(holder, R.id.tv_direction).text = getString(
                    if(board.mySeat == Seat.north || board.mySeat == Seat.south)
                        R.string.north_south else R.string.east_west)

            holder!!.itemView.findViewById(R.id.ll_contract).visibility = View.VISIBLE
            bindBoardContractViewHolder(holder, board, "-", pointsFmt = "(%s)")
        }
    }

    fun startSyncSettings() {
        val intent = Intent(this, SyncConfigActivity::class.java)
        intent.putExtra(SyncConfigActivity.BRIDGE_SESSION_ID, sessionId)
        startActivity(intent)
    }

}
