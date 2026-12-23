package com.ifishy.ui.fragment.date

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.ifishy.R
import java.time.LocalDate
import java.util.Calendar


class DatePickerFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {

        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val dialog = DatePickerDialog(
            requireContext(),
            R.style.DatePickerDialogTheme,
            { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = LocalDate.of(
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                ).toString()
                parentFragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(DATE_KEY to formattedDate)
                )
            },
            year,
            month,
            day
        )

        return dialog
    }

    companion object {
        const val REQUEST_KEY = "date_picker_request"
        const val DATE_KEY = "selected_date"
    }
}
