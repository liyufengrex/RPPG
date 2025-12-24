package com.ai.common

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ai.common.theme.*

data class CusColors(
    val basic_color_txt_000000_ffffff: Color = basic_color_000000,
    val basic_color_txt_333333_ffffff: Color = basic_color_333333,
    val basic_color_txt_878787_ffffff: Color = basic_color_878787,
    val basic_color_bg_ffffff_000000: Color = basic_color_FFFFFF,
    val basic_color_bg_ffffff_424242: Color = basic_color_FFFFFF,
    val basic_color_bg_ffffff_eeeeee: Color = basic_color_FFFFFF,
    val basic_color_bg_a5a5a5_eeeeee: Color = basic_color_a5a5a5,
    val basic_color_bg_e1e1e1_eeeeee: Color = basic_color_e1e1e1,
    val basic_color_bg_d1d1d1_eeeeee: Color = basic_color_d1d1d1,
    val basic_color_line_a4a4a4_000000: Color = basic_color_a4a4a4,
    val basic_color_eeeeee_eeeeee: Color = basic_color_EEEEEE,
    val basic_color_primary_355cff: Color = basic_color_355CFF,
    val basic_color_bg_f7f7f7_000000: Color = basic_color_F7F7F7,
    val basic_color_bg_f5f5f5_000000: Color = basic_color_F5F5F5,
    val basic_color_txt_939393_ffffff: Color = basic_color_939393,
    val basic_color_line_bfbfbf_bfbfbf: Color = basic_color_BFBFBF,
    val basic_color_txt_ffffff_000000: Color = basic_color_FFFFFF,
    val basic_color_txt_c0c0c0_ffffff: Color = basic_color_C0C0C0,
    val basic_color_txt_636363_ffffff: Color = basic_color_636363,
    val basic_color_bg_33CCCCCC: Color = basic_color_33CCCCCC,
)

val LocalColors = compositionLocalOf { lightColors }

val lightColors = CusColors(
    basic_color_txt_878787_ffffff = basic_color_878787,
    basic_color_bg_e1e1e1_eeeeee = basic_color_e1e1e1,
    basic_color_bg_d1d1d1_eeeeee = basic_color_d1d1d1,
    basic_color_bg_a5a5a5_eeeeee = basic_color_a5a5a5,
    basic_color_bg_f7f7f7_000000 = basic_color_f7f7f7,
    basic_color_txt_000000_ffffff = basic_color_000000,
    basic_color_txt_333333_ffffff = basic_color_333333,
    basic_color_eeeeee_eeeeee = basic_color_EEEEEE,
    basic_color_bg_ffffff_eeeeee = basic_color_FFFFFF
)