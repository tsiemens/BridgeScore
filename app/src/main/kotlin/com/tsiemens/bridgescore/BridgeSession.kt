package com.tsiemens.bridgescore

import com.orm.SugarRecord
import java.util.*


class BridgeSession(var groupName: String = "",
                    var mySeatDefault: Seat = Seat.invalid,
                    var boardsPerRound: Int = 1,
                    var date: Date,
                    var type: ContractBridgeType) : SugarRecord() {

   fun boards(): List<BridgeBoard> {
       return SugarRecord.find(BridgeBoard::class.java, "session = ?", this.id.toString())
   }
}