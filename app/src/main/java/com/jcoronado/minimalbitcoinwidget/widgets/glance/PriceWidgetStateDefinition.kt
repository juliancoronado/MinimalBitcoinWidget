package com.jcoronado.minimalbitcoinwidget.widgets.glance

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.dataStoreFile
import androidx.glance.state.GlanceStateDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

private const val FILE_PREFIX = "price_widget_state_"
private const val FILE_SUFFIX = ".json"

object PriceWidgetStateDefinition : GlanceStateDefinition<PriceWidgetState> {

    private data class StoreEntry(
        val dataStore: DataStore<PriceWidgetState>,
        val scope: CoroutineScope
    )

    private val dataStores = ConcurrentHashMap<String, StoreEntry>()

    override suspend fun getDataStore(context: Context, fileKey: String): DataStore<PriceWidgetState> {
        val appContext = context.applicationContext
        val sanitizedKey = sanitizeKey(fileKey)
        return dataStores.computeIfAbsent(sanitizedKey) {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val store = DataStoreFactory.create(
                serializer = PriceWidgetStateSerializer,
                scope = scope,
                produceFile = { getLocation(appContext, fileKey) }
            )
            StoreEntry(store, scope)
        }.dataStore
    }

    override fun getLocation(
        context: Context,
        fileKey: String
    ): File {
        val sanitizedKey = sanitizeKey(fileKey)
        return context.applicationContext.dataStoreFile("$FILE_PREFIX$sanitizedKey$FILE_SUFFIX")
    }

    /**
     * Releases the cached DataStore instance and cancels its coroutine scope when a widget is deleted,
     * preventing memory leaks and file-lock conflicts if an appWidgetId is ever recreated.
     */
    fun evictForAppWidgetId(appWidgetId: Int) {
        val suffix = "-$appWidgetId"
        val matchingKeys = dataStores.keys.filter { key ->
            key == appWidgetId.toString() || key.endsWith(suffix)
        }
        matchingKeys.forEach { key ->
            dataStores.remove(key)?.scope?.cancel()
        }
    }

    private fun sanitizeKey(fileKey: String): String {
        return fileKey.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    /**
     * Custom serializer for PriceWidgetState using Kotlin Serialization.
     */
    object PriceWidgetStateSerializer : Serializer<PriceWidgetState> {
        override val defaultValue: PriceWidgetState = PriceWidgetState.Loading()

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }

        override suspend fun readFrom(input: InputStream): PriceWidgetState {
            return try {
                json.decodeFromString(
                    PriceWidgetState.serializer(),
                    input.readBytes().decodeToString()
                )
            } catch (_: SerializationException) {
                defaultValue
            }
        }

        override suspend fun writeTo(t: PriceWidgetState, output: OutputStream) {
            output.use {
                it.write(
                    json.encodeToString(PriceWidgetState.serializer(), t).toByteArray()
                )
            }
        }
    }
}
