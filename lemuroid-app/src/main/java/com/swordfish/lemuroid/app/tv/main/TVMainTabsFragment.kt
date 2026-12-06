package com.swordfish.lemuroid.app.tv.main

import androidx.core.animation.doOnEnd
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.FocusFinder
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.leanback.widget.BrowseFrameLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.savesync.SaveSyncChanges
import com.swordfish.lemuroid.app.shared.savesync.SaveSyncWork
import com.swordfish.lemuroid.app.tv.favorites.TVFavoritesFragment
import com.swordfish.lemuroid.app.tv.games.TVGamesFragment
import com.swordfish.lemuroid.app.tv.home.TVBackdropView
import com.swordfish.lemuroid.app.tv.home.TVHomeFragment
import com.swordfish.lemuroid.app.tv.settings.TVSettingsTabFragment
import com.swordfish.lemuroid.app.tv.systems.TVSystemsFragment
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * TV start screen: search button on the left, centered tabs (home, systems, settings)
 * and the app name on the right. The selected tab content is shown below.
 */
class TVMainTabsFragment : Fragment(R.layout.fragment_tv_main_tabs) {
    private var selectedTab = TAB_HOME
    private var tabs: List<View> = emptyList()

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState != null) {
            // Saved by an older version, the "About" tab (now in the settings) can't be restored.
            selectedTab = savedInstanceState.getInt(KEY_SELECTED_TAB, TAB_HOME).takeIf { it <= TAB_SETTINGS } ?: TAB_HOME
        }

        tabs =
            listOf(
                view.findViewById(R.id.tv_tab_home),
                view.findViewById(R.id.tv_tab_systems),
                view.findViewById(R.id.tv_tab_settings),
            )

        tabs.forEachIndexed { index, tab ->
            // Like most TV launchers, moving the focus over a tab switches the content.
            tab.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) selectTab(index)
                // The focus is moving: update the colors once it has landed (on a tab or in the content).
                tab.post { updateTabColors() }
            }
            tab.setOnClickListener { focusContent() }
        }

        tabPill = view.findViewById(R.id.tv_tab_pill)
        // Tabs change size with the language: the pill follows them once they are laid out.
        view.findViewById<View>(R.id.tv_tabs).addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (pillAnimator?.isRunning != true) movePill(animate = false)
        }

        view.findViewById<ImageView>(R.id.tv_search_orb).apply {
            setupOrbColors(this)
            setOnClickListener { findNavController().navigate(R.id.navigation_search) }
        }

        setupSyncOrb(view.findViewById(R.id.tv_sync_orb))

        view.findViewById<BrowseFrameLayout>(R.id.tv_tabs_root).onFocusSearchListener =
            BrowseFrameLayout.OnFocusSearchListener { focused, direction ->
                onFocusSearch(focused, direction)
            }

        settingsAdded = childFragmentManager.findFragmentById(R.id.tv_settings_content) != null
        setSettingsShown(selectedTab == TAB_SETTINGS)
        if (childFragmentManager.findFragmentById(R.id.tv_tab_content) == null) {
            showTabContent(selectedTab, previousTab = null)
        }
        updateTabsState(animate = false)
        scheduleSettingsPreload()
        view.viewTreeObserver.addOnGlobalFocusChangeListener(settingsPreloadFocusListener)

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            when {
                isShowingInnerScreen() -> closeInnerScreen()
                getContentView()?.hasFocus() == true -> {
                    tabs[selectedTab].requestFocus()
                    // The rows stay where they are; going down again starts from the first row of Home.
                    homeStartsFromTop = selectedTab == TAB_HOME
                }
                selectedTab != TAB_HOME -> tabs[TAB_HOME].requestFocus()
                else -> {
                    isEnabled = false
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        }

        // The search orb is the first focusable view, so Android gives it the initial focus: start on the tab instead.
        // Back from a screen opened from the content (e.g. the details of a game), the content gets the focus back
        // instead: its fragment puts it on the element that was chosen (see TVHomeFragment), maybe once its data
        // is read again, so the tab is only used if nothing took the focus a moment later.
        val searchOrb = view.findViewById<View>(R.id.tv_search_orb)
        val returningToContent = contentHadFocus
        contentHadFocus = false
        val returningToSearchOrb = searchOrbHadFocus
        searchOrbHadFocus = false
        view.post {
            if (returningToSearchOrb) {
                keepFocusOnSearchOrb(view, searchOrb)
            } else if (returningToContent) {
                focusContent()
                view.postDelayed({ focusTabIfNothingFocused(searchOrb) }, CONTENT_FOCUS_WAIT_MS)
            } else {
                focusTabIfNothingFocused(searchOrb)
            }
        }
    }

    // Whether the sync is configured, has something to do, and is running (see updateSyncOrb).
    private var syncAvailable = false
    private var syncHasChanges = false
    private var syncInProgress = false

    /**
     * Same look as the search orb, with a cloud. Only shown when the sync is configured and has something to do, and
     * not while it runs (the banner shows it then).
     */
    private fun setupSyncOrb(syncOrb: ImageView) {
        setupOrbColors(syncOrb)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                PendingOperationsMonitor(requireContext().applicationContext)
                    .anySaveOperationInProgress()
                    .collect {
                        syncInProgress = it
                        updateSyncOrb()
                    }
            }
        }
        syncOrb.setOnClickListener {
            if (!syncInProgress) SaveSyncWork.enqueueManualWork(requireContext().applicationContext)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                SaveSyncChanges.hasChanges.collect {
                    syncHasChanges = it
                    updateSyncOrb()
                }
            }
        }
    }

    /**
     * The bright green of the logo with a dark icon, and white with a dark icon when focused, like the tabs.
     */
    private fun setupOrbColors(orb: ImageView) {
        val context = requireContext()
        val green = ContextCompat.getColor(context, R.color.playretro_brand_green)
        val greenIcon = ContextCompat.getColor(context, R.color.md_theme_dark_background)
        val focused = ContextCompat.getColor(context, R.color.tv_tab_focused_background)
        val focusedIcon = ContextCompat.getColor(context, R.color.tv_tab_focused_text)
        val setColors = { hasFocus: Boolean ->
            orb.backgroundTintList = ColorStateList.valueOf(if (hasFocus) focused else green)
            orb.imageTintList = ColorStateList.valueOf(if (hasFocus) focusedIcon else greenIcon)
        }
        setColors(orb.hasFocus())
        orb.setOnFocusChangeListener { _, hasFocus -> setColors(hasFocus) }
    }

    /** Shows or hides the sync orb; when it hides with the focus, the focus goes to the selected tab. */
    private fun updateSyncOrb() {
        val syncOrb = view?.findViewById<View>(R.id.tv_sync_orb) ?: return
        val visible = syncAvailable && syncHasChanges && !syncInProgress
        if (!visible && syncOrb.hasFocus()) tabs.getOrNull(selectedTab)?.requestFocus()
        syncOrb.isVisible = visible
    }

    override fun onResume() {
        super.onResume()
        // The sync may have been configured or turned off in the settings meanwhile.
        if (view == null) return
        val saveSyncManager = (activity as? MainTVActivity)?.saveSyncManager ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            syncAvailable =
                withContext(Dispatchers.IO) { saveSyncManager.isSupported() && saveSyncManager.isConfigured() }
            updateSyncOrb()
        }
    }

    private fun focusTabIfNothingFocused(searchOrb: View) {
        val view = view ?: return
        if (!view.hasFocus() || searchOrb.hasFocus()) {
            tabs.getOrNull(selectedTab)?.requestFocus()
        }
    }

    /**
     * Back from the search, the search orb gets the focus back. Home is built again meanwhile and its rows took it, so
     * for a moment the focus is put back on the orb whenever it goes to the content.
     */
    private fun keepFocusOnSearchOrb(
        view: View,
        searchOrb: View,
    ) {
        searchOrb.requestFocus()
        val content = getContentView() ?: return
        val listener =
            ViewTreeObserver.OnGlobalFocusChangeListener { _, newFocus ->
                if (newFocus != null && isDescendant(content, newFocus)) searchOrb.requestFocus()
            }
        searchOrbFocusKeeper = listener
        view.viewTreeObserver.addOnGlobalFocusChangeListener(listener)
        view.postDelayed({ stopKeepingFocusOnSearchOrb() }, CONTENT_FOCUS_WAIT_MS)
    }

    private var searchOrbFocusKeeper: ViewTreeObserver.OnGlobalFocusChangeListener? = null

    private fun stopKeepingFocusOnSearchOrb() {
        val listener = searchOrbFocusKeeper ?: return
        searchOrbFocusKeeper = null
        view?.viewTreeObserver?.removeOnGlobalFocusChangeListener(listener)
    }

    /** Whether the content had the focus when this screen was covered by another one (e.g. the details of a game). */
    private var contentHadFocus = false

    /** Whether the search orb had the focus when this screen was covered by the search. */
    private var searchOrbHadFocus = false

    override fun onPause() {
        // Read here and not when the view is destroyed: by then the new screen has already taken the focus.
        contentHadFocus = getContentView()?.hasFocus() == true
        searchOrbHadFocus = view?.findViewById<View>(R.id.tv_search_orb)?.hasFocus() == true
        super.onPause()
    }

    override fun onDestroyView() {
        view?.viewTreeObserver?.removeOnGlobalFocusChangeListener(settingsPreloadFocusListener)
        stopKeepingFocusOnSearchOrb()
        pillAnimator?.cancel()
        pillAnimator = null
        tabPill = null
        pillTab = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED_TAB, selectedTab)
    }

    private fun onFocusSearch(
        focused: View?,
        direction: Int,
    ): View? {
        val content = getContentView() ?: return null
        if (focused == null || !isDescendant(content, focused)) {
            return null
        }

        val nextInContent = FocusFinder.getInstance().findNextFocus(content, focused, direction)
        return when {
            nextInContent != null -> null
            // When moving up out of the content, always land on the selected tab.
            direction == View.FOCUS_UP -> tabs[selectedTab]
            // Left, right or down out of the content (e.g. left on the first card of a row) keeps the focus where it
            // is: otherwise Android would move it to the search button, the closest view on that side.
            else -> focused
        }
    }

    private fun isDescendant(
        parent: ViewGroup,
        view: View,
    ): Boolean {
        var current: View? = view
        while (current != null) {
            if (current === parent) return true
            current = current.parent as? View
        }
        return false
    }

    private fun selectTab(index: Int) {
        if (index == selectedTab && childFragmentManager.findFragmentById(R.id.tv_tab_content) != null) {
            updateTabsState()
            return
        }
        val previousTab = selectedTab
        selectedTab = index
        showTabContent(index, previousTab)
        updateTabsState()
    }

    /**
     * Shows the content of the tab [index]. Coming from [previousTab], the content slides in from the side of the
     * new tab, like the TV Material tabs.
     */
    private fun showTabContent(
        index: Int,
        previousTab: Int?,
    ) {
        // The games of a system and the favorites belong to their tab: they are closed when another tab is selected.
        childFragmentManager.popBackStack(BACK_STACK_INNER_SCREEN, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        val (enterAnimation, exitAnimation) =
            when {
                previousTab == null || previousTab == index -> null to null
                index > previousTab -> R.anim.tv_tab_enter_from_end to R.anim.tv_tab_exit_to_start
                else -> R.anim.tv_tab_enter_from_start to R.anim.tv_tab_exit_to_end
            }
        val fragment =
            when (index) {
                TAB_SYSTEMS -> TVSystemsFragment()
                // The settings have their own container (see showSettings): the content of the other tab just leaves.
                TAB_SETTINGS -> Fragment()
                else -> TVHomeFragment()
            }
        val transaction = childFragmentManager.beginTransaction()
        if (enterAnimation != null && exitAnimation != null) {
            transaction.setCustomAnimations(enterAnimation, exitAnimation)
        }
        transaction
            .replace(R.id.tv_tab_content, fragment)
            .commit()

        when {
            index == TAB_SETTINGS -> showSettings(enterAnimation)
            previousTab == TAB_SETTINGS -> hideSettings(exitAnimation)
        }
    }

    /** Whether the settings fragment was added (it may still be pending in the fragment manager). */
    private var settingsAdded = false

    private var settingsPreloadJob: Job? = null

    // Each move of the focus restarts the wait (see scheduleSettingsPreload).
    private val settingsPreloadFocusListener =
        ViewTreeObserver.OnGlobalFocusChangeListener { oldFocus, newFocus ->
            scheduleSettingsPreload()
            onFocusChangedForHome(oldFocus, newFocus)
        }

    /** Set by Back from the Home rows: the next time the focus goes down to them, they go back to the first row. */
    private var homeStartsFromTop = false

    private fun onFocusChangedForHome(
        oldFocus: View?,
        newFocus: View?,
    ) {
        if (!homeStartsFromTop || newFocus == null) return
        val content = getContentView() ?: return
        // Moving along the tabs bar (or to another tab) keeps waiting; any other place forgets it.
        if (!isDescendant(content, newFocus)) {
            if (selectedTab != TAB_HOME) homeStartsFromTop = false
            return
        }
        homeStartsFromTop = false
        if (oldFocus != null && oldFocus in tabs) {
            (childFragmentManager.findFragmentById(R.id.tv_tab_content) as? TVHomeFragment)?.scrollToStart()
        }
    }

    /**
     * Building the settings freezes the screen for a moment: it is done once the focus has stayed still for a
     * while, so it doesn't land on a move to another tab or along a row.
     */
    private fun scheduleSettingsPreload() {
        if (settingsAdded || view == null || settingsBuildJob?.isActive == true) return
        settingsPreloadJob?.cancel()
        settingsPreloadJob =
            viewLifecycleOwner.lifecycleScope.launch {
                delay(SETTINGS_PRELOAD_IDLE_MS)
                addSettings()
            }
    }

    /**
     * The settings are built once, before their tab is selected, and then only shown and hidden: built when
     * their tab was selected, they froze the screen for longer than the slide of the tab, so they appeared at once.
     */
    private fun addSettings() {
        if (settingsAdded || childFragmentManager.isStateSaved) return
        settingsAdded = true
        childFragmentManager.beginTransaction()
            .add(R.id.tv_settings_content, TVSettingsTabFragment())
            .commit()
    }

    // Builds the settings selected before they were built in advance (see showSettings).
    private var settingsBuildJob: Job? = null

    private fun showSettings(enterAnimation: Int?) {
        val container = view?.findViewById<View>(R.id.tv_settings_content) ?: return
        container.clearAnimation()
        setSettingsShown(true)
        if (!settingsAdded) {
            // Selected right after opening the screen: building them now would hold the pill on the previous tab, so
            // they are built once it has reached this one.
            if (settingsBuildJob?.isActive != true) {
                settingsPreloadJob?.cancel()
                settingsBuildJob =
                    viewLifecycleOwner.lifecycleScope.launch {
                        delay(resources.getInteger(R.integer.tv_tab_animation_duration).toLong())
                        // Building them freezes the screen: first the pill ends its slide and the dark text of the
                        // tab is drawn, otherwise the tab stayed a blank white pill until they were built.
                        while (pillAnimator?.isRunning == true) awaitFrame()
                        repeat(2) { awaitFrame() }
                        addSettings()
                    }
            }
            return
        }
        enterAnimation?.let { container.startAnimation(AnimationUtils.loadAnimation(requireContext(), it)) }
    }

    private fun hideSettings(exitAnimation: Int?) {
        val container = view?.findViewById<View>(R.id.tv_settings_content) ?: return
        container.clearAnimation()
        if (exitAnimation == null) {
            onSettingsHidden()
            return
        }
        // Still drawn while it slides out, but the focus can't go into it anymore.
        (container as ViewGroup).descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        val animation = AnimationUtils.loadAnimation(requireContext(), exitAnimation)
        animation.setAnimationListener(
            object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation) = Unit

                override fun onAnimationRepeat(animation: Animation) = Unit

                // Also called when the slide is cut short because the settings tab is selected again.
                override fun onAnimationEnd(animation: Animation) {
                    if (selectedTab != TAB_SETTINGS) onSettingsHidden()
                }
            },
        )
        container.startAnimation(animation)
    }

    private fun onSettingsHidden() {
        setSettingsShown(false)
        (childFragmentManager.findFragmentById(R.id.tv_settings_content) as? TVSettingsTabFragment)?.showMainScreen()
    }

    /** Hidden, the settings stay invisible (and not gone) so they are laid out in advance too. */
    private fun setSettingsShown(shown: Boolean) {
        val container = view?.findViewById<ViewGroup>(R.id.tv_settings_content) ?: return
        container.visibility = if (shown) View.VISIBLE else View.INVISIBLE
        container.descendantFocusability =
            if (shown) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    private fun updateTabsState(animate: Boolean = true) {
        movePill(animate)
    }

    private var tabPill: View? = null
    private var pillAnimator: ValueAnimator? = null

    /** Tab the pill is over, or null while it slides from one tab to another. */
    private var pillTab: Int? = null

    /** Slides the pill to the selected tab (or puts it there right away, e.g. on start). */
    private fun movePill(animate: Boolean) {
        val pill = tabPill ?: return
        val target = tabs.getOrNull(selectedTab) ?: return
        // Not laid out yet: the layout listener moves it later.
        if (target.width == 0) return

        pillAnimator?.cancel()
        val toX = target.left.toFloat()
        val toWidth = target.width
        val alreadyThere = pill.translationX == toX && pill.width == toWidth
        if (!animate || pill.width == 0 || alreadyThere) {
            setPillBounds(pill, toX, toWidth)
            pillTab = selectedTab
            updateTabColors()
            return
        }

        val fromX = pill.translationX
        val fromWidth = pill.width
        val targetTab = selectedTab
        pillTab = null
        updateTabColors()
        pillAnimator =
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = resources.getInteger(R.integer.tv_tab_animation_duration).toLong()
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    val fraction = it.animatedValue as Float
                    val x = fromX + (toX - fromX) * fraction
                    val width = (fromWidth + (toWidth - fromWidth) * fraction).toInt()
                    setPillBounds(pill, x, width)
                    // The tab takes the colors over the pill at once, as soon as the pill covers its label: earlier
                    // the label would turn dark out of the pill, later it would be white on the white pill.
                    if (pillTab == null && coversLabel(x, width, target)) {
                        pillTab = targetTab
                        updateTabColors()
                    }
                }
                doOnEnd {
                    if (pillTab == null) {
                        pillTab = targetTab
                        updateTabColors()
                    }
                }
                start()
            }
    }

    /** The pill takes the height of the tabs (not the one of the bar) and the position and width given. */
    private fun setPillBounds(
        pill: View,
        x: Float,
        width: Int,
    ) {
        val tab = tabs.getOrNull(selectedTab) ?: return
        pill.translationX = x
        pill.translationY = tab.top.toFloat()
        if (pill.layoutParams.width != width || pill.layoutParams.height != tab.height) {
            pill.layoutParams = pill.layoutParams.apply {
                this.width = width
                this.height = tab.height
            }
        }
    }

    /** Whether the pill at [x] with [width] covers the icon and the text of [tab]. */
    private fun coversLabel(
        x: Float,
        width: Int,
        tab: View,
    ): Boolean = x <= tab.left + tab.paddingLeft && x + width >= tab.right - tab.paddingRight

    /**
     * Like Google TV: while the tabs bar has the focus the pill is white with dark text, otherwise it is green.
     * The text only turns dark once the pill is over it.
     */
    private fun updateTabColors() {
        val context = context ?: return
        val tabsFocused = tabs.any { it.isFocused }
        val pillColor = if (tabsFocused) R.color.tv_tab_focused_background else R.color.tv_tab_selected_background
        ((tabPill?.background?.mutate()) as? GradientDrawable)?.setColor(ContextCompat.getColor(context, pillColor))

        tabs.forEachIndexed { index, tab ->
            val textColor =
                when {
                    index != pillTab -> R.color.tv_tab_default_text
                    tabsFocused -> R.color.tv_tab_focused_text
                    else -> R.color.tv_tab_selected_text
                }
            val color = ContextCompat.getColor(context, textColor)
            // The filled icon too only shows once the pill is over the tab.
            tab.isSelected = index == pillTab
            (tab as? TextView)?.apply {
                setTextColor(color)
                compoundDrawableTintList = ColorStateList.valueOf(color)
            }
        }
    }

    /**
     * Screenshot of the game focused in the immersive list of the home screen, or null to hide it. It is drawn
     * behind the tabs bar, which is transparent meanwhile.
     */
    fun setHomeBackdrop(game: Game?) {
        val view = view ?: return
        val backdrop = view.findViewById<TVBackdropView>(R.id.tv_backdrop)
        val topBar = view.findViewById<View>(R.id.tv_top_bar)
        if (game != null) {
            topBar.background = null
            backdrop.show(game)
        } else {
            backdrop.hide { topBar.setBackgroundResource(R.color.leanback_background) }
        }
    }

    /** Opens the games of a system in place of the "Consoles" grid, keeping the tabs bar on screen. */
    fun showSystemGames(metaSystemId: String) {
        showInnerScreen(TVGamesFragment.newInstance(metaSystemId))
    }

    /** Opens all the favorites ("Show all" card) in place of the "Home" rows, keeping the tabs bar on screen. */
    fun showFavorites() {
        showInnerScreen(TVFavoritesFragment())
    }

    private fun showInnerScreen(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.tv_tab_content, fragment)
            .addToBackStack(BACK_STACK_INNER_SCREEN)
            .commit()
        childFragmentManager.executePendingTransactions()
        focusContent()
    }

    private fun isShowingInnerScreen(): Boolean = childFragmentManager.backStackEntryCount > 0

    /** Back from the games of a system or from the favorites returns to the tab content they were opened from. */
    private fun closeInnerScreen() {
        val contentHadFocus = getContentView()?.hasFocus() == true
        childFragmentManager.popBackStackImmediate()
        if (contentHadFocus) focusContent()
    }

    /** Used by the tab contents that cannot move the focus up to the tabs bar by themselves. */
    fun focusSelectedTab(): Boolean {
        return tabs.getOrNull(selectedTab)?.requestFocus() == true
    }

    private fun focusContent() {
        getContentView()?.requestFocus()
    }

    private fun getContentView(): ViewGroup? =
        view?.findViewById(if (selectedTab == TAB_SETTINGS) R.id.tv_settings_content else R.id.tv_tab_content)

    companion object {
        private const val KEY_SELECTED_TAB = "selected_tab"
        private const val CONTENT_FOCUS_WAIT_MS = 600L

        // Time the focus has to stay still before the settings are built.
        private const val SETTINGS_PRELOAD_IDLE_MS = 2000L
        private const val BACK_STACK_INNER_SCREEN = "inner_screen"
        private const val TAB_HOME = 0
        private const val TAB_SYSTEMS = 1
        private const val TAB_SETTINGS = 2
    }
}
