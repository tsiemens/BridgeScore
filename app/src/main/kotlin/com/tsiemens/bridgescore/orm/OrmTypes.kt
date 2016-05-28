package com.tsiemens.bridgescore.orm

abstract class OrmRecord {
    var id: Long? = null

    abstract fun isValid(): Boolean
}

interface OrmIntf {
    fun <T: OrmRecord> findById(clazz: Class<T>, id: Long): T?
    fun <T: OrmRecord> find(clazz: Class<T>, query: String, vararg args: String): List<T>
    fun <T: OrmRecord> count(clazz: Class<T>, query: String, args: Array<String>): Long

    fun save(obj: OrmRecord): Long
    fun delete(obj: OrmRecord): Boolean

    fun deleteSessionAndBoards(session: BridgeSession): Boolean
}

