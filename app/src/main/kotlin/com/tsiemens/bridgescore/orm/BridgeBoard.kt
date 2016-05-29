package com.tsiemens.bridgescore.orm

import com.orm.dsl.Table
import com.tsiemens.bridgescore.Doubled
import com.tsiemens.bridgescore.Seat
import com.tsiemens.bridgescore.Suit

@Table
open class BridgeBoard(var boardNo: Int = 0,
                  var suit: Suit = Suit.invalid,
                  var level: Int = 0,
                  var doubled: Doubled = Doubled.invalid,
                  var tricks: Int = 0,
                  var declarer: Seat = Seat.invalid,
                  var mySeat: Seat = Seat.invalid,
                  var honors: Boolean = false,
                  var sessionId: Long? = null) : OrmRecord() {
    var id: Long? = null
    override fun getid(): Long? = id
    override fun setid(v: Long?){ id = v }

    fun relativeTricks(): Int {
        return tricks - (6 + level)
    }

    override fun isValid(): Boolean {
        return boardNo > 0 && suit != Suit.invalid &&
                level > 0 && level <= 7 && doubled != Doubled.invalid &&
                tricks <= 13 && declarer != Seat.invalid && mySeat != Seat.invalid &&
                sessionId != null
    }

    override fun toString(): String {
        return String.format(
                "BridgeBoard(%d, %d %s %s (dclr: %s) - %d tricks made %s- played from %s )",
                boardNo, level, suit, doubled, declarer, tricks,
                if(honors) "plus honors " else "", mySeat)
    }
}
