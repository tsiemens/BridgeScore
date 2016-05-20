package com.tsiemens.bridgescore

fun duplicateBoardVulnerability(boardNo: Int): Vulnerability {
    return when((boardNo - 1) % 16) {
        0, 7, 10, 13 -> Vulnerability.none
        1, 4, 11, 14 -> Vulnerability.ns
        2, 5, 8, 15 -> Vulnerability.ew
        3, 6, 9, 12 -> Vulnerability.both
        else -> throw AssertionError(boardNo.toString())
    }
}
