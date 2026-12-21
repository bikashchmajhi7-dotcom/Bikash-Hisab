package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ExifOrientationPolicy
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.size.Precision
import com.example.data.remote.RecurringAutoLogScheduler
import kotlinx.coroutines.Dispatchers
import java.io.File

/**
 * Application entry point configuring hardware-accelerated GPU bitmap rendering
 * paired with multi-core CPU background image decoding for smooth 90Hz/120Hz scrolling.
 */
class BikashApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        RecurringAutoLogScheduler.schedulePeriodic(this)
    }

    override fun newImageLoader(): ImageLoader {
        val decodeCores = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        return ImageLoader.Builder(this)
            .allowHardware(true)
            .allowRgb565(true)
            .precision(Precision.INEXACT)
            .respectCacheHeaders(false)
            .dispatcher(Dispatchers.IO)
            .bitmapFactoryMaxParallelism(decodeCores)
            .bitmapFactoryExifOrientationPolicy(ExifOrientationPolicy.RESPECT_PERFORMANCE)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
