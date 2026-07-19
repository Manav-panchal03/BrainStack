package com.example.brainstack

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TopicAdapter(
    private var topicList: List<TopicModel>,
    private val isHomeFragment: Boolean = true, // Aa flag decide karse ke kya display thay che
    private val onItemClick: (TopicModel) -> Unit
) : RecyclerView.Adapter<TopicAdapter.TopicViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopicViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_topic, parent, false)
        return TopicViewHolder(view)
    }

    override fun onBindViewHolder(holder: TopicViewHolder, position: Int) {
        val topic = topicList[position]
        holder.name.text = topic.topicName
        holder.subject.text = topic.subject
        holder.progress.progress = topic.progress

        holder.itemView.setOnClickListener {
            onItemClick(topic)
        }

        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

        // --- IMPORTANT: Logic check based on Flag ---
        if (isHomeFragment) {
            // 1. HOME SCREEN LOGIC
            if (topic.lastRevisionDate == today) {
                holder.tvUpcomingTag.text = "Completed Today "
                holder.tvUpcomingTag.setTextColor(Color.parseColor("#4CAF50")) // Green
            } else {
                holder.tvUpcomingTag.text = "Rev Pending "
                holder.tvUpcomingTag.setTextColor(Color.parseColor("#FF5252")) // Red
            }
        } else {
            // 2. SUBJECT DETAIL LOGIC
            if (topic.progress >= 100) {
                holder.tvUpcomingTag.text = "Mastered 🏆"
                holder.tvUpcomingTag.setTextColor(Color.parseColor("#2E7D32")) // Dark Green
            } else {
                val status = getUpcomingRevisionInfo(topic)
                holder.tvUpcomingTag.text = status
                
                // 🔥 Set color based on status
                when {
                    status.contains("Missed") -> holder.tvUpcomingTag.setTextColor(Color.parseColor("#FF5252")) // Red
                    status.contains("Due Today") -> holder.tvUpcomingTag.setTextColor(Color.parseColor("#FF9800")) // Orange
                    else -> holder.tvUpcomingTag.setTextColor(Color.parseColor("#00BCD4")) // Cyan
                }
            }
        }
    }

    // Upcoming Revision Info calculate karva mate helper function
    private fun getUpcomingRevisionInfo(topic: TopicModel): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayStr = sdf.format(Date())
        val today = sdf.parse(todayStr)!!
        
        val lastRevDate = if (!topic.lastRevisionDate.isNullOrEmpty()) {
            try { topic.lastRevisionDate?.let { sdf.parse(it) } } catch (e: Exception) { null }
        } else null

        // Try to find the next revision dynamically
        val revisions = listOfNotNull(
            topic.rev1, topic.rev2, topic.rev3, topic.rev4, topic.rev5,
            topic.rev6, topic.rev7, topic.rev8, topic.rev9, topic.rev10,
            topic.rev11, topic.rev12, topic.rev13, topic.rev14, topic.rev15,
            topic.rev16, topic.rev17, topic.rev18, topic.rev19, topic.rev20
        )

        for (i in revisions.indices) {
            val revDateStr = revisions[i]
            val revDate = sdf.parse(revDateStr)!!
            
            // Check karo ke aa revision thai gayu che ke nahi
            val isDone = lastRevDate != null && !revDate.after(lastRevDate)
            
            if (!isDone) {
                return when {
                    revDate.before(today) -> "Missed: Rev ${i + 1} ❌"
                    revDateStr == todayStr -> "Due Today: Rev ${i + 1} 🎯"
                    else -> "Upcoming: Rev ${i + 1} ⏳"
                }
            }
        }

        return "All Revisions Done 🏆"
    }

    override fun getItemCount() = topicList.size

    fun updateList(newList: List<TopicModel>) {
        topicList = newList
        notifyDataSetChanged()
    }

    class TopicViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvTopicName)
        val subject: TextView = view.findViewById(R.id.tvSubject)
        val progress: ProgressBar = view.findViewById(R.id.pbMemory) // Progress bar ID match karjo
        val tvUpcomingTag: TextView = view.findViewById(R.id.tvUpcomingTag)
    }
}