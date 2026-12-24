package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R

object MediaDrawableMapper {
    @DrawableRes
    fun resolve(key: String): Int? = when (key) {
        "kmp" -> R.drawable.img_feed_kmp_banner_1798092138857
        "workspace" -> R.drawable.img_feed_dev_workspace_1798092140775
        "network" -> R.drawable.img_feed_network_nodes_1798092139024
        "bg_pattern" -> R.drawable.img_tygram_bg_pattern_1798092136530
        else -> null
    }
}
