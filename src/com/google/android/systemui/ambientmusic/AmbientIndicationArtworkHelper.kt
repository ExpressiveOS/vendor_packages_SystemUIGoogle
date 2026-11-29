package com.google.android.systemui.ambientmusic

import android.app.WallpaperColors
import android.content.Context
import android.content.theming.ThemeStyle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Handler
import android.util.Log
import com.android.systemui.graphics.ImageLoader
import com.android.systemui.monet.ColorScheme
import com.android.systemui.util.getColorWithAlpha
import com.google.android.systemui.res.R
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object AmbientIndicationArtworkHelper {

    private const val TAG = "AmbientArtwork"
    private const val ART_HTTP_CONNECT_MS = 5000
    private const val ART_HTTP_READ_MS = 5000
    private const val MAX_REMOTE_BYTES = 2 * 1024 * 1024 // 2 MiB

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Artwork processing failed", throwable)
    }

    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    @JvmField @Volatile var lastArtworkResult: ArtworkResult? = null

    data class ArtworkResult(
        @JvmField val albumArtUri: Uri,
        @JvmField val artwork: Drawable,
        @JvmField val colorScheme: ColorScheme,
        @JvmField val smallIcon: Drawable,
    )

    fun processArtwork(
        context: Context,
        imageLoader: ImageLoader,
        albumArtUri: Uri?,
        targetWidth: Int,
        targetHeight: Int,
        mainHandler: Handler,
        callback:
            (
                artwork: LayerDrawable?,
                colorScheme: ColorScheme?,
                albumArtUri: Uri?,
                smallIcon: Drawable?,
            ) -> Unit,
    ) {
        if (albumArtUri == null || targetWidth <= 0 || targetHeight <= 0) {
            mainHandler.post { callback(null, null, albumArtUri, null) }
            return
        }

        artworkScope.launch {
            try {
                val scheme = albumArtUri.scheme
                val bitmap =
                    when {
                        scheme.equals("https", ignoreCase = true) ->
                            loadRemoteBitmap(albumArtUri, targetWidth, targetHeight)
                        scheme.equals("http", ignoreCase = true) -> {
                            Log.w(TAG, "Rejecting non-HTTPS album art URI")
                            null
                        }
                        else ->
                            imageLoader.loadBitmapSync(
                                ImageLoader.Uri(albumArtUri),
                                targetWidth,
                                targetHeight,
                                android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE,
                            )
                    }

                if (bitmap == null) {
                    mainHandler.post { callback(null, null, albumArtUri, null) }
                    return@launch
                }

                processBitmap(
                    context,
                    bitmap,
                    albumArtUri,
                    targetWidth,
                    targetHeight,
                    mainHandler,
                    callback,
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process album art for $albumArtUri", e)
                mainHandler.post { callback(null, null, albumArtUri, null) }
            }
        }
    }

    /**
     * ImageLoader only decodes through ContentResolver, so it cannot open the https cover URL that
     * online recognition returns. Fetch it directly over HTTPS with a 2 MiB size cap and
     * inSampleSize subsampling.
     */
    private fun loadRemoteBitmap(uri: Uri, targetWidth: Int, targetHeight: Int): Bitmap? {
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return null
        }
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(uri.toString())
            if (!url.protocol.equals("https", ignoreCase = true)) {
                return null
            }
            connection =
                (url.openConnection() as? HttpURLConnection)?.apply {
                    connectTimeout = ART_HTTP_CONNECT_MS
                    readTimeout = ART_HTTP_READ_MS
                    requestMethod = "GET"
                } ?: return null
            if (connection.responseCode !in 200..299) return null
            if (!connection.url.protocol.equals("https", ignoreCase = true)) return null
            if (connection.contentLengthLong > MAX_REMOTE_BYTES) {
                Log.w(TAG, "Remote album art exceeds max size: ${connection.contentLengthLong}")
                return null
            }
            val bytes =
                connection.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        total += read
                        if (total > MAX_REMOTE_BYTES) {
                            Log.w(TAG, "Remote album art stream exceeded $MAX_REMOTE_BYTES bytes")
                            return null
                        }
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val reqMax = maxOf(targetWidth, targetHeight, 1)
            var sampleSize = 1
            while (
                bounds.outWidth / (sampleSize * 2) >= reqMax &&
                    bounds.outHeight / (sampleSize * 2) >= reqMax
            ) {
                sampleSize *= 2
            }
            val decodeOpts =
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        } catch (e: Exception) {
            Log.w(TAG, "Remote album art failed for $uri", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun processBitmap(
        context: Context,
        bitmap: Bitmap,
        albumArtUri: Uri,
        targetWidth: Int,
        targetHeight: Int,
        mainHandler: Handler,
        callback:
            (
                artwork: LayerDrawable?,
                colorScheme: ColorScheme?,
                albumArtUri: Uri?,
                smallIcon: Drawable?,
            ) -> Unit,
    ) {
        if (targetWidth <= 0 || targetHeight <= 0 || bitmap.width <= 0 || bitmap.height <= 0) {
            bitmap.recycle()
            mainHandler.post { callback(null, null, albumArtUri, null) }
            return
        }

        val wallpaperColors = WallpaperColors.fromBitmap(bitmap)
        if (wallpaperColors == null) {
            bitmap.recycle()
            mainHandler.post { callback(null, null, albumArtUri, null) }
            return
        }

        val colorScheme = ColorScheme(wallpaperColors, false, ThemeStyle.CONTENT)

        val iconSizePx = maxOf(1, (48f * context.resources.displayMetrics.density).toInt())
        val smallIconBitmap = Bitmap.createScaledBitmap(bitmap, iconSizePx, iconSizePx, true)
        val smallIcon = BitmapDrawable(context.resources, smallIconBitmap)

        val scale =
            Math.max(targetWidth, targetHeight).toFloat() /
                Math.max(bitmap.width, bitmap.height).toFloat()
        val scaledWidth = (bitmap.width * scale).toInt()
        val scaledHeight = (bitmap.height * scale).toInt()

        val artworkBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(artworkBitmap)
        val matrix =
            Matrix().apply {
                postScale(scale, scale)
                postTranslate((targetWidth - scaledWidth) / 2f, (targetHeight - scaledHeight) / 2f)
            }
        canvas.drawBitmap(bitmap, matrix, null)

        val artworkDrawable = BitmapDrawable(context.resources, artworkBitmap)

        val scrimDrawable =
            context.getDrawable(com.android.systemui.res.R.drawable.qs_media_scrim)?.mutate()
                as? GradientDrawable
        val layers =
            if (scrimDrawable != null) {
                val secondaryTone20 = colorScheme.materialScheme.secondaryPalette.tone(20)
                scrimDrawable.setColors(
                    intArrayOf(
                        getColorWithAlpha(secondaryTone20, 0.65f),
                        getColorWithAlpha(secondaryTone20, 0.75f),
                    )
                )
                arrayOf<Drawable>(artworkDrawable, scrimDrawable)
            } else {
                arrayOf<Drawable>(artworkDrawable)
            }

        val layeredArtwork = LayerDrawable(layers)

        val result = ArtworkResult(albumArtUri, layeredArtwork, colorScheme, smallIcon)
        lastArtworkResult = result

        if (smallIconBitmap !== bitmap) {
            bitmap.recycle()
        }

        mainHandler.post { callback(layeredArtwork, colorScheme, albumArtUri, smallIcon) }
    }
}
