package com.example.brainstack

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.brainstack.R
import com.google.android.material.card.MaterialCardView

class SubjectAdapter(
    private var subjectList: List<String>,
    private val onSubjectClick: (String) -> Unit,
    private val onLongClick: (String) -> Unit// Click logic mate
) : RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder>() {

    class SubjectViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.tvSubjectName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_subject, parent, false)
        return SubjectViewHolder(view)
    }

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        val subject = subjectList[position]
        holder.subjectName.text = subject

        // Alternate colors for a more vibrant UI
        val card = holder.itemView as? com.google.android.material.card.MaterialCardView
        val colors = listOf(R.color.accentLavender, R.color.accentLime, R.color.accentMint)
        card?.setCardBackgroundColor(holder.itemView.context.getColor(colors[position % colors.size]))

        // Item click handle karo
        holder.itemView.setOnClickListener {
            onSubjectClick(subject)
        }
        holder.itemView.setOnLongClickListener {
            onLongClick(subjectList[position])
            true
        }
    }

    override fun getItemCount() = subjectList.size

    // Navi list update karva mate
    fun updateList(newList: List<String>) {
        subjectList = newList
        notifyDataSetChanged()
    }
}