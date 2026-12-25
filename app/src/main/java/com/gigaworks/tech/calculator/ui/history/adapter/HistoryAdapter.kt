package com.gigaworks.tech.calculator.ui.history.adapter

import android.text.TextUtils
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.View
import android.view.View.OnCreateContextMenuListener
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.HistoryAdItemBinding
import com.gigaworks.tech.calculator.databinding.HistoryItemBinding
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.ui.main.helper.applyDecimalSeparator
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.HISTORY_INLINE_AD_POSITION
import com.gigaworks.tech.calculator.util.visible
import com.google.android.gms.ads.AdView

class HistoryAdapter(
    private val historyList: List<HistoryAdapterItem>,
    private val decimalSeparator: DecimalSeparator,
    private val clickListener: OnHistoryClickListener,
    inlineAdView: AdView? = null,
    private val currentRow: HistoryAdapterItem? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var inlineAdView: AdView? = inlineAdView

    private val currentRowCount = if (currentRow == null) 0 else 1

    private val adPosition: Int
        get() = if (inlineAdView == null) NO_AD_POSITION
        else currentRowCount + minOf(HISTORY_INLINE_AD_POSITION, historyList.size)

    /**
     * Adds the ad row once the request has filled, so an unfilled 300x250 slot never
     * takes up space in the list.
     */
    fun showInlineAd(adView: AdView) {
        if (inlineAdView != null) {
            return
        }
        inlineAdView = adView
        notifyItemInserted(adPosition)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_AD) {
            AdViewHolder(HistoryAdItemBinding.inflate(inflater, parent, false))
        } else {
            HistoryViewHolder(HistoryItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is AdViewHolder -> inlineAdView?.let { holder.bind(it) }
            is HistoryViewHolder ->
                if (currentRow != null && position == 0) holder.bindCurrent(currentRow)
                else holder.bind(historyList[toHistoryIndex(position)])
        }
    }

    override fun getItemCount() =
        currentRowCount + historyList.size + if (adPosition == NO_AD_POSITION) 0 else 1

    override fun getItemViewType(position: Int) =
        if (position == adPosition) VIEW_TYPE_AD else VIEW_TYPE_HISTORY

    fun getHistory(position: Int): HistoryAdapterItem {
        return historyList[toHistoryIndex(position)]
    }

    private fun toHistoryIndex(position: Int): Int {
        val adCount = if (adPosition != NO_AD_POSITION && position > adPosition) 1 else 0
        return position - currentRowCount - adCount
    }

    interface OnHistoryClickListener {
        fun onHistoryClick(history: HistoryAdapterItem, row: HistoryItemBinding)

        fun onCurrentClick()
    }

    class AdViewHolder(private val binding: HistoryAdItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(adView: AdView) {
            // the AdView is owned by the activity and survives adapter rebuilds,
            // so it has to be detached from a recycled holder before being reattached
            (adView.parent as? ViewGroup)?.removeView(adView)
            binding.inlineAdContainer.removeAllViews()
            binding.inlineAdContainer.addView(adView)
        }
    }

    inner class HistoryViewHolder(val binding: HistoryItemBinding) :
        RecyclerView.ViewHolder(binding.root), OnCreateContextMenuListener {

        fun bind(history: HistoryAdapterItem) {
            bindRow(history)
            with(binding) {
                expression.maxLines = MAX_EXPRESSION_LINES
                result.ellipsize = TextUtils.TruncateAt.END
                card.setOnClickListener {
                    clickListener.onHistoryClick(history, this)
                }
                card.setOnCreateContextMenuListener(this@HistoryViewHolder)
            }
        }

        fun bindCurrent(current: HistoryAdapterItem) {
            bindRow(current)
            with(binding) {
                // the display shows the end of a long text, so that has to be in the row as well
                expression.maxLines = Int.MAX_VALUE
                result.ellipsize = TextUtils.TruncateAt.START
                card.setOnClickListener { clickListener.onCurrentClick() }
                // nothing in the menu applies to a calculation that is not saved yet
                card.setOnCreateContextMenuListener(null)
                card.isLongClickable = false
            }
        }

        private fun bindRow(history: HistoryAdapterItem) {
            with(binding) {
                date.visible(!history.isSameDayAbove)
                date.text = history.date
                expression.visible(history.expression.isNotEmpty())
                expression.text = applyDecimalSeparator(history.expression, decimalSeparator)
                result.text = applyDecimalSeparator(history.result, decimalSeparator)
                val resources = root.resources
                val outerRadius = resources.getDimension(R.dimen.list_group_radius)
                val innerRadius = resources.getDimension(R.dimen.list_row_radius)
                val topRadius = if (history.isSameDayAbove) innerRadius else outerRadius
                val bottomRadius = if (history.isSameDayBelow) innerRadius else outerRadius
                card.shapeAppearanceModel = card.shapeAppearanceModel.toBuilder()
                    .setTopLeftCornerSize(topRadius)
                    .setTopRightCornerSize(topRadius)
                    .setBottomLeftCornerSize(bottomRadius)
                    .setBottomRightCornerSize(bottomRadius)
                    .build()
            }
        }

        override fun onCreateContextMenu(
            menu: ContextMenu,
            v: View?,
            menuInfo: ContextMenu.ContextMenuInfo?
        ) {
            // Otherwise a finger that moves while the menu is open would scroll or close the history.
            itemView.parent?.requestDisallowInterceptTouchEvent(true)
            menu.add(this.bindingAdapterPosition, 103, 0, R.string.copy_result)
            menu.add(this.bindingAdapterPosition, 102, 1, R.string.share)
            menu.add(this.bindingAdapterPosition, 101, 2, R.string.delete)
        }

    }

    companion object {
        private const val NO_AD_POSITION = -1
        private const val MAX_EXPRESSION_LINES = 2
        private const val VIEW_TYPE_HISTORY = 0
        private const val VIEW_TYPE_AD = 1
    }

}
