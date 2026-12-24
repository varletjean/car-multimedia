package com.example.multimediacarapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalLensFacing
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.ExecutionException

/** Imagem ao vivo da câmera escolhida como câmera de ré. */
class ReverseCameraActivity : AppCompatActivity() {

    private class CameraOption(val id: String, val lensFacing: Int, val selector: CameraSelector)

    private val preferences by lazy { CarPreferences(this) }
    private var provider: ProcessCameraProvider? = null
    private var cameras: List<CameraOption> = emptyList()
    private var currentId: String? = null

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadCameras() else showPermissionNeeded()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpFullScreen()
        setContentView(R.layout.activity_reverse_camera)
        findViewById<View>(R.id.close).setOnClickListener { finish() }
        findViewById<View>(R.id.select_camera).setOnClickListener { selectCamera() }

        if (hasPermission()) {
            loadCameras()
        } else if (savedInstanceState == null) {
            permissionRequest.launch(Manifest.permission.CAMERA)
        } else {
            showPermissionNeeded()
        }
    }

    override fun onStart() {
        super.onStart()
        OwnScreens.onStart()
        // A permissão pode ter sido concedida nas configurações do sistema.
        if (provider == null && hasPermission()) loadCameras()
    }

    override fun onStop() {
        OwnScreens.onStop()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    private fun loadCameras() {
        findViewById<View>(R.id.grant_permission).visibility = View.GONE
        findViewById<View>(R.id.message).visibility = View.GONE

        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (isDestroyed || provider != null) return@addListener
            try {
                provider = future.get()
            } catch (e: ExecutionException) {
                Log.e(TAG, "Falha ao iniciar as câmeras", e)
                showMessage(R.string.camera_failed)
                return@addListener
            }
            onCamerasLoaded()
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalLensFacing::class)
    private fun onCamerasLoaded() {
        cameras = provider?.availableCameraInfos.orEmpty().map(::toOption)
        if (cameras.isEmpty()) {
            showMessage(R.string.no_camera)
            return
        }
        val saved = cameras.firstOrNull { it.id == preferences.reverseCameraId }
        val initial = saved
            ?: cameras.firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_EXTERNAL }
            ?: cameras.firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_BACK }
            ?: cameras.first()
        show(initial)

        findViewById<View>(R.id.select_camera).visibility = View.VISIBLE
        if (saved == null && cameras.size > 1) selectCamera()
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun toOption(info: CameraInfo) = CameraOption(
        id = Camera2CameraInfo.from(info).cameraId,
        lensFacing = info.lensFacing,
        selector = info.cameraSelector,
    )

    private fun show(camera: CameraOption) {
        val provider = provider ?: return
        val preview = Preview.Builder().build()
        preview.surfaceProvider = findViewById<PreviewView>(R.id.preview).surfaceProvider
        currentId = camera.id
        try {
            provider.unbindAll()
            provider.bindToLifecycle(this, camera.selector, preview)
            findViewById<View>(R.id.message).visibility = View.GONE
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Falha ao abrir a câmera ${camera.id}", e)
            showMessage(R.string.camera_failed)
        }
    }

    private fun selectCamera() {
        val labels = cameras.map(::labelOf).toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.select_camera_title)
            .setSingleChoiceItems(labels, cameras.indexOfFirst { it.id == currentId }) { dialog, i ->
                preferences.reverseCameraId = cameras[i].id
                show(cameras[i])
                dialog.dismiss()
            }
            .show()
    }

    /** Numera as câmeras somente quando há mais de uma do mesmo tipo. */
    private fun labelOf(camera: CameraOption): String {
        val name = getString(
            when (camera.lensFacing) {
                CameraSelector.LENS_FACING_BACK -> R.string.camera_back
                CameraSelector.LENS_FACING_FRONT -> R.string.camera_front
                else -> R.string.camera_external
            }
        )
        val sameType = cameras.filter { it.lensFacing == camera.lensFacing }
        return if (sameType.size == 1) name else "$name ${sameType.indexOf(camera) + 1}"
    }

    private fun showPermissionNeeded() {
        showMessage(R.string.camera_permission_needed)
        findViewById<Button>(R.id.grant_permission).apply {
            visibility = View.VISIBLE
            setOnClickListener {
                if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                    permissionRequest.launch(Manifest.permission.CAMERA)
                } else {
                    startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null),
                        )
                    )
                }
            }
        }
    }

    private fun showMessage(@StringRes message: Int) {
        findViewById<TextView>(R.id.message).apply {
            setText(message)
            visibility = View.VISIBLE
        }
    }

    companion object {
        private const val TAG = "ReverseCamera"

        fun start(context: Context) = context.startActivity(
            Intent(context, ReverseCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
