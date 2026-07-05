package com.shilpakala.app.ui.preview

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shilpakala.app.model.ProductEntity
import com.shilpakala.app.model.ProductRepository
import com.shilpakala.app.utils.ImageEnhancer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class PreviewViewModel @Inject constructor(
    private val repository: ProductRepository,
    private val imageEnhancer: ImageEnhancer
) : ViewModel() {

    private val _uiState = MutableStateFlow<PreviewUiState>(PreviewUiState.Idle)
    val uiState: StateFlow<PreviewUiState> = _uiState

    private val _imageState = MutableStateFlow<ImageState>(ImageState.Idle)
    val imageState: StateFlow<ImageState> = _imageState

    fun saveProduct(name: String, wood: String, price: String, artisan: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = PreviewUiState.Loading
            try {
                val entity = ProductEntity(name, wood, price, artisan, System.currentTimeMillis())
                repository.insertProduct(entity)
                _uiState.value = PreviewUiState.Success("Product saved securely!")
            } catch (e: Exception) {
                _uiState.value = PreviewUiState.Error(e.message ?: "Failed to save product")
            }
        }
    }

    fun enhanceImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _imageState.value = ImageState.Processing
            val enhanced = withContext(Dispatchers.Default) {
                imageEnhancer.enhance(bitmap)
            }
            if (enhanced != null) {
                _imageState.value = ImageState.Enhanced(enhanced)
            } else {
                _imageState.value = ImageState.Error("Enhancement failed")
            }
        }
    }
}

sealed class PreviewUiState {
    object Idle : PreviewUiState()
    object Loading : PreviewUiState()
    data class Success(val message: String) : PreviewUiState()
    data class Error(val message: String) : PreviewUiState()
}

sealed class ImageState {
    object Idle : ImageState()
    object Processing : ImageState()
    data class Enhanced(val bitmap: Bitmap) : ImageState()
    data class Error(val message: String) : ImageState()
}
