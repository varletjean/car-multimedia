package com.example.multimediacarapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.net.toUri

/** Apps controlados pela central. */
enum class CarApp(
    val packageName: String,
    @StringRes val label: Int,
    @DrawableRes private val fallbackIcon: Int,
) {
    MAPS("com.google.android.apps.maps", R.string.maps, R.drawable.ic_map),
    SPOTIFY("com.spotify.music", R.string.spotify, R.drawable.ic_music);

    fun icon(context: Context): Drawable? = try {
        context.packageManager.getApplicationIcon(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        AppCompatResources.getDrawable(context, fallbackIcon)
    }

    fun isInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(packageName) != null

    /** Abre o app ou, se não estiver instalado, a página dele na Play Store. */
    fun launch(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            val message = context.getString(R.string.app_unavailable, context.getString(label))
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}
