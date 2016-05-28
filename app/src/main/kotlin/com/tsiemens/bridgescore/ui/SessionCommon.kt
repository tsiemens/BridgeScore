package com.tsiemens.bridgescore.ui

import android.app.Dialog
import android.app.DialogFragment
import android.os.Bundle
import android.support.v7.app.AlertDialog
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.ContractBridgeType
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.Seat

class EditSessionDialogFragment() : DialogFragment() {
    var onSaveButtonAction: ((EditSessionDialogFragment)-> Unit)? = null
    var session: BridgeSession? = null

    var mySeatHelper: SeatSelectionHelper? = null
    var contentView: View? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog? {
        val builder = AlertDialog.Builder(activity);
        contentView = activity.layoutInflater.inflate(R.layout.session_dialog, null)

        mySeatHelper = SeatSelectionHelper(
                contentView!!.findViewById(R.id.rg_my_seat) as RadioGroup,
                R.id.rb_north, R.id.rb_east, R.id.rb_south, R.id.rb_west)

        populateFields(contentView!!)

        builder.setMessage((if(session != null) "Edit" else "New" ) + " Bridge Session")
                .setPositiveButton("OK", { dialog, id -> onPositiveButton() })
                .setNegativeButton("Cancel", null)
                .setView(contentView)

        return builder.create();
    }

    fun populateFields(view: View) {
        if(session == null) return

        val bprEt = view.findViewById(R.id.et_boards_per_round) as EditText
        bprEt.text.clear()
        bprEt.text.append(session!!.boardsPerRound.toString())

        TODO()
    }

    fun onPositiveButton() {
        if(onSaveButtonAction != null) {
            onSaveButtonAction!!(this)
        }
    }

    fun writeToSession(session: BridgeSession): Boolean {

        var boardsPerRound = 0
        try {
            boardsPerRound =
                    (contentView!!.findViewById(R.id.et_boards_per_round) as EditText).text.toString().toInt()
        } catch(e: NumberFormatException) {}

        if(boardsPerRound == 0) {
            Toast.makeText(activity, "Boards per round", Toast.LENGTH_SHORT).show()
            return false
        }

        val mySeat = mySeatHelper!!.getSelectedSeat()
        if(mySeat == Seat.invalid) {
            Toast.makeText(activity, "My Seat", Toast.LENGTH_SHORT).show()
            return false
        }

        val type = when((contentView!!.findViewById(R.id.rg_session_type) as RadioGroup).checkedRadioButtonId) {
            R.id.rb_duplicate -> ContractBridgeType.duplicate
            R.id.rb_rubber -> ContractBridgeType.rubber
            else -> throw IllegalStateException()
        }

        session.boardsPerRound = boardsPerRound
        session.mySeatDefault = mySeat
        session.groupName = (contentView!!.findViewById(R.id.et_group_name) as EditText).text.toString()
        session.type = type
        return true
    }
}

