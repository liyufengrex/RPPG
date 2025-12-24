package com.ai.common.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ai.common.LocalColors

@Composable
fun CommonConfirmDialog(
    text: String = "",
    cancelText: String = "取消",
    confirmText: String = "确定",
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    backCancelAble: Boolean = false,
    outCancelAble: Boolean = false
) {

    val jiaLeColors = LocalColors.current
    Dialog(
        onDismissRequest = onDismiss, properties = DialogProperties(
            dismissOnBackPress = backCancelAble, dismissOnClickOutside = outCancelAble
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 0.5.dp, // 描边宽度
                    color = jiaLeColors.basic_color_line_bfbfbf_bfbfbf, // 描边颜色
                    shape = RoundedCornerShape(12.dp) // 与 Card 的 shape 一致
                ),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.W500,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 32.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(60.dp)
                ) {
                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = jiaLeColors.basic_color_line_bfbfbf_bfbfbf,
                            contentColor = jiaLeColors.basic_color_txt_ffffff_000000
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text(
                            text = cancelText,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                fontSize = 19.sp,
                                lineHeight = 19.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                    GradientButton(
                        text = confirmText,
                        onClick = onConfirm,
                        height = 40,
                        textSize = 19,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * 预览弹窗效果
 */
@Preview(showBackground = true)
@Composable
fun SaveSettingDialogPreview() {
    var show by remember { mutableStateOf(true) }
    if (show) {
        CommonConfirmDialog(
            onCancel = { show = false },
            onConfirm = { show = false },
            onDismiss = {})
    }
}