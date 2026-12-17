package com.example.data.media

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options

/**
 * Allows Coil's AsyncImage to seamlessly render compact `data:image/...;base64,...` URIs
 * across every screen in the app alongside `https://`, `file://`, and `content://`.
 */
class DataUriFetcher(
    private val dataUri: String,
    private val context: Context
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val bytes = ImageUploadService.decodeDataUriBytes(dataUri) ?: return null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = false,
            dataSource = DataSource.MEMORY
        )
    }

    class Factory(private val appContext: Context) : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            return if (data.startsWith("data:image/")) DataUriFetcher(data, appContext) else null
        }
    }
}

object AppImageLoader {
    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val loader = ImageLoader.Builder(appCtx)
                .components {
                    add(DataUriFetcher.Factory(appCtx))
                }
                .crossfade(true)
                .build()
            Coil.setImageLoader(loader)
            initialized = true
        }
    }
}
