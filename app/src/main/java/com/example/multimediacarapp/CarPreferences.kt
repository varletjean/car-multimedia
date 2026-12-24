package com.example.multimediacarapp

import android.content.Context
import android.view.Gravity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.edit

/** Lado da tela em que o menu fica. */
enum class MenuPosition(
    @param:StringRes val label: Int,
    val gravity: Int,
    val isHorizontal: Boolean,
    @param:DrawableRes val collapseIcon: Int,
    @param:DrawableRes val expandIcon: Int,
) {
    LEFT(
        R.string.position_left, Gravity.START or Gravity.CENTER_VERTICAL, false,
        R.drawable.ic_chevron_left, R.drawable.ic_chevron_right,
    ),
    RIGHT(
        R.string.position_right, Gravity.END or Gravity.CENTER_VERTICAL, false,
        R.drawable.ic_chevron_right, R.drawable.ic_chevron_left,
    ),
    TOP(
        R.string.position_top, Gravity.TOP or Gravity.CENTER_HORIZONTAL, true,
        R.drawable.ic_chevron_up, R.drawable.ic_chevron_down,
    ),
    BOTTOM(
        R.string.position_bottom, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, true,
        R.drawable.ic_chevron_down, R.drawable.ic_chevron_up,
    );

    /** O menu vem antes do conteúdo da tela. */
    val isBeforeContent: Boolean get() = this == LEFT || this == TOP
}

/** Escolhas do usuário que persistem entre as execuções. */
class CarPreferences(context: Context) {

    private val preferences = context.getSharedPreferences("car", Context.MODE_PRIVATE)

    var menuPosition: MenuPosition
        get() = MenuPosition.entries.firstOrNull {
            it.name == preferences.getString(KEY_MENU_POSITION, null)
        } ?: MenuPosition.LEFT
        set(value) = preferences.edit { putString(KEY_MENU_POSITION, value.name) }

    var reverseCameraId: String?
        get() = preferences.getString(KEY_REVERSE_CAMERA, null)
        set(value) = preferences.edit { putString(KEY_REVERSE_CAMERA, value) }

    private companion object {
        const val KEY_MENU_POSITION = "menu_position"
        const val KEY_REVERSE_CAMERA = "reverse_camera"
    }
}
