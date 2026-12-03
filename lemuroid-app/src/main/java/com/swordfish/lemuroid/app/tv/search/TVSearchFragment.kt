package com.swordfish.lemuroid.app.tv.search

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.leanback.app.SearchSupportFragment
import androidx.leanback.paging.PagingDataAdapter
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.ObjectAdapter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.paging.LoadState
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.tv.details.TVGameDetailsFragment
import com.swordfish.lemuroid.app.tv.shared.GamePresenter
import com.swordfish.lemuroid.common.coroutines.launchOnState
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import dagger.android.support.AndroidSupportInjection
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

@OptIn(FlowPreview::class)
class TVSearchFragment : SearchSupportFragment(), SearchSupportFragment.SearchResultProvider {
    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var gameInteractor: GameInteractor

    private val searchDebounce = MutableStateFlow("")

    private lateinit var rowsAdapter: ArrayObjectAdapter
    private lateinit var searchViewModel: TVSearchViewModel
    private lateinit var noResultsView: TextView

    override fun onAttach(context: Context) {
        AndroidSupportInjection.inject(this)
        super.onAttach(context)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        setOnItemViewClickedListener { _, item, _, _ ->
            when (item) {
                is Game -> TVGameDetailsFragment.openOrPlay(this, item, gameInteractor)
            }
        }

        val gamesAdapter = createGamesAdapter()
        rowsAdapter = createRowsAdapter(gamesAdapter)

        val factory = TVSearchViewModel.Factory(retrogradeDb)
        searchViewModel = ViewModelProvider(this, factory)[TVSearchViewModel::class.java]

        launchOnState(Lifecycle.State.RESUMED) {
            searchViewModel.searchResults
                .collect { gamesAdapter.submitData(lifecycle, it) }
        }

        // Without games for the text, a message in the middle of the screen instead of nothing. Only once the typed
        // text is the searched one (while typing, the results of the new text are still to come), and a moment later:
        // when the searched text changes, the load state and the games of the previous one are seen first, and the
        // message flashed before the results.
        noResultsView = createNoResultsView(view as ViewGroup)
        launchOnState(Lifecycle.State.RESUMED) {
            combine(
                searchDebounce,
                searchViewModel.queryString,
                gamesAdapter.loadStateFlow,
            ) { typed, query, loadStates ->
                typed == query && query.isNotEmpty() &&
                    loadStates.refresh is LoadState.NotLoading && gamesAdapter.size() == 0
            }.distinctUntilChanged().collectLatest { visible ->
                if (visible) delay(NO_RESULTS_DELAY_MS)
                noResultsView.isVisible = visible
            }
        }

        launchOnState(Lifecycle.State.RESUMED) {
            searchDebounce.debounce(1000)
                .collect { searchViewModel.queryString.value = it }
        }

        setSearchResultProvider(this)
        // The microphone only listens when it is pressed: an external query (even an empty one) stops the speech
        // recognition that the fragment starts by itself when it opens.
        setSearchQuery("", false)
        // Starting the recognition was what focused the search bar: without it the microphone gets the focus, ready to
        // be pressed.
        view.post {
            if (view.hasFocus()) return@post
            view.findViewById<View>(androidx.leanback.R.id.lb_search_bar_speech_orb)?.requestFocus()
        }
    }

    private fun createNoResultsView(root: ViewGroup): TextView {
        val textView =
            TextView(requireContext()).apply {
                setText(R.string.search_no_results)
                textSize = NO_RESULTS_TEXT_SIZE_SP
                setTextColor(ContextCompat.getColor(context, R.color.md_theme_dark_onSurfaceVariant))
                isVisible = false
            }
        val layoutParams =
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
        root.addView(textView, layoutParams)
        return textView
    }

    private fun createGamesAdapter(): PagingDataAdapter<Game> {
        val gamePresenter =
            GamePresenter(
                resources.getDimensionPixelSize(com.swordfish.lemuroid.lib.R.dimen.card_size),
                gameInteractor,
                onOpenDetails = { TVGameDetailsFragment.open(this, it) },
            )
        return PagingDataAdapter(gamePresenter, Game.DIFF_CALLBACK)
    }

    /**
     * The results: a row of games, only while there are games. With an empty row the search sent the focus to it (when
     * opening and when closing the keyboard), where it could not be seen and the remote got stuck.
     */
    private fun createRowsAdapter(gamesAdapter: PagingDataAdapter<Game>): ArrayObjectAdapter {
        val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())
        val gamesRow = ListRow(HeaderItem(resources.getString(R.string.tv_search_results)), gamesAdapter)
        gamesAdapter.registerObserver(
            object : ObjectAdapter.DataObserver() {
                override fun onChanged() {
                    val hasGames = gamesAdapter.size() > 0
                    if (hasGames && rowsAdapter.size() == 0) {
                        rowsAdapter.add(gamesRow)
                    } else if (!hasGames && rowsAdapter.size() > 0) {
                        rowsAdapter.clear()
                    }
                }
            },
        )
        return rowsAdapter
    }

    override fun getResultsAdapter(): ObjectAdapter {
        return rowsAdapter
    }

    override fun onQueryTextChange(query: String): Boolean {
        searchDebounce.value = query
        return true
    }

    override fun onQueryTextSubmit(query: String): Boolean {
        searchDebounce.value = query
        return true
    }

    @dagger.Module
    class Module

    companion object {
        private const val NO_RESULTS_TEXT_SIZE_SP = 18f
        private const val NO_RESULTS_DELAY_MS = 500L
    }
}
