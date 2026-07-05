package com.shilpakala.app.utils

import android.graphics.Bitmap

interface ImageEnhancer {
    fun enhance(src: Bitmap): Bitmap?
}
