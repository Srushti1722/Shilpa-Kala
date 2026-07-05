package com.shilpakala.app.di;

import android.content.Context;
import com.shilpakala.app.model.AppDatabase;
import com.shilpakala.app.model.ProductDao;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideDatabase(@ApplicationContext Context context) {
        return AppDatabase.getInstance(context);
    }

    @Provides
    public ProductDao provideProductDao(AppDatabase database) {
        return database.productDao();
    }
}
