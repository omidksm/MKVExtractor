package com.mkvextractor.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TrackAdapter(
    private val tracks: MutableList<Track>,
    private val onSelectionChanged: () -> Unit
) : RecyclerView.Adapter<TrackAdapter.Holder>() {

    inner class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val chk: CheckBox = v.findViewById(R.id.chkSelect)
        val txtType: TextView = v.findViewById(R.id.txtType)
        val txtInfo: TextView = v.findViewById(R.id.txtInfo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_track, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(h: Holder, position: Int) {
        val t = tracks[position]
        h.txtType.text = when (t.type) {
            "video"    -> "🎬 ${h.itemView.context.getString(R.string.video)}"
            "audio"    -> "🔊 ${h.itemView.context.getString(R.string.audio)}"
            else       -> "💬 ${h.itemView.context.getString(R.string.subtitle)}"
        }
        h.txtInfo.text = buildString {
            append("#${t.index}  ${t.codec}")
            if (t.language.isNotBlank() && t.language != "und") append("  |  ${t.language}")
            if (t.title.isNotBlank()) append("  |  ${t.title}")
        }
        h.chk.setOnCheckedChangeListener(null)
        h.chk.isChecked = t.selected
        h.chk.setOnCheckedChangeListener { _, checked ->
            t.selected = checked
            onSelectionChanged()
        }
    }

    override fun getItemCount() = tracks.size
}
