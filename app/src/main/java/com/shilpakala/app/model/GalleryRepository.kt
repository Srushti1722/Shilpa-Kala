package com.shilpakala.app.model

import android.content.Context
import com.shilpakala.app.utils.StorageUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GalleryRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun getPhotos(): List<GalleryPhoto> = withContext(Dispatchers.IO) {
        StorageUtils.loadGallery(context)
    }

    suspend fun deletePhoto(filePath: String): Boolean = withContext(Dispatchers.IO) {
        StorageUtils.deletePhoto(filePath)
    }
}
