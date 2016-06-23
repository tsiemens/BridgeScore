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
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import com.tsiemens.bridgescore.*
import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.BridgeBoardSet
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.orm.Orm
import java.util.*

class BoardListActivity : AppCompatActivity() {

    companion object {
        val BRIDGE_SESSION_ID = "session_id"

        private val SAVED_SPINNER_SELECTION = "round_spinner_idx"
    }

    var lastSavedInstanceState: Bundle? = null

    val selectedBoards = HashSet<Long>()
    var boardsToDelete = HashSet<Long>()

    var session: BridgeSession? = null
    var boardSet: BridgeBoardSet? = null
    var boards = HashMap<Long, BridgeBoard>()
    val boardList = ArrayList<BridgeBoard>()
    val adapter = BoardListAdapter(boardList, selectedBoards)

    var actionMode: ActionMode? = null

    var roundsList: ArrayList<String> = ArrayList(3)
    var roundsSpinnerAdapter: ArrayAdapter<String>? = null
    var roundsSpinner: Spinner? = null

    var updatingRoundsSpinner = false
    var updateSelectedRoundOnResume = true

    var isInitialSpinnerUpdate = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lastSavedInstanceState = savedInstanceState

        setContentView(R.layout.activity_board_list)
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
        supportActionBar!!.setDisplayShowTitleEnabled(false)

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
        boardSet = session!!.myBoardSet()
        doAssert(boardSet != null)

        roundsSpinner = findViewById(R.id.spinner_round) as Spinner
        roundsSpinnerAdapter = ArrayAdapter(this, R.layout.appbar_spinner_item, roundsList)
        roundsSpinnerAdapter!!.setDropDownViewResource(R.layout.simple_spinner_item)
        roundsSpinner!!.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if(!updatingRoundsSpinner) {
                    updateBoardList()
                }
            }
        }

        roundsSpinner!!.adapter = roundsSpinnerAdapter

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
    }

    override fun onSaveInstanceState(outState: Bundle?) {
        super.onSaveInstanceState(outState)
        // Ignore the Kotlin lint warning here for now
        outState!!.putInt(SAVED_SPINNER_SELECTION, roundsSpinner!!.selectedItemPosition)
    }

    override fun onResume() {
        super.onResume()
        queryBoards()
        updateRoundsSpinnerAndBoardList(updateSelectedRoundOnResume)
        updateSelectedRoundOnResume = false

        // Restore state cleared by orientation changes, etc.
        if(lastSavedInstanceState != null) {
            val spinnerSelection = lastSavedInstanceState!!.getInt(SAVED_SPINNER_SELECTION, -1)
            if(spinnerSelection != -1) {
                roundsSpinner!!.setSelection(spinnerSelection)
            }
            lastSavedInstanceState = null
        }
    }

    override fun onPause() {
        processPendingDeletes(true)
        super.onPause()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.board_list_menu, menu);
        menu!!.findItem(R.id.debug).isVisible = TRACE_ENABLED
        return true;
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            android.R.id.home -> finish()
            R.id.edit -> showSessionEditor()
            R.id.compare -> startDuplicateComparisonActivity()
            R.id.debug -> startActivity(Intent(this, DebugActivity::class.java))
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun startDuplicateComparisonActivity() {
        val intent = Intent(this, DuplicateComparisonActivity::class.java)
        intent.putExtra(DuplicateComparisonActivity.BRIDGE_SESSION_ID, session!!.id)
        startActivity(intent)
    }

    private fun showSessionEditor() {
        val sessionDialog = EditSessionDialogFragment(session, boardSet)
        sessionDialog.onSaveButtonAction = { f -> updateSessionDetails(f) }
        sessionDialog.show(fragmentManager, "edit_session")
    }

    private fun updateSessionDetails(sessFrag: EditSessionDialogFragment): Boolean {
        val originalSeat = session!!.mySeatDefault
        if(sessFrag.writeToSession(session!!, boardSet!!, boards.values)) {
            Orm.doInTransaction { ->
                Orm.save(boardSet!!)
                Orm.save(session!!)
                if(originalSeat != session!!.mySeatDefault) {
                    for (board in boards.values) {
                        Orm.save(board)
                    }
                }
            }
            updateRoundsSpinnerAndBoardList(false)
            return true
        } else {
            return false
        }
    }

    private fun updateRoundsSpinner() {
        updatingRoundsSpinner = true
        val roundCnt = numberOfRounds()

        roundsList.clear()
        roundsList.add(getString(R.string.board_list_all_rounds))
        for(i in 1 .. roundCnt) {
            roundsList.add(fmtString(this, R.string.board_list_round_fmt, i ))
        }
        roundsSpinnerAdapter!!.notifyDataSetChanged()
        updatingRoundsSpinner = false
    }

    private fun updateRoundsSpinnerAndBoardList(selectLast: Boolean) {
        updateRoundsSpinner()
        if(selectLast) {
            updatingRoundsSpinner = true
            val prevPos = roundsSpinner!!.selectedItemPosition
            val nextPos = roundsList.size - 1
            roundsSpinner!!.setSelection(nextPos)
            if(!isInitialSpinnerUpdate && prevPos != nextPos && nextPos != 0) {
                // Changing this selection could be confusing.
                // Show a hint to try to clear this up.
                val fab = findViewById(R.id.fab)!!
                Snackbar.make(fab,
                        fmtString(this, R.string.board_round_change_hint_fmt, nextPos), 5000)
                        .setAction(R.string.board_round_change_hint_action, { v ->
                            roundsSpinner!!.setSelection(0)
                        })
                        .show()
            }
            updatingRoundsSpinner = false
        }
        isInitialSpinnerUpdate = false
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
                        boardsToDelete.add(board.id!!)
                    }
                }

                boardList.removeAll { board -> boardsToDelete.contains(board.id) }
                if(roundsSpinner!!.selectedItemPosition == 0) {
                   updateRoundsSpinner()
                } else if(boardList.isEmpty()) {
                    updateRoundsSpinnerAndBoardList(true)
                } else {
                    adapter.notifyDataSetChanged()
                }

                val fab = activity.findViewById(R.id.fab)!!

                Snackbar.make(fab, fmtString(activity, R.string.board_list_deleted_boards_fmt,
                        boardsToDelete.size), 5000)
                        .setCallback(object: Snackbar.Callback() {
                            override fun onDismissed(snackbar: Snackbar?, event: Int) {
                                processPendingDeletes(event !=
                                        Snackbar.Callback.DISMISS_EVENT_ACTION)
                            }
                        })
                        .setAction(R.string.undo, { v -> }).show()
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
            boardsToDelete.clear()
            updateRoundsSpinnerAndBoardList(false)
        } else {
            for(id in boardsToDelete) {
                Orm.delete(boards[id]!!)
                boards.remove(id)
            }
            boardsToDelete.clear()
        }
    }

    fun nonDeletedBoards(): List<BridgeBoard> {
        return boards.values.filter { board -> !boardsToDelete.contains(board.id) }
    }

    private fun lastBoardNumber(): Int? {
        var max = 0
        for(board in nonDeletedBoards()) {
            max = if(board.boardNumber > max) board.boardNumber else max
        }
        return if(max == 0) null else max
    }

    private fun numberOfRounds(): Int {
        val boardCnt = lastBoardNumber()
        val roundCnt: Int
        if(boardCnt == null) {
            roundCnt = 1
        } else {
            roundCnt = Math.ceil( boardCnt * 1.0 / session!!.boardsPerRound ).toInt()
        }
        return roundCnt
    }

    fun queryBoards() {
        boards.clear()
        boards.putAll( boardSet!!.boards().map { board -> Pair( board.id!!, board ) } )
    }

    fun updateBoardList() {
        val roundToShow = roundsSpinner!!.selectedItemPosition

        boardList.clear()
        if(roundToShow == 0) {
            boardList.addAll(nonDeletedBoards())
        } else {
            for(board in nonDeletedBoards()) {
                if(board.boardNumber > ( roundToShow - 1 ) * session!!.boardsPerRound &&
                        board.boardNumber <= roundToShow * session!!.boardsPerRound) {
                    boardList.add(board)
                }
            }
        }
        sortBoardList()
        adapter.notifyDataSetChanged()
    }

    fun sortBoardList() {
        Collections.sort(boardList, { s1, s2 -> Integer.compare(s1.boardNumber, s2.boardNumber) })
    }

    inner class BoardListAdapter(list: List<BridgeBoard>, selections: Set<Long>) :
            CircleCheckListAdapter<BridgeBoard>(list, selections, R.layout.board_list_item) {

        override fun onBindViewHolder(holder: CircleCheckViewHolder<BridgeBoard>?, position: Int) {
            val board = list[position]
            val bufferView = holder!!.itemView.findViewById(R.id.bottom_buffer_view)
            bufferView.visibility = if(position == list.size - 1) View.VISIBLE else View.GONE

            getTextView(holder, R.id.tv_my_position).text = board.mySeat.name
            getTextView(holder, R.id.tv_board_number).text = board.boardNumber.toString()
            getTextView(holder, R.id.tv_my_position).text =
                    getString(when(board.mySeat.clockwiseDistFrom(board.declarer)) {
                        0 -> R.string.declarer
                        1, 3 -> R.string.defence
                        2 -> R.string.dummy
                        else -> throw IllegalStateException(
                                "Unexpected dist from declarer. My Seat: " + board.mySeat +
                                        "Decl: " + board.declarer + "dist: " +
                                        board.mySeat.clockwiseDistFrom(board.declarer))
                    })

            bindBoardContractViewHolder(holder, board, getString(R.string.made))

            onBindViewHolderCommon(holder, board)
        }
    }

    fun startBoardEditor(boardId: Long? = null) {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.BOARD_SET_ID, boardSet!!.id)
        if(boardId != null) {
            intent.putExtra(BoardEditActivity.BOARD_ID, boardId)
        } else {
            val boardNo: Int? = predictNextBoardNo()
            if(boardNo != null) {
                intent.putExtra(BoardEditActivity.DEFAULT_BOARD_NUMBER, boardNo)
            }

            // Go to latest round when adding a new board
            updateSelectedRoundOnResume = true
        }
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, true)
        intent.putExtra(BoardEditActivity.MY_SEAT_KEY, session!!.mySeatDefault.toString())
        startActivity(intent)
    }

    /**
     * Get the expected next board number to be created.
     * This will only guess a board in the last round, which is the only one missing.
     * Otherwise, null is returned.
     * eg. If the last round is 2 (3 bps) and we have played boards 4 and 6, return 5
     */
    fun predictNextBoardNo(): Int? {
        val lastRound = numberOfRounds()
        val boardsInRound = HashSet<Int>()
        val firstInRound = ((lastRound - 1) * session!!.boardsPerRound) + 1
        val lastInRound = lastRound * session!!.boardsPerRound

        for((id, board) in boards) {
            if(board.boardNumber >= firstInRound && board.boardNumber <= lastInRound) {
                boardsInRound.add(board.boardNumber)
            }
        }
        if(boardsInRound.size == session!!.boardsPerRound - 1) {
            for(i in firstInRound .. lastInRound) {
                if(!boardsInRound.contains(i)) {
                    return i
                }
            }
            throw IllegalStateException()
        } else {
            return null
        }
    }
}
