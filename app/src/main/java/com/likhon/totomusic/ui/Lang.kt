package com.likhon.totomusic.ui

import androidx.compose.runtime.Composable

/** English-only UI. Kept as a tiny shim so existing tr() call sites stay valid. */
@Composable
fun tr(en: String): String = en
