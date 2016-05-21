package com.tsiemens.bridgescore

import com.orm.SugarRecord
import java.util.*


class BridgeSession(var groupName: String = "",
                    var mySeatDefault: Seat = Seat.invalid,
                    var boardsPerRound: Int = 1,
                    var timestamp: Long = 0,
                    var type: ContractBridgeType = ContractBridgeType.invalid) : SugarRecord() {

    fun boards(): List<BridgeBoard> {
        return SugarRecord.find(BridgeBoard::class.java, "session = ?", this.id.toString())
    }

    fun boardCount(): Long {
        val args = Array<String>( 1, { i -> id.toString() } )
        return SugarRecord.count<BridgeBoard>(BridgeBoard::class.java, "session = ?", args)
    }
}