package com.tsiemens.bridgescore

import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.orm.OrmRecord
import com.tsiemens.bridgescore.orm.OrmIntf
import java.util.*

class OrmMockTable<T: OrmRecord> {
    val entries = HashMap<Long, T>()
    var nextId = 1L

    fun get(id: Long): T? = entries.get(id)

    fun save(entry: T): Long {
        if(entry.getid() == null) {
            entry.setid(nextId)
            nextId++
        }
        entries.put(entry.getid()!!, entry)
        return entry.getid()!!
    }

    fun remove(id: Long): T? {
        return entries.remove(id)
    }
}

class OrmMockDb {
    companion object {
        val boardTable = OrmMockTable<BridgeBoard>()
        val sessTable = OrmMockTable<BridgeSession>()

        fun <T: OrmRecord> getTable(clazz: Class<T>): OrmMockTable<T> = when(clazz) {
            BridgeBoard::class.java -> OrmMockDb.boardTable as OrmMockTable<T>
            BridgeSession::class.java -> OrmMockDb.sessTable as OrmMockTable<T>
            else -> throw IllegalArgumentException()
        }
    }
}

class OrmMocksWrapper : OrmIntf {
    override fun <T: OrmRecord> findById(clazz: Class<T>, id: Long): T? {
        return OrmMockDb.getTable(clazz).get(id)
    }

    override fun <T: OrmRecord> find(clazz: Class<T>, query: String, vararg args: String): List<T> {
        return when (clazz) {
            BridgeBoard::class.java ->
                when (query) {
                    "session_id = ?" -> OrmMockDb.boardTable.entries.filter { v ->
                        v.value.sessionId == args.component1().toLong() }.values.toList() as List<T>
                    else -> throw UnsupportedOperationException()
                }
            else -> throw UnsupportedOperationException()
        }
    }

    override fun <T: OrmRecord> count(clazz: Class<T>, query: String, args: Array<String>): Long {
        TODO()
    }

    override fun save(obj: OrmRecord): Long {
        doAssert(obj.isValid())
        return when(obj.javaClass) {
            BridgeBoard::class.java -> OrmMockDb.boardTable.save(obj as BridgeBoard)
            BridgeSession::class.java -> OrmMockDb.sessTable.save(obj as BridgeSession)
            else -> throw IllegalArgumentException()
        }
    }

    override fun delete(obj: OrmRecord): Boolean {
        val table =  when(obj.javaClass) {
            BridgeBoard::class.java -> OrmMockDb.boardTable
            BridgeSession::class.java -> OrmMockDb.sessTable
            else -> throw IllegalArgumentException()
        }
        if(table.get(obj.getid()!!) == null) {
            return false
        }
        table.remove(obj.getid()!!)
        return true
    }

    override fun deleteSessionAndBoards(session: BridgeSession): Boolean {
        TODO()
    }


}