package com.example.multimediacarapp

import android.app.Activity
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Esconde o menu flutuante enquanto uma tela da própria central estiver aberta. */
object OwnScreens {

    private var started = 0

    val isVisible: Boolean get() = started > 0

    fun onStart() {
        started++
        updateRail()
    }

    fun onStop() {
        started--
        updateRail()
    }

    private fun updateRail() {
        CarControlService.instance.value?.setRailVisible(!isVisible)
    }
}

/** Desenha atrás das barras do sistema e mantém a tela ligada. */
fun Activity.setUpFullScreen() {
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    WindowCompat.setDecorFitsSystemWindows(window, false)
}

fun Activity.hideSystemBars() {
    WindowInsetsControllerCompat(window, window.decorView).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.systemBars())
    }
}
