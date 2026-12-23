package com.sarotech.launcher.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.sarotech.launcher.R
import com.sarotech.launcher.data.AppItem

class AppAdapter(
    private var items: List<AppItem>,
    private var globalSaturation: Float,
    private val showLabels: Boolean = true,
    private val onAppClick: (AppItem, View) -> Unit,
    private val onAppLongClick: (AppItem, View) -> Unit
) : RecyclerView.Adapter<AppAdapter.ViewHolder>() {

    private var colorFilter: ColorMatrixColorFilter = buildFilter(globalSaturation)

    private fun buildFilter(sat: Float): ColorMatrixColorFilter {
        val matrix = ColorMatrix().apply { setSaturation(sat) }
        return ColorMatrixColorFilter(matrix)
    }

    fun updateData(newItems: List<AppItem>, saturation: Float = globalSaturation) {
        items = newItems
        if (globalSaturation != saturation) {
            globalSaturation = saturation
            colorFilter = buildFilter(saturation)
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.label.visibility = if (showLabels) View.VISIBLE else View.GONE
        holder.label.text = item.customLabel ?: item.label
        holder.icon.setImageDrawable(item.icon)
        holder.icon.colorFilter = if (item.customSaturation != null) {
            buildFilter(item.customSaturation)
        } else {
            colorFilter
        }

        holder.itemView.setOnClickListener {
            // Smooth spring press feedback before opening
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(70)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    it.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                    onAppClick(item, it)
                }.start()
        }

        holder.itemView.setOnLongClickListener {
            onAppLongClick(item, it)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val label: TextView = view.findViewById(R.id.appLabel)
    }
}
