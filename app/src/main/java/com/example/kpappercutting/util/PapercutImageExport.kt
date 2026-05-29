package com.example.kpappercutting.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min

fun Bitmap.toCenteredScreenSquare(context: Context): Bitmap {
    val side = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
    val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val contentBounds = findNonTransparentBounds()

    if (contentBounds == null) {
        Canvas(square).drawBitmap(
            this,
            null,
            centeredDestinationRect(side),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        )
        return square
    }

    val contentWidth = contentBounds.width().coerceAtLeast(1)
    val contentHeight = contentBounds.height().coerceAtLeast(1)
    val scale = min(1f, side.toFloat() / max(contentWidth, contentHeight).toFloat())
    val targetWidth = contentWidth * scale
    val targetHeight = contentHeight * scale
    val destination = RectF(
        (side - targetWidth) / 2f,
        (side - targetHeight) / 2f,
        (side + targetWidth) / 2f,
        (side + targetHeight) / 2f
    )

    Canvas(square).drawBitmap(
        this,
        contentBounds,
        destination,
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    )
    return square
}

private fun Bitmap.findNonTransparentBounds(): Rect? {
    var left = width
    var top = height
    var right = -1
    var bottom = -1

    for (y in 0 until height) {
        for (x in 0 until width) {
            if ((getPixel(x, y) ushr 24) > 0) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
    }

    return if (right >= left && bottom >= top) {
        Rect(left, top, right + 1, bottom + 1)
    } else {
        null
    }
}

private fun Bitmap.centeredDestinationRect(side: Int): RectF {
    val scale = min(
        side.toFloat() / width.coerceAtLeast(1).toFloat(),
        side.toFloat() / height.coerceAtLeast(1).toFloat()
    )
    val targetWidth = width * scale
    val targetHeight = height * scale
    return RectF(
        (side - targetWidth) / 2f,
        (side - targetHeight) / 2f,
        (side + targetWidth) / 2f,
        (side + targetHeight) / 2f
    )
}
