package de.frinshy.sshorty.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.frinshy.sshorty.core.common.IoDispatcher
import de.frinshy.sshorty.core.data.datastore.JsonSerializer
import de.frinshy.sshorty.core.data.datastore.UserData
import de.frinshy.sshorty.core.data.repository.DataStoreServerRepository
import de.frinshy.sshorty.core.data.repository.DataStoreSettingsRepository
import de.frinshy.sshorty.core.data.repository.DataStoreSnippetRepository
import de.frinshy.sshorty.core.data.repository.ServerRepository
import de.frinshy.sshorty.core.data.repository.SettingsRepository
import de.frinshy.sshorty.core.data.repository.SnippetRepository
import de.frinshy.sshorty.core.model.Settings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.KSerializer
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideUserDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<UserData> =
        jsonDataStore(context, ioDispatcher, "data.json", UserData.serializer(), UserData())

    @Provides
    @Singleton
    fun provideSettingsDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Settings> =
        jsonDataStore(context, ioDispatcher, "settings.json", Settings.serializer(), Settings())

    private fun <T> jsonDataStore(
        context: Context,
        ioDispatcher: CoroutineDispatcher,
        fileName: String,
        serializer: KSerializer<T>,
        defaultValue: T,
    ): DataStore<T> = DataStoreFactory.create(
        serializer = JsonSerializer(serializer, defaultValue),
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.filesDir.resolve("datastore/$fileName") },
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindServerRepository(repository: DataStoreServerRepository): ServerRepository

    @Binds
    abstract fun bindSnippetRepository(repository: DataStoreSnippetRepository): SnippetRepository

    @Binds
    abstract fun bindSettingsRepository(repository: DataStoreSettingsRepository): SettingsRepository
}
