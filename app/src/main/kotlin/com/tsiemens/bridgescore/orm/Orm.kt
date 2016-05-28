package com.tsiemens.bridgescore.orm

class Orm private constructor() {
    companion object {
        var ormIntf: OrmIntf = SugarOrmWrapper()

        fun <T: OrmRecord> findById(clazz: Class<T>, id: Long): T? {
            return ormIntf.findById(clazz, id)
        }

        fun <T: OrmRecord> find(clazz: Class<T>, query: String, vararg args: String): List<T> {
            return ormIntf.find(clazz, query, *args)
        }

        fun <T: OrmRecord> count(clazz: Class<T>, query: String, args: Array<String>): Long {
            return ormIntf.count(clazz, query, args)
        }

        fun save(obj: OrmRecord): Long = ormIntf.save(obj)

        fun delete(obj: BridgeBoard): Boolean = ormIntf.delete(obj)

        fun deleteSessionAndBoards(session: BridgeSession): Boolean =
                ormIntf.deleteSessionAndBoards(session)

    }
}


