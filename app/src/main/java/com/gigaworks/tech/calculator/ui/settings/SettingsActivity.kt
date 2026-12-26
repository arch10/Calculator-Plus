package com.gigaworks.tech.calculator.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import com.gigaworks.tech.calculator.BuildConfig
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivitySettingsBinding
import com.gigaworks.tech.calculator.databinding.PrecisionDialogBinding
import com.gigaworks.tech.calculator.ui.about.AboutActivity
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.main.MainActivity
import com.gigaworks.tech.calculator.ui.main.helper.formatResult
import com.gigaworks.tech.calculator.ui.settings.helper.getString
import com.gigaworks.tech.calculator.ui.settings.viewmodel.SettingsViewModel
import com.gigaworks.tech.calculator.util.ADS_DISABLED
import com.gigaworks.tech.calculator.util.ADS_ENABLED
import com.gigaworks.tech.calculator.util.AccentTheme
import com.gigaworks.tech.calculator.util.AdPlacement
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.CHANGE_ACCENT_COLOR
import com.gigaworks.tech.calculator.util.CHANGE_CLEAR_ON_START
import com.gigaworks.tech.calculator.util.CHANGE_DECIMAL_SEPARATOR
import com.gigaworks.tech.calculator.util.CHANGE_DEFAULT_KEYPAD
import com.gigaworks.tech.calculator.util.CHANGE_DISABLE_ADS
import com.gigaworks.tech.calculator.util.CHANGE_HAPTIC_FEEDBACK
import com.gigaworks.tech.calculator.util.CHANGE_HISTORY_DELETE
import com.gigaworks.tech.calculator.util.CHANGE_KEEP_SCREEN_ON
import com.gigaworks.tech.calculator.util.CHANGE_NUMBER_SEPARATOR
import com.gigaworks.tech.calculator.util.CHANGE_PRECISION
import com.gigaworks.tech.calculator.util.CHANGE_RESULT_FORMAT
import com.gigaworks.tech.calculator.util.CHANGE_SMART_CALCULATION
import com.gigaworks.tech.calculator.util.CHANGE_THEME
import com.gigaworks.tech.calculator.util.HapticFeedback
import com.gigaworks.tech.calculator.util.CLICK_ABOUT
import com.gigaworks.tech.calculator.util.DecimalSeparator
import com.gigaworks.tech.calculator.util.DefaultKeypad
import com.gigaworks.tech.calculator.util.FOLLOW_ME
import com.gigaworks.tech.calculator.util.GoogleMobileAdsConsentManager
import com.gigaworks.tech.calculator.util.HistoryAutoDelete
import com.gigaworks.tech.calculator.util.INLINE_ADS_ENABLED
import com.gigaworks.tech.calculator.util.NumberSeparator
import com.gigaworks.tech.calculator.util.NumberStyle
import com.gigaworks.tech.calculator.util.RATE_APP
import com.gigaworks.tech.calculator.util.REPORT_PROBLEM
import com.gigaworks.tech.calculator.util.ResultFormat
import com.gigaworks.tech.calculator.util.SEND_FEEDBACK
import com.gigaworks.tech.calculator.util.SETTINGS_AD_ID
import com.gigaworks.tech.calculator.util.SETTINGS_INLINE_AD_ID
import com.gigaworks.tech.calculator.util.SHARE_APP
import com.gigaworks.tech.calculator.util.TRIGGER_STORE_FEEDBACK
import com.gigaworks.tech.calculator.util.createInlineAdView
import com.gigaworks.tech.calculator.util.getClassName
import com.gigaworks.tech.calculator.util.logAdSource
import com.gigaworks.tech.calculator.util.logD
import com.gigaworks.tech.calculator.util.logE
import com.gigaworks.tech.calculator.util.performAppHapticFeedback
import com.gigaworks.tech.calculator.util.resolveAdPlacement
import com.gigaworks.tech.calculator.util.visible
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.get
import com.google.firebase.remoteconfig.remoteConfig
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsActivity : BaseActivity<ActivitySettingsBinding>() {

    private val themeItems by lazy {
        arrayOf(
            getString(R.string.system_default),
            getString(R.string.light),
            getString(R.string.dark)
        )
    }

    private val hapticItems by lazy {
        arrayOf("Follow system", "Enabled", "Disabled")
    }

    private val resultFormatNames = mapOf(
        ResultFormat.NORMAL to R.string.format_normal,
        ResultFormat.SCIENTIFIC to R.string.format_scientific,
        ResultFormat.ENGINEERING to R.string.format_engineering,
        ResultFormat.FRACTION to R.string.format_fraction
    )

    private val keypadItems by lazy {
        arrayOf(getString(R.string.keypad_basic), getString(R.string.keypad_scientific))
    }

    private val viewModel by viewModels<SettingsViewModel>()
    private var dialog: AlertDialog? = null
    private lateinit var googleMobileAdsConsentManager: GoogleMobileAdsConsentManager
    private var inlineAdView: AdView? = null

    // Declaring sensorManager
    // and acceleration constants
//    private val sensorManager by lazy { getSystemService(Context.SENSOR_SERVICE) as SensorManager }
//    private var acceleration = 10f
//    private var currentAcceleration = SensorManager.GRAVITY_EARTH
//    private var lastAcceleration = SensorManager.GRAVITY_EARTH

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setSupportActionBar(binding.toolbar)

        setUpView()
        setUpObservables()
        setupEdgeToEdge(
            topInsetsView = binding.appBar,
            bottomInsetsView = binding.root
        )

        // enable Google ads
        enableAds()
    }

    override fun onDestroy() {
        inlineAdView?.destroy()
        inlineAdView = null
        super.onDestroy()
    }

//    private val sensorListener: SensorEventListener = object : SensorEventListener {
//        override fun onSensorChanged(event: SensorEvent) {
//
//            // Fetching x,y,z values
//            val x = event.values[0]
//            val y = event.values[1]
//            val z = event.values[2]
//            lastAcceleration = currentAcceleration
//
//            // Getting current accelerations
//            // with the help of fetched x,y,z values
//            currentAcceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
//            val delta = currentAcceleration - lastAcceleration
//            acceleration = acceleration * 0.9f + delta
//
//            // Display a Toast message if
//            // acceleration value is over 60
//            if (acceleration > 60) {
//                logD("Acceleration: $acceleration")
//                Toast.makeText(applicationContext, "Hidden setting available", Toast.LENGTH_SHORT)
//                    .show()
//                logEvent(HIDDEN_SETTINGS_ENABLED)
//                binding.hiddenSettings.visible(true)
//            }
//        }
//
//        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
//    }
//
//    override fun onResume() {
//        sensorManager.registerListener(
//            sensorListener,
//            sensorManager.getDefaultSensor(
//                Sensor.TYPE_ACCELEROMETER
//            ),
//            SensorManager.SENSOR_DELAY_NORMAL
//        )
//        super.onResume()
//    }
//
//    override fun onPause() {
//        sensorManager.unregisterListener(sensorListener)
//        super.onPause()
//    }

    private fun enableAds() {
        googleMobileAdsConsentManager =
            GoogleMobileAdsConsentManager.getInstance(applicationContext)

//        val allowDisablingAds = Firebase.remoteConfig["allow_disabling_ads"].asBoolean()
//        val localDisableAds = viewModel.getDisableAds()
//        logD("allowDisablingAds=$allowDisablingAds, localDisableAds=$localDisableAds")
//        if (allowDisablingAds && localDisableAds) {
//            logD("disabling ads due to user setting")
//            logEvent(ADS_DISABLED)
//            return
//        }

        //test ad unit id - pass "ca-app-pub-3940256099942544/6300978111" below to enable test ads
        when (val placement = resolveAdPlacement(SETTINGS_INLINE_AD_ID, SETTINGS_AD_ID)) {
            is AdPlacement.Inline -> showInlineAd(placement.adUnitId)
            is AdPlacement.BottomBanner -> showBottomBannerAd(placement.adUnitId)
            is AdPlacement.None -> {
                logD("no ad shown: ${placement.reason}")
                logEvent(ADS_DISABLED) {
                    param("reason", placement.reason)
                }
            }
        }
    }

    private fun showBottomBannerAd(adUnitId: String) {
        if (!googleMobileAdsConsentManager.canRequestAds) {
            return
        }
        binding.profileView.layoutParams = binding.profileView.layoutParams.apply {
            (this as ViewGroup.MarginLayoutParams).bottomMargin =
                resources.getDimensionPixelSize(R.dimen.banner_ad_height)
        }
        binding.adViewContainer.visible(true)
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

    private fun showInlineAd(adUnitId: String) {
        if (!googleMobileAdsConsentManager.canRequestAds) {
            return
        }
        val adView = createInlineAdView(this, adUnitId, getClassName()) {
            binding.inlineAdViewContainer.visible(true)
        }
        binding.inlineAdViewContainer.addView(adView)
        inlineAdView = adView
        logEvent(INLINE_ADS_ENABLED)
    }

    private fun setUpObservables() {
        viewModel.selectedTheme.observe(this) {
            binding.themeSubtitle.text = themeItems[it.ordinal]
        }
        viewModel.smartCalculation.observe(this) {
            binding.smartCalculationSwitch.isChecked = it
        }
        viewModel.numberStyle.observe(this) {
            binding.numberSeparatorSubtitle.text = describeNumberSeparator(it)
            binding.decimalSeparatorSubtitle.text = describeDecimalSeparator(it)
        }
        viewModel.autoDeleteHistory.observe(this) {
            binding.deleteHistorySubtitle.text = it.getString()
        }
        viewModel.resultFormat.observe(this) {
            binding.resultFormatSubtitle.setText(resultFormatNames.getValue(it))
        }
        viewModel.precision.observe(this) {
            val precisionSubtitle = "${getString(R.string.precision)}: $it"
            binding.precisionSubtitle.text = precisionSubtitle
        }
        viewModel.accentTheme.observe(this) {
            binding.colorSubtitle.text = it.label
        }
        viewModel.disableAds.observe(this) {
            binding.disableAdsSwitch.isChecked = it
        }
        viewModel.keepScreenOn.observe(this) {
            binding.keepScreenOnSwitch.isChecked = it
        }
        viewModel.clearOnStart.observe(this) {
            binding.clearOnStartSwitch.isChecked = it
        }
        viewModel.defaultKeypad.observe(this) {
            binding.defaultKeypadSubtitle.text = keypadItems[it.ordinal]
        }
        viewModel.hapticFeedback.observe(this) {
            binding.hapticFeedbackSubtitle.text = hapticItems[it.ordinal]
        }
    }

    private fun setUpView() {
        if (viewModel.shouldAskUserRating()) {
            logEvent(TRIGGER_STORE_FEEDBACK)
            askUserRating()
        }

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.colorCard.setOnClickListener {
            showAccentSheet(this, viewModel.accentTheme.value ?: AccentTheme.BLUE, ::applyAccent)
        }

        val appVersion = "${getString(R.string.version)}: ${BuildConfig.VERSION_NAME}"
        binding.aboutSubtitle.text = appVersion

        binding.hapticCard.setOnClickListener {
            var selectedHaptic = viewModel.hapticFeedback.value!!
            dialog = MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.choose_haptic_feedback))
                .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                    viewModel.setHapticFeedback(selectedHaptic)
                    logEvent(CHANGE_HAPTIC_FEEDBACK, bundleOf("value" to selectedHaptic.name))
                    dialog.dismiss()
                }
                .setSingleChoiceItems(
                    hapticItems,
                    viewModel.hapticFeedback.value!!.ordinal
                ) { _, which ->
                    selectedHaptic = HapticFeedback.entries.find { it.ordinal == which }
                        ?: HapticFeedback.FOLLOW_SYSTEM
                }
                .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                    dialog.dismiss()
                }.show()
        }

        binding.themeCard.setOnClickListener {
            var selectedThemeChoice = viewModel.selectedTheme.value!!.ordinal
            dialog = MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.choose_theme))
                .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                    viewModel.changeTheme(selectedThemeChoice)
                    val themeName = viewModel.getAppThemeByOrdinal(selectedThemeChoice)
                    logEvent(CHANGE_THEME, bundleOf("value" to themeName))
                    dialog.dismiss()
                }
                .setSingleChoiceItems(
                    themeItems,
                    viewModel.selectedTheme.value!!.ordinal
                ) { _, which ->
                    selectedThemeChoice = which
                }
                .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                    dialog.dismiss()
                }.show()
        }

        binding.smartCalculationCard.setOnClickListener {
            val currentValue = viewModel.getSmartCalculation()
            logEvent(CHANGE_SMART_CALCULATION, bundleOf("value" to !currentValue))
            viewModel.setSmartCalculation(!currentValue)
        }
        binding.smartCalculationSwitch.setOnCheckedChangeListener { _, isChecked ->
            logEvent(CHANGE_SMART_CALCULATION, bundleOf("value" to isChecked))
            viewModel.setSmartCalculation(isChecked)
        }

        binding.numberSeparatorCard.setOnClickListener {
            val style = viewModel.getNumberStyle()
            showChoiceDialog(
                R.string.number_separator,
                NumberSeparator.entries
                    .map { describeNumberSeparator(style.copy(numberSeparator = it)) }
                    .toTypedArray(),
                style.numberSeparator.ordinal
            ) {
                val numberSeparator = NumberSeparator.entries[it]
                viewModel.setNumberSeparator(numberSeparator)
                logEvent(CHANGE_NUMBER_SEPARATOR, bundleOf("value" to numberSeparator.name))
            }
        }

        binding.decimalSeparatorCard.setOnClickListener {
            val style = viewModel.getNumberStyle()
            showChoiceDialog(
                R.string.decimal_separator,
                DecimalSeparator.entries
                    .map { describeDecimalSeparator(style.copy(decimalSeparator = it)) }
                    .toTypedArray(),
                style.decimalSeparator.ordinal
            ) {
                val decimalSeparator = DecimalSeparator.entries[it]
                viewModel.setDecimalSeparator(decimalSeparator)
                logEvent(CHANGE_DECIMAL_SEPARATOR, bundleOf("value" to decimalSeparator.name))
            }
        }

        binding.resultFormatCard.setOnClickListener {
            showChoiceDialog(
                R.string.result_format,
                ResultFormat.entries.map(::describeResultFormat).toTypedArray(),
                viewModel.resultFormat.value?.ordinal ?: 0
            ) {
                val resultFormat = ResultFormat.entries[it]
                viewModel.setResultFormat(resultFormat)
                logEvent(CHANGE_RESULT_FORMAT, bundleOf("value" to resultFormat.name))
            }
        }

        binding.clearOnStartCard.setOnClickListener { binding.clearOnStartSwitch.toggle() }
        binding.clearOnStartSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked == viewModel.clearOnStart.value) return@setOnCheckedChangeListener
            viewModel.setClearOnStart(isChecked)
            logEvent(CHANGE_CLEAR_ON_START, bundleOf("value" to isChecked))
        }

        binding.keepScreenOnCard.setOnClickListener { binding.keepScreenOnSwitch.toggle() }
        binding.keepScreenOnSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked == viewModel.keepScreenOn.value) return@setOnCheckedChangeListener
            viewModel.setKeepScreenOn(isChecked)
            logEvent(CHANGE_KEEP_SCREEN_ON, bundleOf("value" to isChecked))
        }

        val hasCollapsibleKeypad = resources.getBoolean(R.bool.has_collapsible_keypad)
        binding.defaultKeypadCard.visible(hasCollapsibleKeypad)
        binding.defaultKeypadDivider.visible(hasCollapsibleKeypad)
        binding.defaultKeypadCard.setOnClickListener {
            showChoiceDialog(
                R.string.default_keypad,
                keypadItems,
                viewModel.defaultKeypad.value?.ordinal ?: 0
            ) {
                val defaultKeypad = DefaultKeypad.entries[it]
                viewModel.setDefaultKeypad(defaultKeypad)
                logEvent(CHANGE_DEFAULT_KEYPAD, bundleOf("value" to defaultKeypad.name))
            }
        }

        binding.deleteHistoryCard.setOnClickListener {
            var deleteHistory = viewModel.getAutoDeleteHistory()
            val list =
                HistoryAutoDelete.entries.map { it.getString() }.toTypedArray()
            dialog = MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.delete_history))
                .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                    viewModel.setAutoDeleteHistory(deleteHistory)
                    logEvent(CHANGE_HISTORY_DELETE, bundleOf("value" to deleteHistory.days))
                    dialog.dismiss()
                }
                .setSingleChoiceItems(
                    list,
                    viewModel.autoDeleteHistory.value!!.ordinal
                ) { _, which ->
                    deleteHistory = HistoryAutoDelete.entries.find { it.ordinal == which }
                        ?: HistoryAutoDelete.NEVER
                }
                .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                    dialog.dismiss()
                }.show()
        }

        binding.precisionCard.setOnClickListener {
            val precision = viewModel.getAnswerPrecision()
            val precisionDialogLayout = PrecisionDialogBinding.inflate(layoutInflater, null, false)
            precisionDialogLayout.precisionSlider.value = precision.toFloat()
            precisionDialogLayout.precisionSlider.addOnChangeListener { slider, _, _ ->
                slider.performAppHapticFeedback(viewModel.getHapticFeedback())
            }
            dialog = MaterialAlertDialogBuilder(this)
                .setView(precisionDialogLayout.root)
                .setTitle(getString(R.string.set_answer_precision))
                .setMessage("${getString(R.string.current_precision)}: $precision")
                .setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                    val newPrecision = precisionDialogLayout.precisionSlider.value.toInt()
                    viewModel.setAnswerPrecision(newPrecision)
                    logEvent(CHANGE_PRECISION, bundleOf("value" to newPrecision))
                    dialog.dismiss()
                }
                .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                    dialog.dismiss()
                }.show()
        }

        binding.shareCard.setOnClickListener {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                val msg = StringBuilder()
                msg.append("Hey,\n\n")
                msg.append("Calculator Plus is a Smart, Reliable and Light weight app that I often use.")
                msg.append(" It is free and has no Ads whatsoever.\n\n")
                msg.append("Download it from $DOWNLOAD_LINK")
                putExtra(Intent.EXTRA_TEXT, msg.toString())
            }
            logEvent(SHARE_APP)
            startActivity(Intent.createChooser(intent, getString(R.string.choose)))
        }

        binding.bugCard.setOnClickListener {
            logEvent(REPORT_PROBLEM)
            startActivity(Intent(Intent.ACTION_VIEW).apply { data = Uri.parse(REPORT_BUG_LINK) })
        }

        binding.rateCard.setOnClickListener {
            logEvent(RATE_APP)
            startActivity(Intent(Intent.ACTION_VIEW).apply { data = Uri.parse(APP_STORE_LINK) })
        }

        binding.contactCard.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                val body = StringBuilder()
                body.append("\n")
                body.append("-----------------------------------------\n")
                body.append("App version: ${BuildConfig.VERSION_NAME}\n")
                body.append("Device: ${Build.MANUFACTURER} - ${Build.MODEL} (${Build.DEVICE})\n")
                body.append("Screen density: ${resources.displayMetrics.densityDpi}\n")
                body.append("-----------------------------------------\n\n")
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(MAILING_ADDRESS))
                putExtra(
                    Intent.EXTRA_SUBJECT, "Calculator Plus Feedback"
                )
                putExtra(Intent.EXTRA_TEXT, body.toString())
            }
            if (intent.resolveActivity(packageManager) != null) {
                logEvent(SEND_FEEDBACK)
                startActivity(intent)
            }
        }

        binding.followCard.setOnClickListener {
            logEvent(FOLLOW_ME)
            startActivity(Intent(Intent.ACTION_VIEW).apply { data = Uri.parse(FOLLOW_LINK) })
        }

        binding.aboutCard.setOnClickListener {
            logEvent(CLICK_ABOUT)
            startActivity(Intent(this, AboutActivity::class.java))
        }

        binding.disableAdsCard.setOnClickListener {
            val currentValue = viewModel.disableAds.value!!
            logEvent(CHANGE_DISABLE_ADS, bundleOf("value" to currentValue))
            viewModel.setDisableAds(!currentValue)
        }

        binding.disableAdsSwitch.setOnCheckedChangeListener { _, isChecked ->
            logEvent(CHANGE_DISABLE_ADS, bundleOf("value" to isChecked))
            viewModel.setDisableAds(isChecked)
        }
    }

    private fun describeNumberSeparator(style: NumberStyle): String {
        val example = style.toDisplayed(style.group(NUMBER_SEPARATOR_EXAMPLE))
        return when (style.numberSeparator) {
            NumberSeparator.OFF -> "${getString(R.string.number_separator_none)} ($example)"
            NumberSeparator.INDIAN -> "$example (${getString(R.string.number_separator_indian)})"
            else -> example
        }
    }

    private fun describeDecimalSeparator(style: NumberStyle): String {
        val name = when (style.decimalSeparator) {
            DecimalSeparator.POINT -> R.string.decimal_point
            DecimalSeparator.COMMA -> R.string.decimal_comma
        }
        val example = style.toDisplayed(style.group(DECIMAL_SEPARATOR_EXAMPLE))
        return "${getString(name)} ($example)"
    }

    private fun describeResultFormat(resultFormat: ResultFormat): String {
        val example = viewModel.getNumberStyle().toDisplayed(
            formatResult(RESULT_FORMAT_EXAMPLE, viewModel.getAnswerPrecision(), resultFormat)
        )
        return "${getString(resultFormatNames.getValue(resultFormat))} ($example)"
    }

    private fun showChoiceDialog(
        @StringRes title: Int,
        items: Array<String>,
        selected: Int,
        onConfirm: (index: Int) -> Unit
    ) {
        var choice = selected
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setSingleChoiceItems(items, selected) { _, which -> choice = which }
            .setPositiveButton(R.string.ok) { _, _ -> onConfirm(choice) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun applyAccent(accent: AccentTheme) {
        viewModel.setAccentTheme(accent)
        logEvent(CHANGE_ACCENT_COLOR, bundleOf("value" to accent.name))
        val intent = arrayOfNulls<Intent>(2)
        intent[1] = Intent(this, SettingsActivity::class.java)
        intent[0] = Intent(
            this,
            MainActivity::class.java
        ).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivities(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        } else {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        finish()
    }

    private fun askUserRating() {
        val manager = ReviewManagerFactory.create(this)
        val request = manager.requestReviewFlow()
        request.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val reviewInfo = task.result
                val flow = manager.launchReviewFlow(this, reviewInfo)
                flow.addOnCompleteListener { flowTask ->
                    if (flowTask.isComplete) {
                        logD("Review process complete")
                    }
                }
            } else {
                logE("Failed to initiate user review. ${task.exception?.message}")
            }
        }
    }


    override fun getViewBinding(inflater: LayoutInflater) =
        ActivitySettingsBinding.inflate(inflater)

    companion object {
        private const val RESULT_FORMAT_EXAMPLE = "12345.5"

        // Long enough to tell the Indian grouping apart.
        private const val NUMBER_SEPARATOR_EXAMPLE = "1234567.89"
        private const val DECIMAL_SEPARATOR_EXAMPLE = "1234.56"
        const val DOWNLOAD_LINK =
            "https://play.google.com/store/apps/details?id=com.gigaworks.tech.calculator"
        const val REPORT_BUG_LINK =
            "https://github.com/arch10/Calculator-Plus/issues/new?assignees=&labels=&template=bug_report.md"
        const val APP_STORE_LINK =
            "https://play.google.com/store/apps/details?id=com.gigaworks.tech.calculator"
        const val MAILING_ADDRESS = "arch1824@gmail.com"
        const val FOLLOW_LINK = "https://twitter.com/arch1006"
    }
}