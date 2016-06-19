package com.tsiemens.bridgescore.api

import android.util.Log
import com.tsiemens.bridgescore.Doubled
import com.tsiemens.bridgescore.Seat
import com.tsiemens.bridgescore.Suit
import com.tsiemens.bridgescore.funcTag
import com.tsiemens.bridgescore.orm.BridgeBoard
import org.json.JSONException
import org.json.JSONObject

enum class ApiSuit {
    noTrumps,
    spades,
    hearts,
    diamonds,
    clubs
}

enum class ApiDirection {
    north,
    south,
    east,
    west
}

enum class ApiDoubled {
    undoubled,
    doubled,
    redoubled
}

class ApiSession(val id: Long, val group: String, val timestamp: Long)

fun <T> getFromJson(jsonStr: String, getter: (json: JSONObject) -> T ): T? {
    try {
        return getter(JSONObject(jsonStr))
    } catch(e: JSONException) {
        Log.e(funcTag(), "Failed to parse json", e)
        return null
    }
}

fun sessionFromJson(json: JSONObject): ApiSession {
    try {
        return ApiSession(
                id = json.getLong("Id"),
                group = json.getString("Group"),
                timestamp = json.getLong("Timestamp")
        )
    } catch(e: KotlinNullPointerException) {
        throw JSONException(e.toString())
    }
}

/** Throws JSONException
 * */
fun boardFromJson(json: JSONObject): BridgeBoard {
    try {
        val board = BridgeBoard(
                boardNumber = json.getInt("BoardNumber"),
                suit = Suit.valueOf(ApiSuit.valueOf(json.getString("Suit")).name),
                level = json.getInt("Level"),
                doubled = Doubled.valueOf(ApiDoubled.valueOf(json.getString("Doubled")).name),
                tricks = json.getInt("Tricks"),
                declarer = Seat.valueOf(ApiDirection.valueOf(json.getString("Declarer")).name),
                mySeat = Seat.valueOf(ApiDirection.valueOf(json.getString("PublisherSeat")).name)
        )
        board.boardSetId = 0 // Just to pass isValid
        if(!board.isValid()) {
            throw JSONException("Invalid board values")
        }
        board.boardSetId = null
        return board
    } catch(e: IllegalArgumentException) {
      throw JSONException(e.toString())
    }
}
