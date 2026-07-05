package com.shilpakala.app.di

import com.shilpakala.app.utils.ImageEnhancer
import com.shilpakala.app.utils.RealImageEnhancer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideImageEnhancer(realImageEnhancer: RealImageEnhancer): ImageEnhancer {
        return realImageEnhancer
    }
}
