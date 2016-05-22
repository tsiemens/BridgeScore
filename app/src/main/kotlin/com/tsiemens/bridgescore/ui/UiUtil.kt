package com.tsiemens.bridgescore.ui

import android.widget.RadioButton
import android.widget.RadioGroup
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.Seat
import com.tsiemens.bridgescore.Suit

class SeatSelectionHelper(val group: RadioGroup,
                          val northId: Int,
                          val eastId: Int,
                          val southId: Int,
                          val westId: Int ) {

    fun getSelectedSeat(): Seat {
        when(group.checkedRadioButtonId) {
            -1 -> return Seat.invalid
            northId -> return Seat.north
            eastId -> return Seat.east
            southId -> return Seat.south
            westId -> return Seat.west
            else -> throw IllegalStateException("Unrecognized Id " + group.checkedRadioButtonId)
        }
    }

    fun setSelectedSeat(seat: Seat) {
        val rbId = when(seat) {
            Seat.invalid -> null
            Seat.north -> northId
            Seat.east -> eastId
            Seat.south -> southId
            Seat.west -> westId
        }

        if(rbId == null) {
            group.clearCheck()
        } else {
            group.check(rbId)
        }
    }
}

fun suitImageResId(suit: Suit): Int {
    when(suit) {
        Suit.noTrumps -> return R.drawable.ic_no_trumps
        Suit.spades -> return R.drawable.ic_spades_white
        Suit.hearts -> return R.drawable.ic_hearts
        Suit.diamonds -> return R.drawable.ic_diamonds
        Suit.clubs -> return R.drawable.ic_clubs_white
        else -> throw IllegalArgumentException("Invalid suit")
    }
}