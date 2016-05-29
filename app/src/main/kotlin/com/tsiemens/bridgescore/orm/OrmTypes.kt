package com.tsiemens.bridgescore.orm

abstract class OrmRecord {
    // Awkward naming to avoid conflicts, because the id has to be declared in the child class
    // else SugarOrm gets confused
    // This is really only used when we are trying to abstract using OrmRecord
    abstract fun getid(): Long?
    abstract fun setid(v: Long?)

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

