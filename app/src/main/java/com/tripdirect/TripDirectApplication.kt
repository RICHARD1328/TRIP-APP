package com.tripdirect

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.android.libraries.places.api.Places
import com.tripdirect.data.network.ApiClient
import okhttp3.OkHttpClient

/**
 * Custom Application class for TripDirect.
 * Configures Coil ImageLoader and initializes Google Places SDK.
 */
class TripDirectApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        ApiClient.initialize(this)

        try {
            val apiKey = BuildConfig.PLACES_API_KEY.ifBlank { BuildConfig.MAPS_API_KEY }
            if (apiKey.isNotBlank() && !Places.isInitialized()) {
                Places.initialize(applicationContext, apiKey)
            }
        } catch (_: Exception) {
            // Fail gracefully if API key or library initialization fails
        }
    }


    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val request = chain.request().newBuilder()
                            .header("User-Agent", "TripDirect-Android/1.0 (contact@tripdirect.edu.in)")
                            .build()
                        chain.proceed(request)
                    }
                    .build()
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
