package com.gigaworks.tech.calculator.ui.base

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewbinding.ViewBinding
import com.gigaworks.tech.calculator.util.AccentTheme
import com.gigaworks.tech.calculator.util.AppPreference
import com.gigaworks.tech.calculator.util.OPEN_SHORTCUT
import com.gigaworks.tech.calculator.util.getAccentTheme
import com.google.android.material.color.DynamicColors
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ParametersBuilder
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import javax.annotation.Nullable

abstract class BaseActivity<B : ViewBinding> : AppCompatActivity() {
    private var _binding: B? = null
    protected lateinit var binding: B
        private set
    private lateinit var firebaseAnalytics: FirebaseAnalytics

    override fun onCreate(savedInstanceState: Bundle?) {
        // setTheme() must run before super.onCreate() — theme is applied before setContentView().
        // DynamicColors must be applied after setTheme() but before super.onCreate();
        // anywhere else and the first frame draws with the wrong palette.
        val appPreference = AppPreference(this)
        val defaultAccent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AccentTheme.DYNAMIC.name else AccentTheme.BLUE.name
        val accentTheme = appPreference.getStringPreference(AppPreference.ACCENT_THEME, defaultAccent)
        setTheme(getAccentTheme(accentTheme))
        if (accentTheme == AccentTheme.DYNAMIC.name && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            DynamicColors.applyToActivityIfAvailable(this)
        }

        super.onCreate(savedInstanceState)
        binding = getViewBinding(layoutInflater)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(binding.root)
        firebaseAnalytics = Firebase.analytics
        if (savedInstanceState == null) logShortcut()
    }

    private fun logShortcut() {
        val shortcut = intent.getStringExtra(EXTRA_SHORTCUT) ?: return
        logEvent(OPEN_SHORTCUT) { param("shortcut", shortcut) }
    }

    fun setupActionBar(toolbar: Toolbar, title: String = "", onBackIconClick: (View) -> Unit = {}) {
        setSupportActionBar(toolbar)
        toolbar.apply {
            setTitle(title)
            setNavigationOnClickListener(onBackIconClick)
        }
    }

    protected fun logEvent(eventName: String, @Nullable bundle: Bundle? = null) {
        firebaseAnalytics.logEvent(eventName, bundle)
    }

    protected fun logEvent(eventName: String, block: ParametersBuilder.() -> Unit) {
        firebaseAnalytics.logEvent(eventName, block)
    }

    /**
     * Sets up edge-to-edge display with proper window insets handling.
     * 
     * @param topInsetsView View to receive top insets (status bar clearance). If null, no top insets applied.
     * @param bottomInsetsView View to receive bottom insets (navigation bar clearance). If null, no bottom insets applied.
     * @param applyToRoot If true, applies both top and bottom insets to the root view. Overrides individual view parameters.
     */
    protected fun setupEdgeToEdge(
        topInsetsView: View? = null,
        bottomInsetsView: View? = null,
        applyToRoot: Boolean = false
    ) {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            
            if (applyToRoot) {
                // Apply both top and bottom insets to root view
                binding.root.setPadding(
                    binding.root.paddingLeft,
                    insets.top,
                    binding.root.paddingRight,
                    insets.bottom
                )
            } else {
                // Apply top insets to specified view
                topInsetsView?.setPadding(
                    topInsetsView.paddingLeft,
                    insets.top,
                    topInsetsView.paddingRight,
                    topInsetsView.paddingBottom
                )
                
                // Apply bottom insets to specified view
                bottomInsetsView?.setPadding(
                    bottomInsetsView.paddingLeft,
                    bottomInsetsView.paddingTop,
                    bottomInsetsView.paddingRight,
                    insets.bottom
                )
            }
            
            WindowInsetsCompat.CONSUMED
        }
    }

    abstract fun getViewBinding(inflater: LayoutInflater): B

    companion object {
        /** Set in shortcuts.xml. */
        private const val EXTRA_SHORTCUT = "shortcut"
    }

}