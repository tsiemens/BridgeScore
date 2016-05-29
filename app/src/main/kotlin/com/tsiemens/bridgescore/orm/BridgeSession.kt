package com.tsiemens.bridgescore.orm

import com.orm.dsl.Table
import com.tsiemens.bridgescore.ContractBridgeType
import com.tsiemens.bridgescore.Seat

@Table
open class BridgeSession(var groupName: String = "",
                    var mySeatDefault: Seat = Seat.invalid,
                    var boardsPerRound: Int = 1,
                    var timestamp: Long = 0,
                    var type: ContractBridgeType = ContractBridgeType.invalid) : OrmRecord() {
    var id: Long? = null
    override fun getid(): Long? = id
    override fun setid(v: Long?){ id = v }

    companion object {
        fun boardByNumber(sessionId: Long, boardNo: Int): BridgeBoard? {
            val boardList = Orm.find<BridgeBoard>(BridgeBoard::class.java,
                    "session_id = ? AND board_no = ?", sessionId.toString(), boardNo.toString())

            return if(boardList.size > 0) boardList[0] else null
        }
    }

    fun boards(): List<BridgeBoard> {
        return Orm.find(BridgeBoard::class.java, "session_id = ?", this.id.toString())
    }

    fun boardCount(): Long {
        val args = Array<String>( 1, { i -> id.toString() } )
        return Orm.count<BridgeBoard>(BridgeBoard::class.java, "session_id = ?", args)
    }

    fun boardByNumber(boardNo: Int): BridgeBoard? {
        return boardByNumber(id!!, boardNo)
    }

    override fun isValid(): Boolean {
        return mySeatDefault != Seat.invalid && boardsPerRound > 0 &&
                type != ContractBridgeType.invalid
    }
}