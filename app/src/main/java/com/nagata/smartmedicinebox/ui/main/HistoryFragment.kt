package com.nagata.smartmedicinebox.ui.main

import android.app.Dialog
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.button.MaterialButton
import com.nagata.smartmedicinebox.R
import com.nagata.smartmedicinebox.databinding.FragmentHistoryBinding
import com.nagata.smartmedicinebox.model.HistoryEntry
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import com.nagata.smartmedicinebox.util.TimeUtils

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = HistoryAdapter { entry, bitmap ->
            if (bitmap != null) {
                showPhotoZoomDialog(entry, bitmap)
            }
        }
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        viewModel.startObservingIfNeeded()
        viewModel.history.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.tvEmptyHistory.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showPhotoZoomDialog(entry: HistoryEntry, bitmap: Bitmap) {
        val ctx = requireContext()
        val dialog = Dialog(ctx)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card_white)
            setPadding(40, 40, 40, 40)
        }

        val title = TextView(ctx).apply {
            text = "${entry.medName} • ${TimeUtils.formatEpochToDisplay(entry.timestamp)}"
            textSize = 18f
            setTextColor(ctx.getColor(R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        container.addView(title)

        val imageView = ImageView(ctx).apply {
            setImageBitmap(bitmap)
            adjustViewBounds = true
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                720
            ).apply {
                topMargin = 24
            }
            layoutParams = lp
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        container.addView(imageView)

        val closeBtn = MaterialButton(ctx).apply {
            text = "Tutup"
            textSize = 18f
            minimumHeight = 140
            setBackgroundColor(ctx.getColor(R.color.primary_teal))
            setTextColor(ctx.getColor(R.color.white))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 28
            }
            layoutParams = lp
            setOnClickListener { dialog.dismiss() }
        }
        container.addView(closeBtn)

        dialog.setContentView(container)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
