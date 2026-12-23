package com.sarotech.launcher.data

import android.graphics.drawable.Drawable

data class AppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable? = null,
    val customSaturation: Float? = null,
    val customLabel: String? = null
)
