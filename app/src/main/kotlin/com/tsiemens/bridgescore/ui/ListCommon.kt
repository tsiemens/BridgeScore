package com.tsiemens.bridgescore.ui

import android.support.v7.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.tsiemens.bridgescore.R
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

abstract class CircleCheckListAdapter<T : OrmRecord>(
        val list: List<T>, val selections: Set<Long>,
        val itemLayoutResId: Int) :
        RecyclerView.Adapter<CircleCheckViewHolder<T>>() {

    var onItemClick: ((v: View?, index: Int) -> Unit)? = null
    var onItemSelectorClick: ((v: View?, index: Int) -> Unit)? = null

    var circleDataViewId: Int? = null

    override fun getItemCount(): Int {
        return list.size
    }

    override fun onCreateViewHolder(parent: ViewGroup?, viewType: Int): CircleCheckViewHolder<T>? {
        val view = LayoutInflater.from(parent!!.context).inflate(itemLayoutResId, null)
        return CircleCheckViewHolder(this, view)
    }

    fun getTextView(holder: CircleCheckViewHolder<T>?, viewId: Int): TextView {
        return (holder!!.itemView.findViewById(viewId) as TextView)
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
