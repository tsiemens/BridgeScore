package com.tsiemens.bridgescore

import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import java.util.*

class BoardEditActivity : AppCompatActivity() {

    companion object Consts {
        val SHOW_VUL_KEY = "show_vulnerable"
        val MY_SEAT_KEY = "my_seat"
    }

    private enum class MadeOrDown {
        invalid, made, down
    }

    var mySeatHelper: SeatSelectionHelper? = null
    var declarerSeatHelper: SeatSelectionHelper? = null

    var tricksList: ArrayList<Int> = ArrayList(13)
    var tricksSpinnerAdapter: ArrayAdapter<Int>? = null
    var tricksSpinner: Spinner? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_board_edit)

        val showVul = intent.getBooleanExtra(SHOW_VUL_KEY, true)
        findViewById(R.id.tv_vul)!! .visibility = if(showVul) View.VISIBLE else View.GONE

        val initMySeat = Seat.valueOf(intent.getStringExtra(MY_SEAT_KEY) ?: Seat.invalid.name)
        val mySeatRg = findViewById(R.id.rg_my_seat) as RadioGroup

        if(initMySeat != Seat.invalid) {
            mySeatRg.check(when (initMySeat) {
                Seat.invalid -> throw AssertionError()
                Seat.north -> R.id.rb_north
                Seat.east -> R.id.rb_east
                Seat.south -> R.id.rb_south
                Seat.west -> R.id.rb_west
            })
        }
        setMySeatControlsVisible(initMySeat == Seat.invalid)

        findViewById(R.id.tv_my_seat)!!.setOnClickListener { v -> setMySeatControlsVisible(true) }
        (findViewById(R.id.rg_my_seat) as RadioGroup).setOnCheckedChangeListener { radioGroup, i ->
            setMySeatControlsVisible(false)
        }

        mySeatHelper = SeatSelectionHelper(findViewById(R.id.rg_my_seat) as RadioGroup,
                R.id.rb_north, R.id.rb_east, R.id.rb_south, R.id.rb_west)
        declarerSeatHelper = SeatSelectionHelper(findViewById(R.id.rg_declarer) as RadioGroup,
                R.id.rb_north2, R.id.rb_east2, R.id.rb_south2, R.id.rb_west2)

        tricksSpinner = findViewById(R.id.spinner_tricks) as Spinner
        tricksSpinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
                                            tricksList)
        tricksSpinnerAdapter!!.setDropDownViewResource(R.layout.simple_spinner_item)

        tricksSpinner!!.adapter = tricksSpinnerAdapter
        updateTricksSpinner()

        (findViewById(R.id.rg_level) as RadioGroup).setOnCheckedChangeListener { radioGroup, i ->
            updateTricksSpinner()
        }
        (findViewById(R.id.rg_made) as RadioGroup).setOnCheckedChangeListener { radioGroup, i ->
            updateTricksSpinner()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater;
        inflater.inflate(R.menu.board_edit_menu, menu);
        return true;
    }

    override fun onOptionsItemSelected(item: MenuItem?): Boolean {
        when(item!!.itemId) {
            R.id.save -> saveAndQuit()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun setMySeatControlsVisible(vis: Boolean) {
        val mySeatTv = findViewById(R.id.tv_my_seat) as TextView
        val mySeatRg = findViewById(R.id.rg_my_seat) as RadioGroup

        if(vis) {
            mySeatTv.visibility = View.INVISIBLE
            mySeatRg.visibility = View.VISIBLE
        } else {
            val selectedSeat = getMySeat()
            mySeatTv.text = "My Seat: " + selectedSeat.name
            mySeatTv.visibility = View.VISIBLE
            mySeatRg.visibility = View.INVISIBLE
        }
    }

    private fun onMySeatLabelsClicked() {
        setMySeatControlsVisible(true)
    }

    private fun getMySeat() = mySeatHelper!!.getSelectedSeat()

    private fun getContractLevel(): Int? {
        val levelRadioGroup = findViewById(R.id.rg_level) as RadioGroup
        when(levelRadioGroup.checkedRadioButtonId) {
            R.id.rb_level1 -> return 1
            R.id.rb_level2 -> return 2
            R.id.rb_level3 -> return 3
            R.id.rb_level4 -> return 4
            R.id.rb_level5 -> return 5
            R.id.rb_level6 -> return 6
            R.id.rb_level7 -> return 7
            else -> return null
        }
    }

    private fun getSuit(): Suit {
        val rg = findViewById(R.id.rg_suit) as RadioGroup
        when(rg.checkedRadioButtonId) {
            R.id.rb_nt -> return Suit.noTrumps
            R.id.rb_spades -> return Suit.spades
            R.id.rb_hearts -> return Suit.hearts
            R.id.rb_diamonds -> return Suit.diamonds
            R.id.rb_clubs -> return Suit.diamonds
            else -> return Suit.invalid
        }
    }

    private fun getDoubled(): Doubled {
        val rg = findViewById(R.id.rg_doubled) as RadioGroup
        when(rg.checkedRadioButtonId) {
            R.id.rb_not_doubled -> return Doubled.undoubled
            R.id.rb_doubled -> return Doubled.doubled
            R.id.rb_redoubled -> return Doubled.redoubled
            else -> return Doubled.invalid
        }
    }

    private fun getDeclarerSeat() = declarerSeatHelper!!.getSelectedSeat()

    private fun getMadeOrDown(): MadeOrDown {
        val rg = findViewById(R.id.rg_made) as RadioGroup
        when(rg.checkedRadioButtonId) {
            R.id.rb_made -> return MadeOrDown.made
            R.id.rb_down -> return MadeOrDown.down
            else -> return MadeOrDown.invalid
        }
    }

    private fun getTricks(): Int? {
        val relativeTricks = tricksSpinner!!.selectedItem as? Int
        if(relativeTricks == null) return null
        doAssert(relativeTricks != 0)

        if(relativeTricks > 0) {
            return relativeTricks + 6
        } else {
            val level = getContractLevel()
            if(level == null) return null
            return level + 6 + relativeTricks
        }
    }

    fun updateTricksSpinner() {
        val level = getContractLevel()
        val madeOrDown = getMadeOrDown()

        tricksList.clear()

        if( level != null && madeOrDown != MadeOrDown.invalid ) {
            if(madeOrDown == MadeOrDown.down) {
                for(i in -1 downTo -6 - level) tricksList.add(i)
            } else {
                for(i in 1 .. 7) tricksList.add(i)
            }
        }

        tricksSpinnerAdapter!!.notifyDataSetChanged()
    }

    fun warningToast(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }

    fun saveAndQuit() {
        val mySeat = getMySeat()
        if(mySeat == Seat.invalid) {
            warningToast("My seat")
            return
        }
        val level = getContractLevel()
        if(level == null) {
            warningToast("Level")
            return
        }
        val suit = getSuit()
        if(suit == Suit.invalid) {
            warningToast("Suit")
            return
        }
        val x = getDoubled()
        doAssert(x != Doubled.invalid)
        val decl = getDeclarerSeat()
        if(decl == Seat.invalid) {
            warningToast("Declarer seat")
            return
        }
        val tricks = getTricks()
        if(tricks == null) {
            warningToast("Tricks")
            return
        }

        finish()
    }
}
