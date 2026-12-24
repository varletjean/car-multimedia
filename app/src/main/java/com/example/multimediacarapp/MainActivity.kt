package com.example.multimediacarapp

import android.content.Intent
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Tela inicial da central multimídia. */
class MainActivity : AppCompatActivity() {

    private val service get() = CarControlService.instance.value
    private val preferences by lazy { CarPreferences(this) }
    private val wifiMonitor by lazy { WifiMonitor(this, ::showWifi) }
    private var startedScope: CoroutineScope? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpFullScreen()
        setContentView(R.layout.activity_main)
        placeMenu()

        findViewById<TextClock>(R.id.date).apply {
            format12Hour = getString(R.string.date_format)
            format24Hour = format12Hour
        }
        findViewById<RailView>(R.id.rail).apply {
            onApp = ::openApp
            onSplit = ::openSplit
            onCamera = ::openCamera
        }
        findViewById<View>(R.id.app_maps).setOnClickListener { openApp(CarApp.MAPS) }
        findViewById<View>(R.id.app_spotify).setOnClickListener { openApp(CarApp.SPOTIFY) }
        findViewById<View>(R.id.app_split).setOnClickListener { openSplit() }
        findViewById<View>(R.id.app_camera).setOnClickListener { openCamera() }
        findViewById<View>(R.id.wifi).setOnClickListener {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        findViewById<View>(R.id.menu_position).setOnClickListener { selectMenuPosition() }
        findViewById<View>(R.id.enable_service).setOnClickListener { explainService() }

        // É a tela inicial: "voltar" não deve fechá-la.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
    }

    override fun onStart() {
        super.onStart()
        OwnScreens.onStart()
        wifiMonitor.start()
        // Os apps podem ter sido instalados enquanto esta tela estava em segundo plano.
        findViewById<RailView>(R.id.rail).refreshAppIcons()
        showAppIcon(R.id.app_maps_icon, CarApp.MAPS)
        showAppIcon(R.id.app_spotify_icon, CarApp.SPOTIFY)

        startedScope = MainScope().also { scope ->
            scope.launch {
                CarControlService.instance.collect { service ->
                    findViewById<View>(R.id.enable_service).visibility =
                        if (service == null) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onStop() {
        startedScope?.cancel()
        wifiMonitor.stop()
        OwnScreens.onStop()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun openApp(app: CarApp) {
        service?.openFullScreen(app) ?: app.launch(this)
    }

    private fun openSplit() {
        service?.openSplit() ?: explainService()
    }

    private fun openCamera() = ReverseCameraActivity.start(this)

    private fun showAppIcon(viewId: Int, app: CarApp) {
        val icon = app.icon(this)
        findViewById<ImageView>(viewId).apply {
            setImageDrawable(icon)
            clipToOutline = true
            // Ícones adaptativos preenchem o círculo; os antigos precisam caber dentro dele.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && icon is AdaptiveIconDrawable) {
                setPadding(0, 0, 0, 0)
            } else {
                val padding = resources.getDimensionPixelSize(R.dimen.app_icon_padding)
                setPadding(padding, padding, padding, padding)
            }
        }
    }

    private fun showWifi(status: WifiStatus) {
        findViewById<ImageView>(R.id.wifi_icon).setImageLevel(status.level)
        findViewById<TextView>(R.id.wifi_name).text = when {
            status.level == 0 -> getString(R.string.wifi_disconnected)
            else -> status.name ?: getString(R.string.wifi_connected)
        }
    }

    private fun selectMenuPosition() {
        val positions = MenuPosition.entries
        val labels = positions.map { getString(it.label) }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.menu_position)
            .setSingleChoiceItems(labels, preferences.menuPosition.ordinal) { dialog, index ->
                preferences.menuPosition = positions[index]
                placeMenu()
                dialog.dismiss()
            }
            .show()
    }

    private fun placeMenu() {
        val position = preferences.menuPosition
        val root = findViewById<LinearLayout>(R.id.root)
        val rail = findViewById<RailView>(R.id.rail)
        val content = findViewById<View>(R.id.content)
        val match = LinearLayout.LayoutParams.MATCH_PARENT

        rail.position = position
        root.removeView(rail)
        if (position.isHorizontal) {
            root.orientation = LinearLayout.VERTICAL
            rail.layoutParams =
                LinearLayout.LayoutParams(match, LinearLayout.LayoutParams.WRAP_CONTENT)
            content.layoutParams = LinearLayout.LayoutParams(match, 0, 1f)
        } else {
            root.orientation = LinearLayout.HORIZONTAL
            rail.layoutParams = LinearLayout.LayoutParams(
                resources.getDimensionPixelSize(R.dimen.rail_width), match
            )
            content.layoutParams = LinearLayout.LayoutParams(0, match, 1f)
        }
        root.addView(rail, if (position.isBeforeContent) 0 else 1)
    }

    private fun explainService() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.service_title)
            .setMessage(R.string.service_explanation)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton(R.string.not_now, null)
            .show()
    }
}
