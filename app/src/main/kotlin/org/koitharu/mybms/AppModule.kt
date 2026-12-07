package org.koitharu.mybms

import androidx.lifecycle.LifecycleCoroutineScope
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.coroutineScope
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
class AppModule {

    @Provides
    fun provideProcessLifecycleScope(): LifecycleCoroutineScope = ProcessLifecycleOwner.get()
        .lifecycle
        .coroutineScope
}