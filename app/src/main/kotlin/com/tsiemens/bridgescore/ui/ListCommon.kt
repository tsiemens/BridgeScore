package com.tsiemens.bridgescore.ui

import android.support.v7.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.tsiemens.bridgescore.Doubled
import com.tsiemens.bridgescore.R
import com.tsiemens.bridgescore.duplicateBoardScore
import com.tsiemens.bridgescore.duplicateContractVulnerability
import com.tsiemens.bridgescore.orm.BridgeBoard
import com.tsiemens.bridgescore.orm.OrmRecord


class CircleCheckViewHolder<T : OrmRecord>(val adapter: CircleCheckListAdapter<T>,
                                           itemView: View?) :
        RecyclerView.ViewHolder(itemView), View.OnClickListener {

    override fun onClick(v: View?) {
        if(v!!.id == R.id.rl_circle_container) {
            adapter.toggleCircleSelectorChecked(itemView, adapterPosition)
            adapter.onItemSelectorClick!!(itemView, adapterPosition)
        } else {
            adapter.onItemClick!!(itemView, adapterPosition)
        }
    }
}

fun getTextView(holder: RecyclerView.ViewHolder?, viewId: Int): TextView {
    return (holder!!.itemView.findViewById(viewId) as TextView)
}

abstract class ListAdapter<T, VH: RecyclerView.ViewHolder>(val list: List<T>) :
        RecyclerView.Adapter<VH>() {

    override fun getItemCount(): Int = list.size
}

abstract class CircleCheckListAdapter<T : OrmRecord>(
        list: List<T>, val selections: Set<Long>,
        val itemLayoutResId: Int) :
        ListAdapter<T, CircleCheckViewHolder<T>>(list) {

    var onItemClick: ((v: View?, index: Int) -> Unit)? = null
    var onItemSelectorClick: ((v: View?, index: Int) -> Unit)? = null

    var circleDataViewId: Int? = null

    override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): CircleCheckViewHolder<T>? {
        val view = LayoutInflater.from(parent!!.context).inflate(itemLayoutResId, null)
        return CircleCheckViewHolder(this, view)
    }

    fun onBindViewHolderCommon(holder: CircleCheckViewHolder<T>, item: T) {
        setCircleSelectorChecked(holder.itemView, selections.contains(item.getid()))

        holder.itemView.findViewById(R.id.rl_clickable_item_bg).setOnClickListener(holder)
        holder.itemView.findViewById(R.id.rl_circle_container).setOnClickListener(holder)
    }

    fun toggleCircleSelectorChecked(container: View, itemIdx: Int) {
        setCircleSelectorChecked(container, !selections.contains(list[itemIdx].getid()))
    }

    fun setCircleSelectorChecked(container: View, selected: Boolean) {
        val imgView = (container.findViewById(R.id.iv_select_circle) as ImageView)
        val numView: View? = if(circleDataViewId != null)
            container.findViewById(circleDataViewId!!) else null
        if (selected) {
            imgView.setImageResource(R.drawable.circle_selected)
            if(numView != null) {
                numView.visibility = View.INVISIBLE
            }
        } else {
            imgView.setImageResource(R.drawable.circle_unselected)
            if(numView != null) {
                numView.visibility = View.VISIBLE
            }
        }
    }
}

fun bindBoardContractViewHolder(holder: RecyclerView.ViewHolder, board: BridgeBoard,
                                madeText: String, pointsFmt: String = "%s") {
    (holder.itemView.findViewById(R.id.iv_suit) as ImageView).setImageResource(
            suitImageResId(board.suit))
    getTextView(holder, R.id.tv_level).text = board.level.toString()

    val relTricks = board.relativeTricks()
    getTextView(holder, R.id.tv_tricks).text = when {
        relTricks > 0 -> "+" + relTricks.toString()
        relTricks < 0 -> relTricks.toString()
        else -> madeText
    }

    getTextView(holder, R.id.tv_vul).visibility =
            if(duplicateContractVulnerability(board)) View.VISIBLE else View.GONE

    getTextView(holder, R.id.tv_doubled).text = when(board.doubled) {
        Doubled.invalid -> throw IllegalStateException("Invalid doubled")
        Doubled.undoubled -> ""
        Doubled.doubled -> "X"
        Doubled.redoubled -> "XX"
    }
    getTextView(holder, R.id.tv_doubled).visibility = if(board.doubled == Doubled.undoubled)
        View.GONE else View.VISIBLE

    val score = duplicateBoardScore(board)
    val scoreTv = getTextView(holder, R.id.tv_score)
    scoreTv.text = String.format(pointsFmt, String.format("%s%d", if(score >= 0) "+" else "", score))
    // Ignore method deprecation. New version requires api 23
    val color = holder.itemView.context.resources!!
            .getColor(if(score >= 0) R.color.posGreen else R.color.negRed)
    scoreTv.setTextColor(color)
}
