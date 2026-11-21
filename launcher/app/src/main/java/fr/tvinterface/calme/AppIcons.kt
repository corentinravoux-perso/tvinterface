package fr.tvinterface.calme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * The app's own icon, drawn from its highest-density resource so it stays
 * sharp on a large screen. Null if the app is not installed.
 */
fun appIcon(context: Context, packageName: String, sizePx: Int): ImageBitmap? = runCatching {
    val pm = context.packageManager
    val info = pm.getApplicationInfo(packageName, 0)
    val res = pm.getResourcesForApplication(info)
    val drawable = runCatching { res.getDrawableForDensity(info.icon, DisplayMetrics.DENSITY_XXXHIGH, null) }
        .getOrNull() ?: pm.getApplicationIcon(info)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(Canvas(bitmap))
    bitmap.asImageBitmap()
}.getOrNull()
