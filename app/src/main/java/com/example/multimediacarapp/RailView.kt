package com.example.multimediacarapp

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat

/** Menu usado tanto na tela inicial quanto sobre os outros apps. */
class RailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    var onHome: () -> Unit = {}
    var onApp: (CarApp) -> Unit = {}
    var onSplit: () -> Unit = {}
    var onCamera: () -> Unit = {}

    /** Quando definido, exibe o botão de recolher. */
    var onCollapse: (() -> Unit)? = null
        set(value) {
            field = value
            findViewById<View>(R.id.rail_collapse).visibility =
                if (value == null) View.GONE else View.VISIBLE
        }

    /** Empilha os itens nas laterais e os enfileira em cima ou embaixo. */
    var position: MenuPosition = MenuPosition.LEFT
        set(value) {
            field = value
            arrangeItems()
        }

    init {
        setBackgroundColor(ContextCompat.getColor(context, R.color.car_rail))
        val padding = (8 * resources.displayMetrics.density).toInt()
        setPadding(padding, padding, padding, padding)
        inflate(context, R.layout.view_rail, this)

        findViewById<View>(R.id.rail_home).setOnClickListener { onHome() }
        findViewById<View>(R.id.rail_maps).setOnClickListener { onApp(CarApp.MAPS) }
        findViewById<View>(R.id.rail_spotify).setOnClickListener { onApp(CarApp.SPOTIFY) }
        findViewById<View>(R.id.rail_split).setOnClickListener { onSplit() }
        findViewById<View>(R.id.rail_camera).setOnClickListener { onCamera() }
        findViewById<View>(R.id.rail_collapse).setOnClickListener { onCollapse?.invoke() }

        setIcon(R.id.rail_home, AppCompatResources.getDrawable(context, R.drawable.ic_home))
        setIcon(R.id.rail_split, AppCompatResources.getDrawable(context, R.drawable.ic_split))
        setIcon(R.id.rail_camera, AppCompatResources.getDrawable(context, R.drawable.ic_camera))
        refreshAppIcons()
        arrangeItems()
    }

    fun refreshAppIcons() {
        setIcon(R.id.rail_maps, CarApp.MAPS.icon(context))
        setIcon(R.id.rail_spotify, CarApp.SPOTIFY.icon(context))
    }

    private fun arrangeItems() {
        val horizontal = position.isHorizontal
        orientation = if (horizontal) HORIZONTAL else VERTICAL
        for (id in ITEMS) {
            findViewById<View>(id).layoutParams = if (horizontal) {
                LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            } else {
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
        }
        findViewById<View>(R.id.rail_spacer).visibility = if (horizontal) GONE else VISIBLE

        val collapseSize = resources.getDimensionPixelSize(R.dimen.rail_collapse)
        findViewById<ImageButton>(R.id.rail_collapse).apply {
            setImageResource(position.collapseIcon)
            layoutParams = if (horizontal) {
                LayoutParams(collapseSize, LayoutParams.MATCH_PARENT)
            } else {
                LayoutParams(LayoutParams.MATCH_PARENT, collapseSize)
            }
        }
    }

    private fun setIcon(viewId: Int, icon: Drawable?) {
        val size = resources.getDimensionPixelSize(R.dimen.rail_icon)
        icon?.setBounds(0, 0, size, size)
        findViewById<TextView>(viewId).setCompoundDrawables(null, icon, null, null)
    }

    private companion object {
        val ITEMS = intArrayOf(
            R.id.rail_home, R.id.rail_maps, R.id.rail_spotify, R.id.rail_split, R.id.rail_camera,
        )
    }
}
