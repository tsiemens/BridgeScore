package com.tsiemens.bridgescore

import com.orm.SugarRecord

enum class Suit( val order: Int ) {
    invalid(-1),
    clubs(0),
    diamonds(1),
    hearts(2),
    spades(3),
    noTrumps(4)
}

enum class Doubled( val i: Int ) {
    invalid(-1),
    undoubled(0),
    doubled(1),
    redoubled(2)
}

enum class Seat( val i: Int ) {
    invalid(-1),
    north(0),
    east(1),
    south(2),
    west(3)
}

class BridgeBoard(var boardNo: Int = 0,
                  var suit: Suit = Suit.invalid,
                  var level: Int = 0,
                  var doubled: Doubled = Doubled.invalid,
                  var tricks: Int = 0,
                  var declarer: Seat = Seat.invalid,
                  var mySeat: Seat = Seat.invalid) : SugarRecord() {

    fun validate(): Boolean {
        return boardNo > 0 && suit != Suit.invalid &&
                level > 0 && level <= 7 && doubled != Doubled.invalid &&
                tricks <= 13 && declarer != Seat.invalid && mySeat != Seat.invalid
    }

    override fun save(): Long {
        doAssert( validate() )
        return super.save()
    }
}
