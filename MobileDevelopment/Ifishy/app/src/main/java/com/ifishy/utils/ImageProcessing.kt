package com.ifishy.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object ImageProcessing {

    fun decodeBitmap(
        context: Context,
        imageUri: Uri,
        targetWidth: Int? = null,
        targetHeight: Int? = null
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    targetWidth,
                    targetHeight
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val oriented = applyExifOrientation(context, imageUri, decoded)
            if (oriented !== decoded) {
                decoded.recycle()
            }
            if (targetWidth != null && targetHeight != null) {
                val scaled = Bitmap.createScaledBitmap(oriented, targetWidth, targetHeight, true)
                if (scaled !== oriented) {
                    oriented.recycle()
                }
                scaled
            } else {
                oriented
            }
        } catch (e: Exception) {
            null
        }
    }

    fun prepareImage(
        context: Context,
        imageUri: Uri,
        destination: File,
        targetWidth: Int? = null,
        targetHeight: Int? = null,
        quality: Int = 90,
        maxDimension: Int? = null
    ): File? {
        var outputBitmap = decodeBitmap(
            context,
            imageUri,
            targetWidth,
            targetHeight
        ) ?: return null
        return try {
            if (maxDimension != null) {
                val largestSide = maxOf(outputBitmap.width, outputBitmap.height)
                if (largestSide > maxDimension) {
                    val scale = maxDimension.toFloat() / largestSide
                    val scaled = Bitmap.createScaledBitmap(
                        outputBitmap,
                        (outputBitmap.width * scale).roundToInt().coerceAtLeast(1),
                        (outputBitmap.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    )
                    if (scaled !== outputBitmap) {
                        outputBitmap.recycle()
                        outputBitmap = scaled
                    }
                }
            }
            destination.parentFile?.mkdirs()
            FileOutputStream(destination).use { output ->
                if (!outputBitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    return null
                }
            }
            destination
        } catch (e: Exception) {
            null
        } finally {
            outputBitmap.recycle()
        }
    }

    private fun calculateSampleSize(
        width: Int,
        height: Int,
        targetWidth: Int?,
        targetHeight: Int?
    ): Int {
        if (targetWidth == null || targetHeight == null) return 1
        var sampleSize = 1
        while (width / (sampleSize * 2) >= targetWidth &&
            height / (sampleSize * 2) >= targetHeight
        ) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun applyExifOrientation(
        context: Context,
        imageUri: Uri,
        bitmap: Bitmap
    ): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            bitmap
        }
    }
}
