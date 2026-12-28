package com.gigaworks.tech.calculator.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.RecyclerView
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.FragmentHistoryBinding
import com.gigaworks.tech.calculator.databinding.HistoryItemBinding
import com.gigaworks.tech.calculator.domain.HistoryAdapterItem
import com.gigaworks.tech.calculator.ui.base.BaseFragment
import com.gigaworks.tech.calculator.ui.history.adapter.HistoryAdapter
import com.gigaworks.tech.calculator.ui.history.viewmodel.HistoryList
import com.gigaworks.tech.calculator.ui.history.viewmodel.HistoryViewModel
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator
import com.gigaworks.tech.calculator.ui.view.SwipeDetector
import com.gigaworks.tech.calculator.util.ADS_DISABLED
import com.gigaworks.tech.calculator.util.ADS_ENABLED
import com.gigaworks.tech.calculator.util.AdPlacement
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.GoogleMobileAdsConsentManager
import com.gigaworks.tech.calculator.util.HISTORY_AD_ID
import com.gigaworks.tech.calculator.util.HISTORY_INLINE_AD_ID
import com.gigaworks.tech.calculator.util.INLINE_ADS_ENABLED
import com.gigaworks.tech.calculator.util.SEARCH_HISTORY
import com.gigaworks.tech.calculator.util.SHARE_EXPRESSION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.createInlineAdView
import com.gigaworks.tech.calculator.util.getClassName
import com.gigaworks.tech.calculator.util.logAdSource
import com.gigaworks.tech.calculator.util.logD
import com.gigaworks.tech.calculator.util.resolveAdPlacement
import com.gigaworks.tech.calculator.util.visible
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.AndroidEntryPoint

/**
 * The history, which lies above the calculator until [Host] slides both down.
 *
 * It lives as long as the calculator does, so its ads are only requested while it is open.
 */
@AndroidEntryPoint
class HistoryFragment : BaseFragment<FragmentHistoryBinding>() {

    interface Host : SwipeDetector.OnSwipeListener {
        fun onHistorySelected(expression: String)
        fun onCloseHistory()
    }

    var host: Host? = null

    private val viewModel by viewModels<HistoryViewModel>()
    private var bannerAdView: AdView? = null
    private var inlineAdView: AdView? = null
    private var isInlineAdLoaded = false
    private var isShown = false
    private var isOpen = false
    private var latestHistory: HistoryList? = null
    private var boundHistory: HistoryList? = null
    private var current: CurrentCalculation? = null
    private var boundCurrent: CurrentCalculation? = null
    private var currentRow: HistoryAdapterItem? = null
    private var pickedRow: HistoryItemBinding? = null

    private val isHistoryEmpty: Boolean
        get() = boundHistory?.rows?.isEmpty() == true

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        with(binding) {
            toolbar.inflateMenu(R.menu.history_menu)
            toolbar.setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.history_search -> startSearch()
                    R.id.history_search_clear -> search.text.clear()
                    R.id.history_trash -> confirmClearHistory()
                }
                true
            }
            toolbar.setNavigationOnClickListener { if (!endSearch()) host?.onCloseHistory() }
            search.setText(viewModel.query)
            search.doAfterTextChanged {
                if (viewModel.query != null) viewModel.query = it?.toString().orEmpty()
                updateToolbar()
            }
            search.setOnEditorActionListener { _, _, _ ->
                hideKeyboard()
                true
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_DRAGGING) hideKeyboard()
                }
            })
            root.scrollingView = rv
            host?.let { root.setOnSwipeListener(it) }
        }
        setupEdgeToEdge(
            topInsetsView = binding.appBar,
            bottomInsetsView = binding.root
        )
        // the window has usually dispatched its insets long before this view is added
        view.requestApplyInsets()
        updateToolbar()
        viewModel.historyList.observe(viewLifecycleOwner) {
            latestHistory = it
            // otherwise left for the next drag, to keep this work out of the "=" animation
            if (isShown) bindHistory()
        }
    }

    override fun onDestroyView() {
        removeAds()
        super.onDestroyView()
    }

    private fun startSearch() {
        viewModel.query = ""
        updateToolbar()
        binding.search.requestFocus()
        getKeyboard()?.show(WindowInsetsCompat.Type.ime())
        logEvent(SEARCH_HISTORY)
    }

    /** Returns false if there was no search to end. */
    fun endSearch(): Boolean {
        if (viewModel.query == null) return false
        hideKeyboard()
        viewModel.query = null
        binding.search.text.clear()
        updateToolbar()
        return true
    }

    fun hideKeyboard() {
        if (view == null || !binding.search.hasFocus()) return
        getKeyboard()?.hide(WindowInsetsCompat.Type.ime())
        binding.search.clearFocus()
    }

    private fun getKeyboard(): WindowInsetsControllerCompat? =
        activity?.window?.let { WindowCompat.getInsetsController(it, binding.search) }

    private fun updateToolbar() {
        val isSearching = viewModel.query != null
        with(binding) {
            toolbar.title = if (isSearching) null else getString(R.string.title_activity_history)
            search.visible(isSearching)
            toolbar.menu.findItem(R.id.history_search).isVisible = !isSearching && !isHistoryEmpty
            // next to a search, it would look like it only deletes what was found
            toolbar.menu.findItem(R.id.history_trash).isVisible = !isSearching
            toolbar.menu.findItem(R.id.history_search_clear).isVisible =
                isSearching && search.text.isNotEmpty()
            // otherwise the banner would sit right above the keyboard
            adViewContainer.visible(bannerAdView != null && !isSearching)
        }
    }

    val handle: View
        get() = binding.handle

    /**
     * The row that stands for what the display shows: the one that was picked, else the last one.
     * There is none while the display is empty or the list is scrolled away from its end.
     */
    fun findSharedRow(): SharedHistoryRow? {
        val rv = binding.rv
        pickedRow?.takeIf { it.root.parent === rv }?.let {
            return SharedHistoryRow(it.card, it.expression, it.result, isPicked = true)
        }
        if (boundHistory?.isSearch == true) return null
        val isAnswerShown = currentRow == null && !current?.expression.isNullOrBlank()
        if (currentRow == null && !isAnswerShown) return null
        val holder = rv.findViewHolderForLayoutPosition(0) as? HistoryAdapter.HistoryViewHolder
        val row = holder?.binding ?: return null
        if (row.root.parent !== rv) return null
        if (row.root.bottom > rv.height || row.root.top + row.card.top < 0) return null
        val isSingleText = isAnswerShown || currentRow?.expression?.isEmpty() == true
        return SharedHistoryRow(
            card = row.card,
            expression = if (isSingleText) row.result else row.expression,
            result = row.result.takeIf { !isSingleText },
            isPicked = false
        )
    }

    fun setCurrentCalculation(calculation: CurrentCalculation) {
        current = calculation
        if (isShown) bindHistory()
    }

    /** Called as soon as any part of the history is about to become visible. */
    fun onShown() {
        if (isShown) return
        isShown = true
        bindHistory()
        viewModel.refresh()
    }

    /** Called once the history covers the whole screen. */
    fun onOpened() {
        if (isOpen) return
        isOpen = true
        pickedRow = null
        logScreen("History", getClassName())
        enableAds()
    }

    /** Called once the history is completely out of sight. */
    fun onClosed() {
        isShown = false
        pickedRow = null
        endSearch()
        if (!isOpen) return
        isOpen = false
        logScreen("Calculator", requireActivity().getClassName())
        removeAds()
        binding.rv.scrollToPosition(0)
    }

    // Firebase only reports activities by itself.
    private fun logScreen(name: String, className: String) {
        logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param(FirebaseAnalytics.Param.SCREEN_NAME, name)
            param(FirebaseAnalytics.Param.SCREEN_CLASS, className)
        }
    }

    private fun enableAds() {
        val canRequestAds =
            GoogleMobileAdsConsentManager.getInstance(requireContext().applicationContext).canRequestAds

//        val allowDisablingAds = Firebase.remoteConfig["allow_disabling_ads"].asBoolean()
//        val localDisableAds = viewModel.getDisableAds()
//        logD("allowDisablingAds=$allowDisablingAds, localDisableAds=$localDisableAds")
//        if (allowDisablingAds && localDisableAds) {
//            logD("disabling ads due to user setting")
//            logEvent(ADS_DISABLED)
//            return
//        }

        //test ad unit id - pass "ca-app-pub-3940256099942544/6300978111" below to enable test ads
        when (val placement = resolveAdPlacement(HISTORY_INLINE_AD_ID, HISTORY_AD_ID)) {
            is AdPlacement.Inline -> if (canRequestAds) showInlineAd(placement.adUnitId)
            is AdPlacement.BottomBanner -> if (canRequestAds) showBottomBannerAd(placement.adUnitId)
            is AdPlacement.None -> {
                logD("no ad shown: ${placement.reason}")
                logEvent(ADS_DISABLED) {
                    param("reason", placement.reason)
                }
            }
        }
    }

    private fun showBottomBannerAd(adUnitId: String) {
        val adRequest = AdRequest.Builder().build()
        val adView = AdView(requireContext())
        bannerAdView = adView
        adView.setAdSize(AdSize.BANNER)
        adView.adUnitId = adUnitId
        binding.adViewContainer.addView(adView)
        updateToolbar()
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                adView.responseInfo.logAdSource(getClassName())
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                logD("ad failed to load: ${error.message}")
                error.responseInfo.logAdSource(getClassName())
            }
        }
        adView.loadAd(adRequest)
        logEvent(ADS_ENABLED)
    }

    private fun showInlineAd(adUnitId: String) {
        inlineAdView = createInlineAdView(requireContext(), adUnitId, getClassName()) { adView ->
            isInlineAdLoaded = true
            attachInlineAd(adView)
        }
        logEvent(INLINE_ADS_ENABLED)
    }

    /**
     * Routes the loaded inline ad to wherever it currently belongs: a real row in the
     * history list, or the empty-state view when there is no history to scroll through.
     * Called both when the ad finishes loading and whenever the list flips between empty
     * and non-empty (e.g. the user clears history while this screen is open), since either
     * event can happen first.
     */
    private fun attachInlineAd(adView: AdView) {
        // what was found is better off without an ad in between
        if (boundHistory?.isSearch == true) return
        if (isHistoryEmpty) {
            (adView.parent as? ViewGroup)?.removeView(adView)
            binding.noHistoryAdContainer.removeAllViews()
            binding.noHistoryAdContainer.addView(adView)
            binding.noHistoryAdContainer.visible(true)
        } else {
            // posted so the row is never inserted while the RecyclerView is laying out
            binding.rv.post {
                if (inlineAdView !== adView) return@post
                (binding.rv.adapter as? HistoryAdapter)?.showInlineAd(adView)
            }
        }
    }

    private fun removeAds() {
        bannerAdView?.destroy()
        bannerAdView = null
        binding.adViewContainer.removeAllViews()
        binding.adViewContainer.visible(false)

        inlineAdView?.destroy()
        inlineAdView = null
        binding.noHistoryAdContainer.removeAllViews()
        binding.noHistoryAdContainer.visible(false)
        if (isInlineAdLoaded) {
            isInlineAdLoaded = false
            // the adapter still has the row of the destroyed ad
            binding.rv.adapter = null
            boundHistory = null
        }
    }

    private fun bindHistory() {
        val history = latestHistory ?: return
        if (history == boundHistory && current == boundCurrent) return
        val isNewSearch = history.query != boundHistory?.query
        boundHistory = history
        boundCurrent = current
        currentRow = current
            ?.takeUnless { history.isSearch || isAnswerOf(it, history.rows.firstOrNull()) }
            ?.let { toCurrentRow(it, getString(R.string.current_calculation)) }
        binding.noHistory.visible(isHistoryEmpty)
        binding.noHistoryIcon.setImageResource(
            if (history.isSearch) R.drawable.search else R.drawable.history
        )
        binding.noHistoryTitle.setText(
            if (history.isSearch) R.string.no_search_results else R.string.no_history
        )
        binding.noHistoryDescription.setText(
            if (history.isSearch) R.string.no_search_results_desc else R.string.no_history_desc
        )
        if (history.isSearch) binding.noHistoryAdContainer.visible(false)
        binding.noHistory.updatePadding(
            bottom = if (currentRow == null) 0
            else resources.getDimensionPixelSize(R.dimen.current_row_space)
        )
        binding.rv.visible(!isHistoryEmpty || currentRow != null)
        // swapped instead of set so that the row views are reused
        binding.rv.swapAdapter(
            HistoryAdapter(
                history.rows,
                history.numberStyle,
                object : HistoryAdapter.OnHistoryClickListener {
                    override fun onHistoryClick(
                        history: HistoryAdapterItem,
                        row: HistoryItemBinding
                    ) {
                        pickedRow = row
                        host?.onHistorySelected(removeNumberSeparator(history.expression))
                    }

                    override fun onCurrentClick() {
                        host?.onCloseHistory()
                    }
                },
                // an empty history shows the ad below its message instead
                inlineAdView.takeIf { isInlineAdLoaded && !isHistoryEmpty && !history.isSearch },
                currentRow
            ),
            true
        )
        inlineAdView.takeIf { isInlineAdLoaded }?.let { attachInlineAd(it) }
        if (isNewSearch) binding.rv.scrollToPosition(0)
        updateToolbar()
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            101 -> {
                val position = item.groupId
                val history = (binding.rv.adapter as HistoryAdapter).getHistory(position)
                viewModel.deleteHistory(history.expression)
                true
            }

            102 -> {
                val position = item.groupId
                val history = (binding.rv.adapter as HistoryAdapter).getHistory(position)
                val sharedEquation = viewModel.getNumberStyle()
                    .toDisplayed("${history.expression} = ${history.result}")
                logEvent(SHARE_EXPRESSION)
                startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Calculator Plus Expression")
                            putExtra(Intent.EXTRA_TEXT, sharedEquation)
                        },
                        getString(R.string.choose)
                    )
                )
                true
            }

            103 -> {
                val history = (binding.rv.adapter as HistoryAdapter).getHistory(item.groupId)
                requireContext().copyCalculation(history.result, viewModel.getNumberStyle())
                logEvent(COPY_CALCULATION)
                true
            }

            else -> super.onContextItemSelected(item)
        }
    }

    private fun confirmClearHistory() {
        if (isHistoryEmpty) return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.clear_history)
            .setMessage(R.string.clear_history_desc)
            .setPositiveButton(R.string.clear) { _, _ -> viewModel.clearHistory() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentHistoryBinding.inflate(inflater, container, false)
}
