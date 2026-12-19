package com.rajatxo.koma.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Wide landscape windows (tablets/foldables, not phones) get a two-pane timer. */
fun komaIsLandscape(w: Dp, h: Dp) = w >= 600.dp && w > h * 1.2f

/**
 * Width used for Koma's proportional sizing. On phones it is the screen width
 * (unchanged); on short/wide windows it is capped by height so art and type
 * scale with the shorter side instead of blowing out to the full width.
 * In landscape it is sized to the left pane so the watch fills that pane.
 */
fun komaDesignWidth(w: Dp, h: Dp): Dp =
    if (komaIsLandscape(w, h)) minOf(w * 0.52f, h * 0.86f) else minOf(w, h * 0.60f)
