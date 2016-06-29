package com.tsiemens.bridgescore

enum class ContractBridgeType {
    invalid,
    duplicate,
    rubber
}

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
        return ( (seat.ordinal - north.ordinal) + 4 - (ordinal - north.ordinal) ) % 4
    }
}

enum class Direction {
    ns,
    ew
}

enum class Vulnerability {
    none,
    ns,
    ew,
    both
}

enum class Honors(val strRes: Int) {
    none(R.string.honors_none),
    all(R.string.honors_all),
    partial(R.string.honors_part),
    allDef(R.string.honors_all_def),
    partialDef(R.string.honors_part_def)
}