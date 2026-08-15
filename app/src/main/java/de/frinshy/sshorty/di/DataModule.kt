package de.frinshy.sshorty.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.frinshy.sshorty.data.AppData
import de.frinshy.sshorty.data.AppRepository
import de.frinshy.sshorty.settings.Settings
import de.frinshy.sshorty.settings.SettingsRepository
import de.frinshy.sshorty.util.JsonDataStore
import de.frinshy.sshorty.util.createJsonDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope
    ): SettingsRepository {
        return SettingsRepository(
            dataStore = createJsonDataStore(
                context = context,
                fileName = "settings.json",
                serializer = Settings.serializer(),
                defaultValue = Settings(),
                scope = scope
            )
        )
    }

    @Provides
    @Singleton
    fun provideAppRepository(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope
    ): AppRepository {
        return AppRepository(
            dataStore = createJsonDataStore(
                context = context,
                fileName = "data.json",
                serializer = AppData.serializer(),
                defaultValue = AppData(),
                scope = scope
            )
        )
    }
}
