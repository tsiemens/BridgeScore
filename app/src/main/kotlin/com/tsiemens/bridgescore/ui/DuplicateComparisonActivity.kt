package com.tsiemens.bridgescore.ui

import android.app.ProgressDialog
import android.content.Intent
import android.os.AsyncTask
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
import android.widget.Toast
import com.tsiemens.bridgescore.*
import com.tsiemens.bridgescore.api.ApiBoardSet
import com.tsiemens.bridgescore.api.getBoardsSets
import com.tsiemens.bridgescore.api.updateBoardSet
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
    var myBoardSetId: Long? = null
    val boardNumbers = ArrayList<Int>()

    // Used just for recycler data
    val roundBoards = ArrayList<BridgeBoard>()
    val roundBoardsAdapter = BoardListAdapter(roundBoards)

    val teamPositions = LongSparseArray<Direction>()

    val teamMatchpoints = LongSparseArray<Float>() // Indexed by boardSetId
    val boardMatchpoints = LongSparseArray<Float>() // Indexed by boardId
    val maxMatchpointsForBoardNoNS = SparseIntArray()
    val maxMatchpointsForBoardNoEW = SparseIntArray()
    val maxMatchpointsForTeam = LongSparseArray<Int>() // Indexed by boardSetId

    val teamDuplicatePoints = LongSparseArray<Int>() // Indexed by boardSetId

    val boardSetAdapter = TeamListAdapter(boardSets)

    var boardSpinner: Spinner? = null
    val boardsSpinnerList = ArrayList<String>()
    var boardSpinnerAdapter: ArrayAdapter<String>? = null

    var recycler: RecyclerView? = null

    var updatingSpinner = false

    var hasDoneInitialPush = false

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

    override fun onResume() {
        super.onResume()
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
        doAssert(session!!.syncGuid != null)
        doAssert(session!!.syncServer != null)
        updateBoardSets()
        if(!hasDoneInitialPush && session!!.syncMode == SessionSyncMode.pushPull) {
            PushBoardsTask().execute()
        } else {
            PullBoardsTask().execute()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.duplicate_comparison_menu, menu);

        menu!!.findItem(R.id.generate).isVisible = BuildConfig.DEBUG
        menu.findItem(R.id.debug).isVisible = TRACE_ENABLED
        return true;
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            android.R.id.home -> finish()
            R.id.sync -> PullBoardsTask().execute()
            R.id.sync_settings -> startSyncSettings()
            R.id.generate -> testGenerateOpponents()
            R.id.debug -> startActivity(Intent(this, DebugActivity::class.java))
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    fun updateBoardsSpinner() {
        updatingSpinner = true
        boardsSpinnerList.clear()
        boardsSpinnerList.add(getString(R.string.total))
        for(n in boardNumbers) {
            boardsSpinnerList.add(fmtString(this, R.string.board_number_fmt, n))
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
            roundBoards.sortByDescending { b ->
                matchpointPct(boardMatchpoints[b.id!!], maxBoardMatchpoints(b))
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
        var mySetIdx: Int? = null
        var idx = 0
        for(set in boardSets) {
            boardSetsById.put(set.id!!, set)
            if(set.isMine()) {
                myBoardSetId = set.id!!
                if(session!!.syncMode == SessionSyncMode.pullOnly) {
                    mySetIdx = idx
                }
            }
            idx++
        }
        // In pull only mode, we don't try to compare our local copy
        if(mySetIdx != null) {
            boardSets.removeAt(mySetIdx)
        }

        val boardNumberSet = HashSet<Int>()
        for(set in boardSets) {
            var nsCnt = 0
            var ewCnt = 0
            for(board in set.boards()) {
                boardNumberSet.add(board.boardNumber)
                if(board.playerIsNorthSouth()) {
                    nsCnt++
                } else {
                    ewCnt++
                }
            }
            // Take the average to get the team's orientation
            teamPositions.put(set.id!!, if(nsCnt >= ewCnt) Direction.ns else Direction.ew)
        }
        boardNumbers.clear()
        boardNumbers.addAll(boardNumberSet)
        Collections.sort(boardNumbers)

        repopulateTeamMatchscores()
        boardSets.sortByDescending { bs ->
            matchpointPct(teamMatchpoints[bs.id!!], maxMatchpointsForTeam[bs.id!!])
        }

        updateBoardsSpinner()
        updateRecyclerContents()
    }

    inner class PushBoardsTask : AsyncTask<Void, Void, Boolean>() {
        var progress: ProgressDialog? = null

        override fun onPreExecute() {
            progress = ProgressDialog.show(this@DuplicateComparisonActivity, null,
                    "Pushing boards to ${session!!.syncServer} ...", true)
        }

        override fun doInBackground(vararg params: Void?): Boolean {
            val myBoardSet = boardSetsById[myBoardSetId!!]
            val apiBoardSet = ApiBoardSet(myBoardSet, myBoardSet.boards())
            return updateBoardSet(session!!.syncServer!!, session!!.syncServerPassword,
                    session!!.syncGuid!!, apiBoardSet, getDeviceId(this@DuplicateComparisonActivity))
        }

        override fun onPostExecute(result: Boolean) {
            progress!!.dismiss()
            progress = null

            if(result) {
                hasDoneInitialPush = true
                PullBoardsTask().execute()
            } else {
                Toast.makeText(this@DuplicateComparisonActivity, "Failed to push scores to server",
                        Toast.LENGTH_SHORT).show()
            }
        }
    }

    inner class PullBoardsTask : AsyncTask<Void, Void, List<ApiBoardSet>?>() {
        var progress: ProgressDialog? = null

        override fun onPreExecute() {
            progress = ProgressDialog.show(this@DuplicateComparisonActivity, null,
                    "Getting boards from ${session!!.syncServer} ...", true)
        }

        override fun doInBackground(vararg params: Void?): List<ApiBoardSet>? {
            return getBoardsSets(session!!.syncServer!!, session!!.syncGuid!!)
        }

        override fun onPostExecute(result: List<ApiBoardSet>?) {
            progress!!.dismiss()
            progress = null

            if(result != null) {
                val myDevIdHash = sha1HashHex(getDeviceId(this@DuplicateComparisonActivity))
                        .toLowerCase()

                Orm.doInTransaction {
                    for(set in boardSets) {
                        if(!set.isMine()) {
                            Orm.deleteBoardSetAndBoards(set)
                        }
                    }
                    for(set in result) {
                        if(set.boardSet.publisherId!!.toLowerCase() == myDevIdHash &&
                                session!!.syncMode == SessionSyncMode.pushPull) {
                            // Ignore our board if we are pushing
                            continue
                        }
                        set.boardSet.sessionId = sessionId
                        Orm.save(set.boardSet)
                        for(board in set.boards) {
                            board.boardSetId = set.boardSet.id
                            Orm.save(board)
                        }
                    }
                }
                updateBoardSets()
            } else {
                Toast.makeText(this@DuplicateComparisonActivity, "Failed to push scores to server",
                        Toast.LENGTH_SHORT).show()
            }
        }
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
        boardSetAdapter.notifyDataSetChanged()
    }

    fun repopulateTeamMatchscores() {
        maxMatchpointsForBoardNoNS.clear()
        maxMatchpointsForBoardNoEW.clear()
        boardMatchpoints.clear()
        val boardsOfNumberNS = ArrayList<BridgeBoard>(boardNumbers.size)
        val boardsOfNumberEW = ArrayList<BridgeBoard>(boardNumbers.size)
        for(boardNo in boardNumbers) {
            for(set in boardSets) {
                val board = set.boardWithNumber(boardNo)
                if(board != null) {
                    if(board.playerIsNorthSouth()) {
                        boardsOfNumberNS.add(board)
                    } else {
                        boardsOfNumberEW.add(board)
                    }
                }
            }
            maxMatchpointsForBoardNoNS.put(boardNo, boardsOfNumberNS.size - 1)
            maxMatchpointsForBoardNoEW.put(boardNo, boardsOfNumberEW.size - 1)
            val mptsNS = boardMatchpoints(boardsOfNumberNS)
            val mptsEW = boardMatchpoints(boardsOfNumberEW)
            doAssert(mptsNS.size == boardsOfNumberNS.size)
            doAssert(mptsEW.size == boardsOfNumberEW.size)
            for((bId, mp) in mptsNS) {
                boardMatchpoints.put(bId, mp)
            }
            for((bId, mp) in mptsEW) {
                boardMatchpoints.put(bId, mp)
            }
            boardsOfNumberNS.clear()
            boardsOfNumberEW.clear()
        }

        teamMatchpoints.clear()
        maxMatchpointsForTeam.clear()
        teamDuplicatePoints.clear()
        for(set in boardSets) {
            var teamMpts = 0f
            var maxTeamMpts = 0
            var teamDupPoints = 0
            for(board in set.boards()) {
                teamMpts += boardMatchpoints[board.id!!]
                if(board.playerIsNorthSouth()) {
                    maxTeamMpts += maxMatchpointsForBoardNoNS[board.boardNumber]
                } else {
                    maxTeamMpts += maxMatchpointsForBoardNoEW[board.boardNumber]
                }

                teamDupPoints += duplicateBoardScore(board)
            }
            teamMatchpoints.put(set.id!!, teamMpts)
            maxMatchpointsForTeam.put(set.id!!, maxTeamMpts)
            teamDuplicatePoints.put(set.id!!, teamDupPoints)
        }
    }

    fun matchpointPct(mpts: Float, max: Int): Float {
        return if(max == 0) 50f else mpts / max * 100f
    }

    fun maxBoardMatchpoints(board: BridgeBoard): Int {
        return if(board.playerIsNorthSouth()) maxMatchpointsForBoardNoNS[board.boardNumber]
            else maxMatchpointsForBoardNoEW[board.boardNumber]
    }

    fun bindViewHolderCommon(holder: ViewHolder?, boardSet: BridgeBoardSet,
                             mpts: Float, maxMpts: Int) {

        getTextView(holder, R.id.tv_team).text = boardSet.teamName
        // Ignore deprecation. New method is only in api 23
        getTextView(holder, R.id.tv_team).setTextColor( resources.getColor(
                if(boardSet.isMine()) R.color.colorAccent else android.R.color.white))

        getTextView(holder, R.id.tv_matchpoints).text = String.format("(%s/%d)",
                prettyRoundedFloat(mpts), maxMpts)

        getTextView(holder, R.id.tv_matchpoint_pct).text = String.format("%s%%",
                prettyRoundedFloat(matchpointPct(mpts, maxMpts)))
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
            setDirectionText(getTextView(holder, R.id.tv_direction),
                    teamPositions[boardSet.id!!] == Direction.ns)
            setBoardPointsText(getTextView(holder, R.id.tv_score),
                    teamDuplicatePoints[boardSet.id!!], fmt = "(%s)")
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
                    maxBoardMatchpoints(board))

            setDirectionText(getTextView(holder, R.id.tv_direction), board.playerIsNorthSouth())

            holder!!.itemView.findViewById(R.id.ll_contract).visibility = View.VISIBLE
            bindBoardContractViewHolder(holder, board, "-",
                    duplicateBoardScore(board), duplicateContractVulnerability(board),
                    pointsFmt = "(%s)")
        }
    }

    fun startSyncSettings() {
        val intent = Intent(this, SyncConfigActivity::class.java)
        intent.putExtra(SyncConfigActivity.BRIDGE_SESSION_ID, sessionId)
        startActivity(intent)
    }

}
