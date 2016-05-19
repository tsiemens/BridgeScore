package com.tsiemens.bridgescore

import com.orm.SugarRecord

enum class Suit {
    invalid,
    clubs,
    diamonds,
    hearts,
    spades,
    noTrumps
}

enum class Doubled {
    invalid,
    undoubled,
    doubled,
    redoubled
}

enum class Seat {
    invalid,
    north,
    east,
    south,
    west;

    fun clockwiseDistFrom(seat: Seat): Int {
        doAssert(seat != invalid)
        return ( (seat.ordinal - north.ordinal) - (ordinal - north.ordinal) ) % 4
    }
}

class BridgeBoard(var boardNo: Int = 0,
                  var suit: Suit = Suit.invalid,
                  var level: Int = 0,
                  var doubled: Doubled = Doubled.invalid,
                  var tricks: Int = 0,
                  var declarer: Seat = Seat.invalid,
                  var mySeat: Seat = Seat.invalid,
                  var honors: Boolean = false) : SugarRecord() {

    fun relativeTricks(): Int {
        return tricks - (6 + level)
    }

    fun validate(): Boolean {
        return boardNo > 0 && suit != Suit.invalid &&
                level > 0 && level <= 7 && doubled != Doubled.invalid &&
                tricks <= 13 && declarer != Seat.invalid && mySeat != Seat.invalid
    }

    override fun save(): Long {
        doAssert( validate() )
        return super.save()
    }

    override fun toString(): String {
        return String.format(
                "BridgeBoard(%d, %d %s %s (dclr: %s) - %d tricks made %s- played from %s )",
                boardNo, level, suit, doubled, declarer, tricks,
                if(honors) "plus honors " else "", mySeat)
    }
}
