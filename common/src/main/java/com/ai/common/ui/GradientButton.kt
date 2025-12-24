package com.ai.common.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GradientButton(
    modifier: Modifier = Modifier,
    text: String = "确认",
    onClick: () -> Unit,
    height: Int = 60,
    textSize: Int = 18,
    enabled: Boolean = true
) {

    var width by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(height.dp))
            .height(height.dp)
            .onSizeChanged { width = it.width }
            .drawWithCache {
                val startX = width * 0.5f
                val endX = width.toFloat()
                val gradient = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF4377EC), Color(0xFF63E585)),
                    startX = startX,
                    endX = endX
                )
                onDrawBehind {
                    drawRect(brush = gradient, alpha = if (enabled) 1f else 0.5f)
                }
            }
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled) {
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = textSize.sp,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Preview
@Composable
fun GradientButtonPreview() {
    GradientButton(
        text = "",
        onClick = {},
        modifier = Modifier.width(200.dp),
        enabled = true
    )
}