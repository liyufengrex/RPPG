package com.ai.rex.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker.FaceLandmarkerOptions

class FaceAnalyzer(
    context: Context,
    private val onRgbExtracted: (Float, Float, Float) -> Unit,
    private val onFaceDetected: (Boolean) -> Unit
) : ImageAnalysis.Analyzer {

    private var faceLandmarker: FaceLandmarker? = null
    private var frameCounter = 0
    private var cachedRoi: Rect? = null
    private val detectInterval = 15 // Run detection every 15 frames (~0.5s at 30fps)

    init {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("face_landmarker.task") // 确保 assets 目录下有此模型文件
                .build()

            val options = FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE) // 使用同步模式
                .setNumFaces(1)
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (faceLandmarker == null) {
            imageProxy.close()
            return
        }

        // 将 ImageProxy 转换为 Bitmap
        // 注意：toBitmap() 会处理 YUV 转换和旋转，但频繁创建 Bitmap 会引起 GC 抖动。
        // 生产环境中建议使用 Allocation/RenderScript 或 JNI 进行高效转换。
        val bitmap = try {
            imageProxy.toBitmap()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }

        if (bitmap == null) {
            imageProxy.close()
            return
        }

        try {
            frameCounter++
            var shouldDetect = frameCounter % detectInterval == 0 || cachedRoi == null

            // If we have a cached ROI, check if it's still valid (in bounds)
            if (!shouldDetect && cachedRoi != null) {
                val roi = cachedRoi!!
                if (roi.left < 0 || roi.top < 0 || roi.right > bitmap.width || roi.bottom > bitmap.height) {
                    shouldDetect = true
                }
            }

            if (shouldDetect) {
                val mpImage = BitmapImageBuilder(bitmap).build()
                val result = faceLandmarker?.detect(mpImage)

                if (result != null && result.faceLandmarks().isNotEmpty()) {
                    onFaceDetected(true)
                    val landmarks = result.faceLandmarks()[0]
                    
                    // 提取 ROI (感兴趣区域) - 这里取额头中心
                    // Landmark 10: 额头顶部中心
                    // Landmark 109: 左额角
                    // Landmark 338: 右额角
                    
                    val width = bitmap.width
                    val height = bitmap.height
                    
                    val center = landmarks[10]
                    val cx = (center.x() * width).toInt()
                    val cy = (center.y() * height).toInt()
                    
                    // 估算 ROI 大小：两额角距离的 20%
                    val leftTemple = landmarks[109]
                    val rightTemple = landmarks[338]
                    val faceWidth = ((rightTemple.x() - leftTemple.x()) * width)
                    
                    val roiSize = (faceWidth * 0.2f).toInt().coerceAtLeast(10)
                    val halfSize = roiSize / 2
                    
                    val startX = (cx - halfSize).coerceIn(0, width - 1)
                    val startY = (cy - halfSize).coerceIn(0, height - 1)
                    val endX = (cx + halfSize).coerceIn(0, width - 1)
                    val endY = (cy + halfSize).coerceIn(0, height - 1)
                    
                    if (endX > startX && endY > startY) {
                        cachedRoi = Rect(startX, startY, endX, endY)
                    } else {
                        cachedRoi = null
                    }
                } else {
                    onFaceDetected(false)
                    cachedRoi = null // Lost face
                }
            }

            // Extract RGB from Cached ROI
            cachedRoi?.let { roi ->
                val roiWidth = roi.width()
                val roiHeight = roi.height()
                
                if (roiWidth > 0 && roiHeight > 0) {
                    val pixels = IntArray(roiWidth * roiHeight)
                    bitmap.getPixels(pixels, 0, roiWidth, roi.left, roi.top, roiWidth, roiHeight)
                    
                    var sumR = 0L
                    var sumG = 0L
                    var sumB = 0L
                    
                    for (pixel in pixels) {
                        sumR += Color.red(pixel)
                        sumG += Color.green(pixel)
                        sumB += Color.blue(pixel)
                    }
                    
                    val pixelCount = pixels.size
                    if (pixelCount > 0) {
                        onRgbExtracted(
                            sumR.toFloat() / pixelCount,
                            sumG.toFloat() / pixelCount,
                            sumB.toFloat() / pixelCount
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            imageProxy.close()
        }
    }
}
