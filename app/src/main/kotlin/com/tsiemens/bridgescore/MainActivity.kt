package com.tsiemens.bridgescore

import android.content.Intent
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.Button
import com.orm.SugarContext
import com.orm.SugarRecord

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main);

        SugarContext.init(this)

        val btn: Button = findViewById(R.id.button_test) as Button
        btn.setOnClickListener({ view -> startBoardEditor() })
    }

    override fun onResume() {
        super.onResume()
        startBoardEditor()
    }

    fun startBoardEditor() {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, false)
        startActivity(intent)
    }

    fun testDb() {
        val board = BridgeBoard()
        board.save()

        val board2: BridgeBoard? = SugarRecord.findById(BridgeBoard::class.java, board.id)
        Log.d("Foo", "Blarg " + board2.toString() )
    }

}
