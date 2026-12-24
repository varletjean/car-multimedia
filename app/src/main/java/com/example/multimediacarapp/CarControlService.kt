package com.example.multimediacarapp

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.view.ContextThemeWrapper
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.Toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Mantém a [RailView] sobre os outros apps e controla a tela dividida do sistema.
 *
 * Um app comum não consegue iniciar a tela dividida no Android 7; um serviço de acessibilidade
 * consegue, por meio de [GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN].
 */
class CarControlService : AccessibilityService() {

    private val scope = MainScope()
    private var navigation: Job? = null

    private var overlay: FrameLayout? = null
    private lateinit var rail: RailView
    private lateinit var handle: ImageButton
    private var railVisible = false
    private var keyboardVisible = false
    private var collapsed = false

    override fun onServiceConnected() {
        createOverlay()
        connected.value = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        // O menu fica acima do teclado e cobriria parte das teclas.
        keyboardVisible =
            windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        updateVisibility()
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        connected.value = null
        overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }
        overlay = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    fun setRailVisible(visible: Boolean) {
        railVisible = visible
        if (visible) {
            rail.refreshAppIcons()
            updateLayout()
        }
        updateVisibility()
    }

    fun openHome() = navigate {
        exitSplit()
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openFullScreen(app: CarApp) = navigate {
        exitSplit()
        app.launch(this)
    }

    fun openReverseCamera() = navigate {
        exitSplit()
        ReverseCameraActivity.start(this)
    }

    /** Coloca o Maps à esquerda e o Spotify à direita. */
    fun openSplit() = navigate {
        val missing = CarApp.entries.firstOrNull { !it.isInstalled(this) }
        if (missing != null) {
            missing.launch(this)
            return@navigate
        }

        exitSplit()
        CarApp.MAPS.launch(this)
        if (!waitUntil { isShowing(CarApp.MAPS) }) return@navigate showSplitError()
        delay(TRANSITION_MS)

        performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        if (!waitUntil(::isSplit)) return@navigate showSplitError()
        delay(TRANSITION_MS)

        // O foco já está na outra metade. FLAG_ACTIVITY_LAUNCH_ADJACENT abriria sobre o Maps.
        CarApp.SPOTIFY.launch(this)
    }

    private fun navigate(block: suspend () -> Unit) {
        navigation?.cancel()
        navigation = scope.launch { block() }
    }

    private suspend fun exitSplit() {
        if (!isSplit()) return
        performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        waitUntil { !isSplit() }
        delay(TRANSITION_MS)
    }

    private fun isSplit(): Boolean =
        windows.any { it.type == AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER }

    private fun isShowing(app: CarApp): Boolean = windows.any {
        it.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
            it.root?.packageName == app.packageName
    }

    private suspend fun waitUntil(condition: () -> Boolean): Boolean =
        withTimeoutOrNull(TIMEOUT_MS) {
            while (!condition()) delay(POLL_MS)
            true
        } ?: false

    private fun showSplitError() {
        Toast.makeText(this, R.string.split_failed, Toast.LENGTH_LONG).show()
    }

    private fun createOverlay() {
        val themed = ContextThemeWrapper(this, R.style.Theme_MultimediaCarApp)
        rail = RailView(themed).apply {
            onHome = ::openHome
            onApp = ::openFullScreen
            onSplit = ::openSplit
            onCamera = ::openReverseCamera
            onCollapse = { setCollapsed(true) }
        }
        handle = ImageButton(themed).apply {
            setBackgroundResource(R.drawable.bg_rail_handle)
            contentDescription = getString(R.string.expand_rail)
            setOnClickListener { setCollapsed(false) }
        }
        val view = FrameLayout(themed).apply {
            addView(rail)
            addView(handle)
        }
        val position = CarPreferences(this).menuPosition
        getSystemService(WindowManager::class.java).addView(view, overlayParams(position))
        overlay = view
        setRailVisible(!OwnScreens.isVisible)
    }

    private fun setCollapsed(value: Boolean) {
        collapsed = value
        updateLayout()
    }

    private fun updateVisibility() {
        overlay?.visibility = if (railVisible && !keyboardVisible) View.VISIBLE else View.GONE
    }

    /** Aplica a posição escolhida e o estado recolhido ou expandido. */
    private fun updateLayout() {
        val overlay = overlay ?: return
        val position = CarPreferences(this).menuPosition
        rail.position = position
        rail.visibility = if (collapsed) View.GONE else View.VISIBLE
        handle.setImageResource(position.expandIcon)
        handle.visibility = if (collapsed) View.VISIBLE else View.GONE
        getSystemService(WindowManager::class.java)
            .updateViewLayout(overlay, overlayParams(position))
    }

    private fun overlayParams(position: MenuPosition): WindowManager.LayoutParams {
        // Espessura é a medida que avança sobre o app; comprimento acompanha a borda da tela.
        val thickness = when {
            collapsed -> resources.getDimensionPixelSize(R.dimen.rail_handle_thickness)
            position.isHorizontal -> WindowManager.LayoutParams.WRAP_CONTENT
            else -> resources.getDimensionPixelSize(R.dimen.rail_width)
        }
        val length = when {
            collapsed -> resources.getDimensionPixelSize(R.dimen.rail_handle_length)
            else -> WindowManager.LayoutParams.MATCH_PARENT
        }
        return WindowManager.LayoutParams(
            if (position.isHorizontal) length else thickness,
            if (position.isHorizontal) thickness else length,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = position.gravity }
    }

    companion object {
        private const val TIMEOUT_MS = 8_000L
        private const val POLL_MS = 100L
        private const val TRANSITION_MS = 600L

        private val connected = MutableStateFlow<CarControlService?>(null)

        /** Serviço ativo, ou null enquanto o usuário não o habilitar. */
        val instance: StateFlow<CarControlService?> = connected.asStateFlow()
    }
}
