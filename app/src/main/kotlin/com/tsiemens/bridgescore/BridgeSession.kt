package com.tsiemens.bridgescore

import com.orm.SugarRecord
import com.orm.SugarTransactionHelper

class BridgeSession(var groupName: String = "",
                    var mySeatDefault: Seat = Seat.invalid,
                    var boardsPerRound: Int = 1,
                    var timestamp: Long = 0,
                    var type: ContractBridgeType = ContractBridgeType.invalid) : SugarRecord() {

    fun boards(): List<BridgeBoard> {
        return SugarRecord.find(BridgeBoard::class.java, "session_id = ?", this.id.toString())
    }

    fun boardCount(): Long {
        val args = Array<String>( 1, { i -> id.toString() } )
        return SugarRecord.count<BridgeBoard>(BridgeBoard::class.java, "session_id = ?", args)
    }

    fun validate(): Boolean {
        return mySeatDefault != Seat.invalid && boardsPerRound > 0 &&
                type != ContractBridgeType.invalid
    }

    override fun save(): Long {
        doAssert(validate())
        return super.save()
    }

    override fun delete(): Boolean {
        var retVal = false
        SugarTransactionHelper.doInTransaction { ->
            for(board in boards()) {
                board.delete()
            }
            retVal = super.delete()
        }
        return retVal
    }
}