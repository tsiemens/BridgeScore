package com.tsiemens.bridgescore.ui

import android.os.Bundle
import android.support.design.widget.TabLayout
import android.support.v4.app.Fragment
import android.support.v4.app.FragmentManager
import android.support.v4.app.FragmentPagerAdapter
import android.support.v4.view.ViewPager
import com.tsiemens.bridgescore.*
import java.util.*

class RubberBoardListActivity : BoardListActivity() {
    override fun contentLayoutId() = R.layout.activity_rubber_board_list

    var fragPager: ViewPager? = null
    var pagerAdapter: ViewPagerAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fragPager = findViewById(R.id.view_pager) as ViewPager
        pagerAdapter = ViewPagerAdapter(supportFragmentManager)
        // TODO strings.xml
        pagerAdapter!!.addFrag(BoardListFragment(), "Boards")
        pagerAdapter!!.addFrag(RubberScoreboardFragment(), "Scoreboard")
        fragPager!!.adapter = pagerAdapter!!

        val tabs = findViewById(R.id.tabs) as TabLayout
        tabs.setupWithViewPager(fragPager!!)
    }

    override fun onResume() {
        super.onResume()
        updateBoardList()
    }

    override fun updateAllViews() {
        updateBoardList()
    }

    fun getCurrentFragment(): BaseBoardListFragment {
        return pagerAdapter!!.fragments[fragPager!!.currentItem]
    }

    fun updateBoardList() {
        boardList.clear()
        boardList.addAll(nonDeletedBoards())
        sortBoardList()
        val frag = getCurrentFragment()
        // If frag is not resumed, this will happen automatically when it does
        if(frag.isResumed) {
            frag.updateBoardsView()
        }
    }

    inner class ViewPagerAdapter(mgr: FragmentManager) : FragmentPagerAdapter(mgr) {
        val fragments = ArrayList<BaseBoardListFragment>();
        val fragmentTitles = ArrayList<String>();

        override fun getItem(position: Int): Fragment? {
            return fragments[position]
        }

        override fun getCount(): Int {
            return fragments.size
        }

       fun addFrag(frag: BaseBoardListFragment, title: String) {
           fragments.add(frag)
           fragmentTitles.add(title)
       }

        @Override
        override fun getPageTitle(position: Int): CharSequence {
            return fragmentTitles[position];
        }
    }

    /**
     * Handles deletions of boards from fragments to notify that the boardsList has been modified
     * */
    override fun notifyBoardsListChanged() {
        getCurrentFragment().updateBoardsView()
    }

    /**
     * Get the expected next board number to be created.
     * In rubber, we can assume it is just the last board + 1
     */
    override fun predictNextBoardNo(): Int? {
        val lastBoard = lastBoardNumber()
        if(lastBoard != null) {
            return lastBoard + 1
        } else {
            return 1
        }
    }
}
