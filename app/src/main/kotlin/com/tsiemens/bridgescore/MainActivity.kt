package com.tsiemens.bridgescore

import android.app.AlertDialog
import android.app.Dialog
import android.app.DialogFragment
import android.content.DialogInterface
import android.content.Intent
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.support.design.widget.FloatingActionButton
import android.support.v7.widget.Toolbar
import android.util.Log
import android.widget.Button
import com.orm.SugarContext
import com.orm.SugarRecord

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main);
        val toolbar = findViewById(R.id.toolbar) as Toolbar
        setSupportActionBar(toolbar)

        val fab = findViewById(R.id.fab) as FloatingActionButton
        fab.setOnClickListener { view ->
            NewSessionDialogFragment().show(fragmentManager, "new_session")

            //Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
            //        .setAction("Action", null).show()
        }

        SugarContext.init(this)

        val btn: Button = findViewById(R.id.button_test) as Button
        btn.setOnClickListener({ view -> startBoardEditor() })

        val btn2: Button = findViewById(R.id.button_list_test) as Button
        btn2.setOnClickListener({ view -> startListActivity() })

        // testDb()
       // startBoardEditor()
    }

    override fun onResume() {
        super.onResume()
        Log.d("Foo", this.getDatabasePath("bridge_score.db").absolutePath)
    }

    fun startBoardEditor() {
        val intent = Intent(this, BoardEditActivity::class.java)
        intent.putExtra(BoardEditActivity.SHOW_VUL_KEY, false)
        startActivity(intent)
    }

    fun startListActivity() {
        val intent = Intent(this, BoardListActivity::class.java)
        startActivity(intent)
    }

    fun testDb() {
        val board = BridgeBoard()
        board.boardNo = 1
        board.declarer = Seat.north
        board.doubled = Doubled.undoubled
        board.level = 1
        board.mySeat = Seat.south
        board.tricks = 4
        board.suit = Suit.spades
        board.save()

        val board2: BridgeBoard? = SugarRecord.findById(BridgeBoard::class.java, board.id)
        Log.d("Foo", "Blarg " + board2.toString() )
    }

    class NewSessionDialogFragment : DialogFragment() {
        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog? {
            val builder = AlertDialog.Builder(activity);
            builder.setMessage("foo")
                    .setPositiveButton("OK", { dialog, id -> })
                    .setNegativeButton("Nah", { dialog, id -> })
            return builder.create();
        }
    }

}
