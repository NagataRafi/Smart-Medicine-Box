package com.nagata.smartmedicinebox.util

import android.content.Context
import androidx.core.content.ContextCompat
import com.nagata.smartmedicinebox.R

data class SlotStyle(
    val slot: Int,
    val colorName: String,
    val defaultMedName: String,
    val mainColorRes: Int,
    val bgColorRes: Int,
    val textColorRes: Int
)

object SlotHelper {
    private val styles = mapOf(
        1 to SlotStyle(1, "Merah", "Amlodipine", R.color.slot_1_red, R.color.slot_1_red_bg, R.color.slot_1_red_text),
        2 to SlotStyle(2, "Biru", "Captopril", R.color.slot_2_blue, R.color.slot_2_blue_bg, R.color.slot_2_blue_text),
        3 to SlotStyle(3, "Kuning", "Lisinopril", R.color.slot_3_yellow, R.color.slot_3_yellow_bg, R.color.slot_3_yellow_text),
        4 to SlotStyle(4, "Ungu", "Valsartan", R.color.slot_4_purple, R.color.slot_4_purple_bg, R.color.slot_4_purple_text),
        5 to SlotStyle(5, "Hijau", "Bisoprolol", R.color.slot_5_green, R.color.slot_5_green_bg, R.color.slot_5_green_text),
        6 to SlotStyle(6, "Oranye", "Hydrochlorothiazide", R.color.slot_6_orange, R.color.slot_6_orange_bg, R.color.slot_6_orange_text)
    )

    fun getStyle(slot: Int): SlotStyle = styles[slot.coerceIn(1, 6)] ?: styles.getValue(1)

    fun getMainColor(context: Context, slot: Int): Int =
        ContextCompat.getColor(context, getStyle(slot).mainColorRes)

    fun getBgColor(context: Context, slot: Int): Int =
        ContextCompat.getColor(context, getStyle(slot).bgColorRes)

    fun getTextColor(context: Context, slot: Int): Int =
        ContextCompat.getColor(context, getStyle(slot).textColorRes)
}
