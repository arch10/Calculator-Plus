package com.gigaworks.tech.calculator.ui.main

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Rect
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewAnimationUtils
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityOptionsCompat
import androidx.core.os.bundleOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.getkeepsafe.taptargetview.TapTarget
import com.getkeepsafe.taptargetview.TapTargetSequence
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityMainBinding
import com.gigaworks.tech.calculator.domain.History
import com.gigaworks.tech.calculator.ui.about.AboutActivity
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.history.viewmodel.HistoryViewModel
import com.gigaworks.tech.calculator.ui.main.helper.ExpressionInput
import com.gigaworks.tech.calculator.ui.main.helper.addNumberSeparator
import com.gigaworks.tech.calculator.ui.main.helper.addToMemory
import com.gigaworks.tech.calculator.ui.main.helper.handleClickAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.handleConstantClickAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.handleDeleteAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.removeNumberSeparator
import com.gigaworks.tech.calculator.ui.main.helper.subtractFromMemory
import com.gigaworks.tech.calculator.ui.main.helper.toDisplayedCursor
import com.gigaworks.tech.calculator.ui.main.helper.toExpressionInput
import com.gigaworks.tech.calculator.ui.main.helper.toMemoryValue
import com.gigaworks.tech.calculator.ui.main.viewmodel.MainViewModel
import com.gigaworks.tech.calculator.ui.settings.SettingsActivity
import com.gigaworks.tech.calculator.ui.view.CalculatorEditText
import com.gigaworks.tech.calculator.util.ADS_DISABLED
import com.gigaworks.tech.calculator.util.ADS_ENABLED
import com.gigaworks.tech.calculator.util.AngleType
import com.gigaworks.tech.calculator.util.AppTheme
import com.gigaworks.tech.calculator.util.CHANGE_ANGLE
import com.gigaworks.tech.calculator.util.CLICK_ABOUT
import com.gigaworks.tech.calculator.util.CLICK_CLEAR
import com.gigaworks.tech.calculator.util.CLICK_HISTORY
import com.gigaworks.tech.calculator.util.CLICK_MEMORY
import com.gigaworks.tech.calculator.util.CLICK_PRIVACY_SETTINGS
import com.gigaworks.tech.calculator.util.CLICK_SETTINGS
import com.gigaworks.tech.calculator.util.CLICK_TUTORIAL
import com.gigaworks.tech.calculator.util.EVALUATE
import com.gigaworks.tech.calculator.util.GoogleMobileAdsConsentManager
import com.gigaworks.tech.calculator.util.NumberSeparator
import com.gigaworks.tech.calculator.util.SHARE_EXPRESSION
import com.gigaworks.tech.calculator.util.SWIPE_HISTORY
import com.gigaworks.tech.calculator.util.getClassName
import com.gigaworks.tech.calculator.util.logAdSource
import com.gigaworks.tech.calculator.util.logD
import com.gigaworks.tech.calculator.util.logE
import com.gigaworks.tech.calculator.util.performAppHapticFeedback
import com.google.android.material.color.MaterialColors
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.get
import com.google.firebase.remoteconfig.remoteConfig
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt
import androidx.core.view.isGone
import com.gigaworks.tech.calculator.ui.history.PickHistory
import com.gigaworks.tech.calculator.ui.history.PickedHistory
import com.gigaworks.tech.calculator.ui.main.helper.applyDecimalSeparator
import com.gigaworks.tech.calculator.ui.main.helper.handlePasteAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.handleResultAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.isMissingValueAtCursor
import com.gigaworks.tech.calculator.ui.main.helper.isResult
import com.gigaworks.tech.calculator.ui.main.helper.isValue
import com.gigaworks.tech.calculator.ui.main.helper.parsePastedExpression
import com.gigaworks.tech.calculator.ui.main.helper.resultToExpression
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.DefaultKeypad
import com.gigaworks.tech.calculator.util.INSERT_HISTORY_RESULT
import com.gigaworks.tech.calculator.util.PASTE_EXPRESSION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.gigaworks.tech.calculator.util.getTextToPaste


@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding>() {

    private val viewModel: MainViewModel by viewModels()
    private var mCurrentAnimator: Animator? = null
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)
    private lateinit var googleMobileAdsConsentManager: GoogleMobileAdsConsentManager
    private var isCompactMode = false
    private var savedCursor: ExpressionInput? = null
    private val pickHistory = registerForActivityResult(PickHistory(), ::usePickedHistory)
    private var appliedDefaultKeypad: DefaultKeypad? = null
    private val historyViewModel: HistoryViewModel by viewModels()
    private val historyPullDown by lazy {
        HistoryPullDown(
            calculator = binding.root,
            lifecycleOwner = this,
            historyViewModel = historyViewModel,
            onSwipeOpen = { logEvent(SWIPE_HISTORY) },
            onOpened = ::startHistoryActivity
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setupActionBar(binding.toolbar)
        if (savedInstanceState == null && viewModel.getClearOnStart()) {
            viewModel.saveExpression("")
        }

        setupView()
        setupObservers()
        setClickListener()
        setAppTheme()
        setupEdgeToEdge(
            topInsetsView = binding.appBar,
            bottomInsetsView = binding.adViewContainer
        )

        // Add onBackPressedDispatcher callback
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        // setup remote config
        setupRemoteConfig()

        // enable Google ads
        enableAds()

    }

    private fun initializeMobileAdsSdk(adUnitId: String) {
        if (isMobileAdsInitializeCalled.getAndSet(true)) {
            return
        }
        MobileAds.initialize(this) {}
        logD("Consent granted: ${googleMobileAdsConsentManager.canRequestAds}")
        val adRequest = AdRequest.Builder().build()
        val adView = AdView(this)
        adView.setAdSize(AdSize.BANNER)
        adView.adUnitId = adUnitId
        binding.adViewContainer.addView(adView)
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

    private fun enableAds() {
        googleMobileAdsConsentManager =
            GoogleMobileAdsConsentManager.getInstance(applicationContext)
        if (!resources.getBoolean(R.bool.show_banner_ad)) {
            logD("disabling ads due to insufficient vertical space")
            logEvent(ADS_DISABLED) {
                param("reason", "short_screen")
            }
            return
        }
        val remoteConfig = Firebase.remoteConfig
        val shouldEnableAds = remoteConfig["enable_ads"].asBoolean()
        logD("enable_ads=$shouldEnableAds")
        if (!shouldEnableAds) {
            logD("disabling ads due to remote config")
            logEvent(ADS_DISABLED) {
                param("reason", "ads_disabled")
            }
            return
        }
        //test ad unit id - uncomment below line to enable test ads
        //val adUnitId = "ca-app-pub-3940256099942544/6300978111"
        val adUnitId = remoteConfig["main_ad_id"].asString()
        if (adUnitId.isEmpty()) {
            logD("disabling ads due to empty ad unit id")
            logEvent(ADS_DISABLED) {
                param("reason", "empty_ad_unit")
            }
            return
        }

//        val allowDisablingAds = remoteConfig["allow_disabling_ads"].asBoolean()
//        val localDisableAds = viewModel.getDisableAds()
//        logD("allowDisablingAds=$allowDisablingAds, localDisableAds=$localDisableAds")
//        if (allowDisablingAds && localDisableAds) {
//            logD("disabling ads due to user setting")
//            logEvent(ADS_DISABLED) {
//                param("reason", "user_settings")
//            }
//            return
//        }

        logD("Google Mobile Ads SDK Version: ${MobileAds.getVersion()}")
        googleMobileAdsConsentManager.gatherConsent(this) { error ->
            if (error != null) {
                // Consent not obtained in current session.
                logE("${error.errorCode}: ${error.message}")
            }

            if (googleMobileAdsConsentManager.canRequestAds) {
                initializeMobileAdsSdk(adUnitId)
            }

            if (googleMobileAdsConsentManager.isPrivacyOptionsRequired) {
                // Regenerate the options menu to include a privacy setting.
                invalidateOptionsMenu()
            }
        }

        if (googleMobileAdsConsentManager.canRequestAds) {
            initializeMobileAdsSdk(adUnitId)
        }

    }

    private fun setupRemoteConfig() {
        val remoteConfig: FirebaseRemoteConfig = Firebase.remoteConfig
        remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)
        remoteConfig.activate()
        remoteConfig.fetchAndActivate().addOnCompleteListener(this) {
            if (it.isSuccessful) {
                logD("Remote config fetch success")
            } else {
                logD("Remote config fetch failed")
            }
        }
    }

    private val buttonClick = View.OnClickListener {
        it.performAppHapticFeedback(viewModel.getHapticFeedback())
        val text = toInternal((it as Button).text)
        editExpression { input -> handleClickAtCursor(input, text, viewModel.isPrevResult) }
        viewModel.isPrevResult = false
    }

    private val textSizeChangeListener =
        CalculatorEditText.OnTextSizeChangeListener { textView, oldSize ->
            // Calculate the values needed to perform the scale and translation animations,
            // maintaining the same apparent baseline for the displayed text.
            val textScale = oldSize / textView.textSize
            val translationX = (1.0f - textScale) *
                    (textView.width / 2.0f - textView.paddingEnd)
            val translationY = (1.0f - textScale) *
                    (textView.height / 2.0f - textView.paddingBottom)
            val animatorSet = AnimatorSet()
            animatorSet.playTogether(
                ObjectAnimator.ofFloat(textView, View.SCALE_X, textScale, 1.0f),
                ObjectAnimator.ofFloat(textView, View.SCALE_Y, textScale, 1.0f),
                ObjectAnimator.ofFloat(textView, View.TRANSLATION_X, translationX, 0.0f),
                ObjectAnimator.ofFloat(textView, View.TRANSLATION_Y, translationY, 0.0f)
            )
            animatorSet.duration =
                resources.getInteger(android.R.integer.config_mediumAnimTime).toLong()
            animatorSet.interpolator = AccelerateDecelerateInterpolator()
            animatorSet.start()
        }

    private val expressionChangeListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
        }

        override fun afterTextChanged(s: Editable?) {
            setResult("")
            getResultEditText().setTextColor(getResultTextColor())
            val expression = toInternal(s)
            if (!isValue(expression)) {
                viewModel.calculateExpression(expression)
            }
        }

    }

    private fun setClickListener() {
        //number Pad
        with(binding.numPad) {
            //first row
            percent.setOnClickListener(buttonClick)
            openBracket.setOnClickListener(buttonClick)
            closeBracket.setOnClickListener(buttonClick)
            //second row
            seven.setOnClickListener(buttonClick)
            eight.setOnClickListener(buttonClick)
            nine.setOnClickListener(buttonClick)
            divide.setOnClickListener(buttonClick)
            //third row
            four.setOnClickListener(buttonClick)
            five.setOnClickListener(buttonClick)
            six.setOnClickListener(buttonClick)
            multiply.setOnClickListener(buttonClick)
            //fourth row
            one.setOnClickListener(buttonClick)
            two.setOnClickListener(buttonClick)
            three.setOnClickListener(buttonClick)
            plus.setOnClickListener(buttonClick)
            //fifth row
            decimal.setOnClickListener(buttonClick)
            zero.setOnClickListener(buttonClick)
            minus.setOnClickListener(buttonClick)
        }

        binding.numPad.applyAccentColors()
        binding.clearView.backgroundTintList = ColorStateList.valueOf(
            MaterialColors.getColor(
                binding.root,
                com.google.android.material.R.attr.colorPrimaryContainer
            )
        )

        //scientific Pad
        with(binding.scientificPad) {
            //first row
            sin.setOnClickListener(buttonClick)
            cos.setOnClickListener(buttonClick)
            tan.setOnClickListener(buttonClick)
            //second row
            asin?.setOnClickListener(buttonClick)
            acos?.setOnClickListener(buttonClick)
            atan?.setOnClickListener(buttonClick)
            //third row
            exponential.setOnClickListener(buttonClick)
            log.setOnClickListener(buttonClick)
            naturalLog.setOnClickListener(buttonClick)
            power.setOnClickListener(buttonClick)
            //fourth row
            factorial.setOnClickListener(buttonClick)
            squareRoot.setOnClickListener(buttonClick)
            cubeRoot.setOnClickListener(buttonClick)
            pi.setOnClickListener(buttonClick)
        }

        //delete onClick
        binding.numPad.delete.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            editExpression(::handleDeleteAtCursor)
        }

        //delete long click
        binding.numPad.delete.setOnLongClickListener {
            if (getExpression().isNotEmpty()) {
                animateClear()
                logEvent(CLICK_CLEAR)
            }
            true
        }

        //equal onClick
        binding.numPad.equal.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            val expression = removeNumberSeparator(getExpression())
            val result = getResult()
            if (expression.isNotEmpty()) {
                if (!isResult(result)) {
                    if (isCompactMode) {
                        val errorStringId = viewModel.error.value ?: R.string.invalid
                        if (errorStringId != -1) {
                            val shake = AnimationUtils.loadAnimation(this, R.anim.shake)
                            getExpressionEditText().startAnimation(shake)
                            Toast.makeText(this, getString(errorStringId), Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val shake = AnimationUtils.loadAnimation(this, R.anim.shake)
                        getResultEditText().setTextColor(getResultTextColor(true))
                        val errorStringId = viewModel.error.value ?: R.string.invalid
                        if (errorStringId == -1) {
                            setResult("")
                        } else {
                            getResultEditText().setText(errorStringId)
                            getResultEditText().startAnimation(shake)
                        }
                    }
                } else {
                    val balancedExpression = viewModel.getCalculatedExpression()
                    val history = History(
                        expression = balancedExpression,
                        result = result,
                        date = System.currentTimeMillis()
                    )
                    viewModel.insertHistory(history)
                    viewModel.isPrevResult = true
                    if (isCompactMode) {
                        setExpression(resultToExpression(result))
                        setResult("")
                    } else {
                        setExpressionAfterEqual(resultToExpression(result))
                    }
                    logEvent(EVALUATE)
                }
            }
        }

        //memory store click
        binding.scientificPad.memoryStore.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            toMemoryValue(viewModel.getDisplayedValue(getExpression()))?.let { memory ->
                Toast.makeText(this, toDisplayed(memory), Toast.LENGTH_SHORT).show()
                viewModel.setMemory(memory)
                logEvent(CLICK_MEMORY)
            }
        }

        //memory restore click
        binding.scientificPad.memoryRestore.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            val memory = viewModel.getMemory()
            if (memory.isNotEmpty()) {
                editExpression { input ->
                    handleConstantClickAtCursor(input, memory, viewModel.isPrevResult)
                }
                viewModel.isPrevResult = false
                logEvent(CLICK_MEMORY)
            }
        }

        binding.scientificPad.memoryAdd.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            addToMemory(viewModel.getMemory(), viewModel.getDisplayedValue(getExpression()))?.let { memory ->
                viewModel.setMemory(memory)
                logEvent(CLICK_MEMORY)
            }
        }

        binding.scientificPad.memorySub.setOnClickListener {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
            subtractFromMemory(viewModel.getMemory(), viewModel.getDisplayedValue(getExpression()))?.let { memory ->
                viewModel.setMemory(memory)
                logEvent(CLICK_MEMORY)
            }
        }

        binding.setupScientificKeypad {
            it.performAppHapticFeedback(viewModel.getHapticFeedback())
        }

        binding.resultPad.root.setOnSwipeDownListener(historyPullDown)
        binding.resultPad.setupCopyAndPaste(
            onCopy = {
                copyCalculation(toInternal(it), viewModel.getDecimalSeparator())
                logEvent(COPY_CALCULATION)
            },
            onPaste = ::pasteExpression
        )

    }

    private fun pasteExpression() {
        val pasted = parsePastedExpression(getTextToPaste(), viewModel.getDecimalSeparator())
        if (pasted == null) {
            Toast.makeText(this, R.string.paste_error, Toast.LENGTH_SHORT).show()
            return
        }
        editExpression { input -> handlePasteAtCursor(input, pasted, viewModel.isPrevResult) }
        viewModel.isPrevResult = false
        logEvent(PASTE_EXPRESSION)
    }

    private fun startHistoryActivity() {
        // historyPullDown has already animated to a matching frame
        val noTransition = ActivityOptionsCompat.makeCustomAnimation(this, 0, 0)
        pickHistory.launch(Unit, noTransition)
    }

    /** Completes an expression that is waiting for a value, and replaces any other. */
    private fun usePickedHistory(picked: PickedHistory?) {
        if (picked == null) return
        editExpression { input ->
            if (picked.isResultOnly || isMissingValueAtCursor(input)) {
                logEvent(INSERT_HISTORY_RESULT)
                handleResultAtCursor(input, picked.result, viewModel.isPrevResult)
            } else {
                ExpressionInput(picked.expression, picked.expression.length)
            }
        }
        viewModel.isPrevResult = false
    }

    /**
     * Setup viewModel observers to observe the data change
     * */
    private fun setupObservers() {
        viewModel.result.observe(this) {
            setResult(it)
        }
    }

    /**
     * Set up the views with saved or initial values
     * */
    private fun setupView() {
        isCompactMode = getResultEditText().isGone
        viewModel.updateLaunchStatistics()
        binding.resultPad.expression.setOnTextSizeChangeListener(textSizeChangeListener)
        binding.resultPad.expression.addTextChangedListener(expressionChangeListener)
        // The cursor is only drawn while the field has focus.
        binding.resultPad.expression.requestFocus()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        val privacySettings = menu.findItem(R.id.privacy_settings)
        privacySettings?.isVisible = googleMobileAdsConsentManager.isPrivacyOptionsRequired
        return super.onCreateOptionsMenu(menu)
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        menu?.let {
            it.findItem(R.id.angleType).title = viewModel.getAngleType()
        }
        return super.onPrepareOptionsMenu(menu)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        /**
         * On back pressed, collapse the scientific pad if it was expanded by hand
         * else close the app.
         */
        override fun handleOnBackPressed() {
            val isExpandedByHand = binding.keypad?.isExpanded == true &&
                    viewModel.getDefaultKeypad() == DefaultKeypad.BASIC
            if (isExpandedByHand) {
                binding.keypad?.setExpanded(false)
            } else {
                finish()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.settings -> {
                logEvent(CLICK_SETTINGS)
                startActivity(Intent(this, SettingsActivity::class.java))
            }

            R.id.history -> {
                logEvent(CLICK_HISTORY)
                historyPullDown.open()
            }

            R.id.about -> {
                logEvent(CLICK_ABOUT)
                startActivity(Intent(this, AboutActivity::class.java))
            }

            R.id.share -> {
                val sharedEquation = getShareEquation()
                if (sharedEquation.isNotEmpty()) {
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
                } else {
                    Toast.makeText(this, getString(R.string.share_error), Toast.LENGTH_SHORT).show()
                }
            }

            R.id.tutorial -> {
                logEvent(CLICK_TUTORIAL)
                showTutorial()
            }

            R.id.privacy_settings -> {
                logEvent(CLICK_PRIVACY_SETTINGS)
                googleMobileAdsConsentManager.showPrivacyOptionsForm(this) { formError ->
                    if (formError != null) {
                        logE("${formError.errorCode}: ${formError.message}")
                        Toast.makeText(this, formError.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showTutorial() {
        //collapse the scientific pad before starting tutorial
        binding.keypad?.setExpanded(false, animate = false)
        val primaryColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary, 0)
        val onPrimaryColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimary, 0)
        val surfaceColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHigh, 0)
        val onSurfaceColor = MaterialColors.getColor(this, R.attr.textPrimary, 0)

        val tapTargetSequence = TapTargetSequence(this)
        val delete = TapTarget
            .forView(
                binding.numPad.delete,
                getString(R.string.delete_button),
                getString(R.string.delete_button_desc)
            )
            .outerCircleColorInt(primaryColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(false)
            .titleTextColorInt(onPrimaryColor)
            .descriptionTextColorInt(onPrimaryColor)
            .descriptionTextSize(18)
            .cancelable(true)
        val angle: TapTarget = TapTarget
            .forToolbarMenuItem(
                binding.toolbar,
                R.id.angleType,
                getString(R.string.angle_button),
                getString(R.string.angle_button_desc)
            )
            .outerCircleColorInt(primaryColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(true)
            .titleTextColorInt(onPrimaryColor)
            .descriptionTextColorInt(onPrimaryColor)
            .descriptionTextSize(18)
            .cancelable(true)
        val options: TapTarget = TapTarget
            .forToolbarOverflow(
                binding.toolbar,
                getString(R.string.options_menu),
                getString(R.string.options_menu_desc)
            )
            .outerCircleColorInt(primaryColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(true)
            .titleTextColorInt(onPrimaryColor)
            .descriptionTextColorInt(onPrimaryColor)
            .descriptionTextSize(18)
            .cancelable(true)
            .id(56)
        val share: TapTarget = TapTarget
            .forToolbarMenuItem(
                binding.toolbar,
                R.id.share,
                getString(R.string.share_button),
                getString(R.string.share_button_desc)
            )
            .outerCircleColorInt(primaryColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(true)
            .titleTextColorInt(onPrimaryColor)
            .descriptionTextColorInt(onPrimaryColor)
            .descriptionTextSize(18)
            .cancelable(true)
        val ms = TapTarget.forView(
            binding.scientificPad.memoryStore,
            getString(R.string.memory_store), getString(R.string.memory_store_desc)
        )
            .outerCircleColorInt(surfaceColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(false)
            .titleTextColorInt(onSurfaceColor)
            .descriptionTextColorInt(onSurfaceColor)
            .descriptionTextSize(18)
            .cancelable(true)
        val mr = TapTarget.forView(
            binding.scientificPad.memoryRestore,
            getString(R.string.memory_restore), getString(R.string.memory_restore_desc)
        )
            .outerCircleColorInt(surfaceColor)
            .outerCircleAlpha(1f)
            .targetCircleColorInt(onPrimaryColor)
            .titleTextSize(28)
            .tintTarget(false)
            .titleTextColorInt(onSurfaceColor)
            .descriptionTextColorInt(onSurfaceColor)
            .descriptionTextSize(18)
            .cancelable(true)

        tapTargetSequence.targets(delete, angle, share, options, ms, mr)

        tapTargetSequence.listener(object : TapTargetSequence.Listener {
            override fun onSequenceFinish() {
                binding.keypad?.setExpanded(false)
            }

            override fun onSequenceStep(lastTarget: TapTarget, targetClicked: Boolean) {
                if (lastTarget.id() == 56) {
                    // bring the memory keys on screen, whether they are collapsed or scrolled away
                    binding.keypad?.setExpanded(true, animate = false)
                    with(binding.scientificPad.memorySub) {
                        requestRectangleOnScreen(Rect(0, 0, width, height), true)
                    }
                }
            }

            override fun onSequenceCanceled(lastTarget: TapTarget) {}
        })
        tapTargetSequence.continueOnCancel(true).start()
    }

    private fun getShareEquation(): String {
        if (getExpression().isNotEmpty()) {
            val result = getResult()
            return if (!isResult(result)) {
                ""
            } else {
                val expression = viewModel.getCalculatedExpression()
                toDisplayed("$expression = $result")
            }
        }
        return ""
    }


    fun changeAngleType(menuItem: MenuItem) {
        val text = menuItem.title.toString()
        if (text == AngleType.DEG.name) {
            menuItem.title = AngleType.RAD.name
            viewModel.changeAngleType(AngleType.RAD)
            logEvent(CHANGE_ANGLE, bundleOf("type" to "RAD"))
        } else {
            menuItem.title = AngleType.DEG.name
            viewModel.changeAngleType(AngleType.DEG)
            logEvent(CHANGE_ANGLE, bundleOf("type" to "DEG"))
        }
        // Re-set the text to recalculate the result with the new angle type.
        setExpression(getExpression(), getExpressionEditText().selectionEnd)
    }

    private fun getResultTextColor(isError: Boolean = false): Int {
        val typedValue = TypedValue()
        val typedArray = if (isError) {
            obtainStyledAttributes(typedValue.data, intArrayOf(R.attr.colorError))
        } else {
            obtainStyledAttributes(typedValue.data, intArrayOf(R.attr.textDisable))
        }
        val color = typedArray.getColor(0, 0)
        typedArray.recycle()
        return color
    }

    private fun animateClear() {
        with(binding) {
            val cx = clearView.right
            val cy = clearView.bottom
            val l = clearView.height
            val b = clearView.width
            val finalRadius = sqrt((l * l + b * b).toDouble()).toInt()
            val anim = ViewAnimationUtils
                .createCircularReveal(clearView, cx, cy, 0f, finalRadius.toFloat())
            clearView.visibility = View.VISIBLE
            anim.duration = resources.getInteger(android.R.integer.config_mediumAnimTime).toLong()
            anim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    setExpression("")
                    setResult("")
                    getResultEditText().setTextColor(getResultTextColor())
                    clearView.visibility = View.INVISIBLE
                    mCurrentAnimator = null
                }
            })
            mCurrentAnimator = anim
            anim.start()
        }
    }

    private fun setExpressionAfterEqual(answer: String) {
        // Calculate the values needed to perform the scale and translation animations,
        // accounting for how the scale will affect the final position of the text.
        val expression = getExpressionEditText()
        val result = getResultEditText()
        val displayedAnswer = toDisplayed(answer)
        val resultScale = expression.getVariableTextSize(displayedAnswer) / result.textSize
        val resultTranslationX = (1.0f - resultScale) * (result.width / 2.0f - result.paddingEnd)
        val resultTranslationY = (1.0f - resultScale) *
                (result.height / 2.0f - result.paddingBottom) +
                (expression.bottom - result.bottom) +
                (result.paddingBottom - expression.paddingBottom)
        val formulaTranslationY = -expression.bottom.toFloat()

        // Use a value animator to fade to the final text color over the course of the animation.
        val resultTextColor: Int = result.currentTextColor
        val formulaTextColor: Int = expression.currentTextColor
        val textColorAnimator =
            ValueAnimator.ofObject(ArgbEvaluator(), resultTextColor, formulaTextColor)
        textColorAnimator.addUpdateListener { valueAnimator ->
            result.setTextColor(valueAnimator.animatedValue as Int)
        }
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(
            textColorAnimator,
            ObjectAnimator.ofFloat(result, View.SCALE_X, resultScale),
            ObjectAnimator.ofFloat(result, View.SCALE_Y, resultScale),
            ObjectAnimator.ofFloat(result, View.TRANSLATION_X, resultTranslationX),
            ObjectAnimator.ofFloat(result, View.TRANSLATION_Y, resultTranslationY),
            ObjectAnimator.ofFloat(expression, View.TRANSLATION_Y, formulaTranslationY)
        )
        animatorSet.duration =
            resources.getInteger(android.R.integer.config_mediumAnimTime).toLong()
        animatorSet.interpolator = AccelerateDecelerateInterpolator()
        animatorSet.addListener(object : AnimatorListenerAdapter() {

            override fun onAnimationEnd(animation: Animator) {
                // Reset all of the values modified during the animation.
                result.setTextColor(resultTextColor)
                result.scaleX = 1.0f
                result.scaleY = 1.0f
                result.translationX = 0.0f
                result.translationY = 0.0f
                expression.translationY = 0.0f

                // Finally update the formula to use the current result.
                expression.setText(displayedAnswer)
                result.setText("")
                mCurrentAnimator = null
            }
        })
        mCurrentAnimator = animatorSet
        animatorSet.start()
    }

    private fun setAppTheme() {
        val themeMode = when (getSelectedTheme()) {
            AppTheme.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            AppTheme.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(themeMode)
    }



    private fun getSelectedTheme(): AppTheme {
        val themeName = viewModel.getAppTheme()
        return try {
            AppTheme.valueOf(themeName)
        } catch (_: IllegalArgumentException) {
            AppTheme.SYSTEM_DEFAULT
        }
    }

    private fun getExpressionEditText(): CalculatorEditText {
        return binding.resultPad.expression
    }

    private fun getResultEditText(): CalculatorEditText {
        return binding.resultPad.result
    }

    private fun setExpression(expression: String, cursor: Int = expression.length) {
        with(getExpressionEditText()) {
            setText(toDisplayed(expression))
            setSelection(cursor.coerceIn(0, expression.length))
        }
    }

    private fun editExpression(edit: (ExpressionInput) -> ExpressionInput) {
        val input = toExpressionInput(getExpression(), getExpressionEditText().selectionEnd)
        val edited = edit(input)
        val displayed = formatExpression(edited.expression)
        setExpression(displayed, toDisplayedCursor(displayed, edited.cursor))
    }

    private fun formatExpression(expression: String): String {
        val separator = viewModel.getNumberSeparator()
        if (separator == NumberSeparator.OFF) return expression
        return addNumberSeparator(
            expression = expression,
            isIndian = (separator == NumberSeparator.INDIAN)
        )
    }

    private fun toDisplayed(text: String): String {
        return applyDecimalSeparator(text, viewModel.getDecimalSeparator())
    }

    private fun toInternal(displayed: CharSequence?): String {
        return applyDecimalSeparator(displayed?.toString().orEmpty(), viewModel.getDecimalSeparator())
    }

    private fun setResult(result: String) {
        getResultEditText().setText(toDisplayed(result))
    }

    private fun getExpression(): String {
        return toInternal(binding.resultPad.expression.text).trim()
    }

    private fun getResult(): String {
        return toInternal(binding.resultPad.result.text).trim()
    }

    override fun onStart() {
        super.onStart()
        binding.numPad.decimal.text = toDisplayed(".")
        applyKeepScreenOn()
        applyDefaultKeypad()
        restoreExpression()
    }

    private fun restoreExpression() {
        val saved = viewModel.getSavedExpression()
        val displayed = formatExpression(saved)
        val cursor = savedCursor?.takeIf { it.expression == saved }?.cursor ?: saved.length
        setExpression(displayed, toDisplayedCursor(displayed, cursor))
    }

    private fun applyKeepScreenOn() {
        if (viewModel.getKeepScreenOn()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Only a new default moves the keypad; otherwise it stays the way the user left it. After a
    // rotation the saved state is restored later than this and wins.
    private fun applyDefaultKeypad() {
        val defaultKeypad = viewModel.getDefaultKeypad()
        if (defaultKeypad == appliedDefaultKeypad) return
        appliedDefaultKeypad = defaultKeypad
        binding.keypad?.setExpanded(defaultKeypad == DefaultKeypad.SCIENTIFIC, animate = false)
    }

    override fun onResume() {
        super.onResume()
        // covers coming back from history before onStop() ran
        historyPullDown.reset()
    }

    override fun onStop() {
        super.onStop()
        historyPullDown.reset()
        mCurrentAnimator?.end()
        val input = toExpressionInput(getExpression(), getExpressionEditText().selectionEnd)
        savedCursor = input
        viewModel.saveExpression(input.expression)
    }

    override fun getViewBinding(inflater: LayoutInflater) = ActivityMainBinding.inflate(inflater)
}