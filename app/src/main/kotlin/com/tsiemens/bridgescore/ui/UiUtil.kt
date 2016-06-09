package com.tsiemens.bridgescore.ui

import android.content.Context
import android.widget.RadioGroup
import com.tsiemens.bridgescore.orm.BridgeSession
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.Seat
import com.tsiemens.bridgescore.Suit
import java.text.SimpleDateFormat
import java.util.*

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

fun format(context: Context, strResId: Int, vararg args: Any?): String {
    return context.getString(strResId).format(*args)
}

fun sessionDateString(ctx: Context, session: BridgeSession): String {
    val cal = Calendar.getInstance()
    cal.timeInMillis = session.timestamp
    val tz = cal.timeZone

    val dateFmt = SimpleDateFormat.getDateInstance()
    dateFmt.timeZone = tz

    val timeOfDayRes: Int?
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    if(hour <= 11) {
        timeOfDayRes = R.string.time_morning
    } else if(hour <= 17) {
        timeOfDayRes = R.string.time_afternoon
    } else {
        timeOfDayRes = R.string.time_evening
    }

    return ctx.getString(timeOfDayRes) + ", " + dateFmt.format(cal.time)
}

fun prettyRoundedFloat(n: Float): String {
    if((n * 10).toLong() == n.toLong() * 10) {
        return String.format("%d", n.toInt())
    } else {
        return String.format("%.1f", n)
    }
}
