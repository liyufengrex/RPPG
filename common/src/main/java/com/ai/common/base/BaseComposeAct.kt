package com.ai.common.base

import android.os.Bundle
import android.view.View
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

abstract class BaseComposeAct : BaseLibAct() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(
            window, true
        )
        window.statusBarColor = Color.Transparent.toArgb()
        val contentView = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(contentView) { v, insets ->
            val navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            if (navBarHeight > 60) {
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.updatePadding(
                    left = systemBars.left,
                    top = 0,
                    right = systemBars.right,
                    bottom = systemBars.bottom
                )
            }
            insets
        }
        WindowCompat.getInsetsController(
            window, window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
        }
    }
}