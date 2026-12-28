package com.gigaworks.tech.calculator.ui.tools

import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import androidx.activity.viewModels
import androidx.annotation.PluralsRes
import com.gigaworks.tech.calculator.R
import com.gigaworks.tech.calculator.databinding.ActivityDateDifferenceBinding
import com.gigaworks.tech.calculator.databinding.ToolDateBinding
import com.gigaworks.tech.calculator.ui.base.BaseActivity
import com.gigaworks.tech.calculator.ui.main.showCopyAndPasteMenu
import com.gigaworks.tech.calculator.ui.tools.helper.getDateDifference
import com.gigaworks.tech.calculator.ui.tools.viewmodel.DateDifferenceViewModel
import com.gigaworks.tech.calculator.ui.view.applyScreenInsets
import com.gigaworks.tech.calculator.util.COPY_CALCULATION
import com.gigaworks.tech.calculator.util.copyCalculation
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@AndroidEntryPoint
class DateDifferenceActivity : BaseActivity<ActivityDateDifferenceBinding>() {

    private val viewModel by viewModels<DateDifferenceViewModel>()

    private val dateFormat by lazy {
        val locale = Locale.getDefault()
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMMyyyy")
        SimpleDateFormat(pattern, locale).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyScreenInsets(binding.root, binding.appBar)
        binding.toolbar.setNavigationOnClickListener { finish() }
        setupDate(binding.start, R.string.start_date, viewModel::setStart) { viewModel.start.value }
        setupDate(binding.end, R.string.end_date, viewModel::setEnd) { viewModel.end.value }
        binding.result.label.setText(R.string.result_difference)
        binding.result.firstLabel.setText(R.string.result_in_months)
        binding.result.secondLabel.setText(R.string.result_in_weeks)
        binding.result.value.setOnLongClickListener { view ->
            showCopyAndPasteMenu(view, onCopy = {
                copyCalculation(getTotalDays().toString(), viewModel.numberStyle)
                logEvent(COPY_CALCULATION)
            })
        }
        viewModel.start.observe(this) { showDates() }
        viewModel.end.observe(this) { showDates() }
    }

    private fun setupDate(
        card: ToolDateBinding,
        label: Int,
        onPick: (Long) -> Unit,
        getDate: () -> Long?
    ) {
        val tag = resources.getResourceEntryName(label)
        card.label.setText(label)
        card.root.setOnClickListener {
            if (supportFragmentManager.findFragmentByTag(tag) != null) return@setOnClickListener
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(label)
                .setSelection(getDate())
                .build()
            picker.addOnPositiveButtonClickListener(onPick)
            picker.show(supportFragmentManager, tag)
        }
        // a picker that is still open after a rotation has lost its listener
        @Suppress("UNCHECKED_CAST")
        val openPicker = supportFragmentManager.findFragmentByTag(tag) as? MaterialDatePicker<Long>
        openPicker?.addOnPositiveButtonClickListener(onPick)
    }

    private fun getTotalDays(): Int {
        val start = viewModel.start.value ?: return 0
        val end = viewModel.end.value ?: return 0
        return getDateDifference(start, end).totalDays
    }

    private fun showDates() {
        val start = viewModel.start.value ?: return
        val end = viewModel.end.value ?: return
        val difference = getDateDifference(start, end)
        binding.start.value.text = dateFormat.format(Date(start))
        binding.end.value.text = dateFormat.format(Date(end))
        with(binding.result) {
            value.text = count(R.plurals.days, difference.totalDays)
            firstValue.text = join(
                R.plurals.years to difference.years,
                R.plurals.months to difference.months,
                R.plurals.days to difference.days
            )
            secondValue.text = join(
                R.plurals.weeks to difference.totalDays / DAYS_PER_WEEK,
                R.plurals.days to difference.totalDays % DAYS_PER_WEEK
            )
        }
    }

    /** Leaves out what is 0, unless everything is. */
    private fun join(vararg parts: Pair<Int, Int>): String {
        val shown = parts.filter { (_, amount) -> amount > 0 }.ifEmpty { listOf(parts.last()) }
        return shown.joinToString { (unit, amount) -> count(unit, amount) }
    }

    private fun count(@PluralsRes unit: Int, amount: Int): String {
        val number = viewModel.numberStyle.group(amount.toString())
        return resources.getQuantityString(unit, amount, viewModel.numberStyle.toDisplayed(number))
    }

    override fun getViewBinding(inflater: LayoutInflater) =
        ActivityDateDifferenceBinding.inflate(inflater)

    companion object {
        private const val DAYS_PER_WEEK = 7
    }
}
