package com.example.brainstack

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SubjectDetailActivity : AppCompatActivity() {

    private lateinit var adapter: TopicAdapter
    private var topicList = mutableListOf<TopicModel>()
    private lateinit var subjectName: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // XML nu naam tamara file mujab "subject_detail_activity" rakho
        setContentView(R.layout.activity_subject_detail)

        subjectName = intent.getStringExtra("SUBJECT_NAME") ?: "Subject"

        // 1. UI Elements
        val tvTitle = findViewById<TextView>(R.id.tvSubjectTitle)
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val rv = findViewById<RecyclerView>(R.id.rvSubjectTopics)
        val fab = findViewById<ExtendedFloatingActionButton>(R.id.fabAddTopicInSubject)

        tvTitle.text = subjectName

        // 2. Animation Set up (Items niche thi upar avse slide thaine)
        val resId = R.anim.layout_animation_fall_down
        val animation = AnimationUtils.loadLayoutAnimation(this, resId)
        rv.layoutAnimation = animation

        // 3. RecyclerView Setup
        rv.layoutManager = LinearLayoutManager(this)
        adapter = TopicAdapter(topicList , false) { topic ->
            showTopicDetailDialog(topic)
        }
        rv.adapter = adapter

        // 4. Listeners
        btnBack.setOnClickListener { finish() }

        fab.setOnClickListener {
            // Tamari topic add karvani activity start karo
            showAddTopicDialog(subjectName)
        }

        loadSubjectSpecificTopics()
    }

    private fun showTopicDetailDialog(topic: TopicModel) {
        val dialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.layout_topic_details, null)
        dialog.setContentView(view)

        val tvName = view.findViewById<TextView>(R.id.tvDetailTopicName)
        val btnDone = view.findViewById<Button>(R.id.btnMarkDone)
        val btnEdit = view.findViewById<ImageView>(R.id.btnEditTopic)
        val btnDelete = view.findViewById<ImageView>(R.id.btnDeleteTopic)
        val container = view.findViewById<LinearLayout>(R.id.llDynamicRevisions)
        val btnRepeatTopic = view.findViewById<Button>(R.id.btnRepeatSingleTopic)

        tvName.text = topic.topicName
        view.findViewById<TextView>(R.id.tvDetailSubject).text = topic.subject
        view.findViewById<ProgressBar>(R.id.pbDetailProgress).progress = topic.progress

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayDateStr = sdf.format(Date())

        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null && topic.id != null) {
            val topicRef = FirebaseDatabase.getInstance().getReference("topics").child(userId).child(topic.id!!)

            // 1️⃣ આ પહેલું topicRef.get() છે (UI અને બટન બતાવવા માટે)
            topicRef.get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    container.removeAllViews()
                    var isAnyRevisionDueToday = false
                    var i = 1

                    while (snapshot.hasChild("rev$i")) {
                        val dateVal = snapshot.child("rev$i").value?.toString() ?: ""
                        val tvRev = TextView(this).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                            setPadding(0, 8, 0, 8)
                            textSize = 16f
                            setTextColor(resources.getColor(R.color.black))

                            val lastRevStr = topic.lastRevisionDate
                            val revDateParsed = if (dateVal.isNotEmpty()) {
                                try { sdf.parse(dateVal) } catch (e: Exception) { null }
                            } else null

                            val lastRevParsed = if (!lastRevStr.isNullOrEmpty()) {
                                try { sdf.parse(lastRevStr) } catch (e: Exception) { null }
                            } else null

                            val todayParsed = try { sdf.parse(todayDateStr) } catch (e: Exception) { null }

                            text = when {
                                revDateParsed != null && lastRevParsed != null && !revDateParsed.after(lastRevParsed) -> {
                                    setTextColor(Color.parseColor("#3D50DF")) // blue
                                    "Revision $i: $dateVal (Done ✅)"
                                }
                                dateVal == todayDateStr -> {
                                    isAnyRevisionDueToday = true
                                    setTextColor(Color.parseColor("#FF9800")) // Orange
                                    "Revision $i: $dateVal (Due Today 🎯)"
                                }
                                revDateParsed != null && todayParsed != null && revDateParsed.before(todayParsed) -> {
                                    setTextColor(Color.parseColor("#FF5252")) // Red
                                    "Revision $i: $dateVal (Missed ❌)"
                                }
                                else -> {
                                    setTextColor(Color.parseColor("#00BCD4")) // Cyan
                                    "Revision $i: $dateVal (Upcoming ⏳)"
                                }
                            }
                        }
                        container.addView(tvRev)
                        i++
                    }

                    // ✅ અહીં while લૂપ પૂરી થાય પછી બટન ચેક કરો (કોઈ એરર નહીં આવે)
                    val lastRevKeyValue = if (i > 1) snapshot.child("rev${i - 1}").value?.toString() else ""
                    val allDone = (i > 1) && !isAnyRevisionDueToday &&
                            (topic.progress >= 100 || (!topic.lastRevisionDate.isNullOrEmpty() && topic.lastRevisionDate == lastRevKeyValue))

                    if (allDone) {
                        btnRepeatTopic.visibility = View.VISIBLE
                        btnDone.visibility = View.GONE
                    } else {
                        btnRepeatTopic.visibility = View.GONE
                        btnDone.visibility = View.VISIBLE
                        updateButtonState(btnDone, topic.lastRevisionDate == todayDateStr, isAnyRevisionDueToday)
                    }

                    btnEdit?.setOnClickListener {
                        dialog.dismiss()
                        showEditTopicDialog(topic)
                    }

                    btnDelete?.setOnClickListener {
                        androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Delete Topic")
                            .setMessage("Are you sure you want to delete '${topic.topicName}'?")
                            .setPositiveButton("Delete") { _, _ ->
                                topicRef.removeValue().addOnSuccessListener {
                                    dialog.dismiss()
                                    Toast.makeText(this, "Topic deleted", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .setNegativeButton("Cancel", null).show()
                    }

                    btnRepeatTopic.setOnClickListener {
                        val calendar = Calendar.getInstance()
                        val studyDate = sdf.format(calendar.time) // Today

                        calendar.add(Calendar.DAY_OF_YEAR, 1)
                        val r1 = sdf.format(calendar.time)

                        calendar.add(Calendar.DAY_OF_YEAR, 2)
                        val r2 = sdf.format(calendar.time)

                        calendar.add(Calendar.DAY_OF_YEAR, 4)
                        val r3 = sdf.format(calendar.time)

                        calendar.add(Calendar.DAY_OF_YEAR, 7)
                        val r4 = sdf.format(calendar.time)

                        val freshUpdates = mapOf(
                            "studyDate" to studyDate,
                            "rev1" to r1,
                            "rev2" to r2,
                            "rev3" to r3,
                            "rev4" to r4,
                            "progress" to 20,
                            "lastRevisionDate" to ""
                        )

                        topicRef.updateChildren(freshUpdates).addOnSuccessListener {
                            Toast.makeText(this@SubjectDetailActivity, "Revision cycle restarted! 🧠✨", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }.addOnFailureListener {
                            Toast.makeText(this@SubjectDetailActivity, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        btnDone.setOnClickListener {
            updateTopicProgress(topic)
            dialog.dismiss()
        }

        dialog.window?.setWindowAnimations(R.style.DialogAnimation)
        dialog.show()
    }

    // Helper function button state mate
    private fun updateButtonState(btn: Button, alreadyDone: Boolean, isDue: Boolean) {
        when {
            alreadyDone -> {
                btn.isEnabled = false
                btn.text = "Today's Revision Completed ✅"
                btn.alpha = 0.5f
            }
            isDue -> {
                btn.isEnabled = true
                btn.text = "Mark Today's Revision as Done"
                btn.alpha = 1.0f
            }
            else -> {
                btn.isEnabled = false
                btn.text = "No Revision Due Today"
                btn.alpha = 0.5f
            }
        }
    }

    private fun showEditTopicDialog(topic: TopicModel) {
        val editDialog = BottomSheetDialog(this, R.style.BottomSheetDialogTheme)
        val editView = layoutInflater.inflate(R.layout.layout_edit_topic, null)

        val etName = editView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etEditTopicName)
        val btnUpdate = editView.findViewById<Button>(R.id.btnUpdateSubmit)

        // Current Name set karo
        etName.setText(topic.topicName)

        // Keyboard automatic open thai jay e mate
//        etName.requestFocus()

        btnUpdate.setOnClickListener {
            val newName = etName.text.toString().trim()

            if (newName.isNotEmpty()) {
                val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener

                // Khali Topic Name update karo
                val ref = FirebaseDatabase.getInstance().getReference("topics")
                    .child(userId).child(topic.id!!)

                ref.child("topicName").setValue(newName).addOnSuccessListener {
                    editDialog.dismiss()
                    Toast.makeText(this, "Topic renamed successfully! ✨", Toast.LENGTH_SHORT).show()
                }.addOnFailureListener {
                    Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                etName.error = "Please enter a topic name"
            }
        }

        editDialog.setContentView(editView)
        editDialog.window?.setWindowAnimations(R.style.DialogAnimation)
        editDialog.show()
    }
    // 2️⃣ આ બીજું topicRef.get() છે (Progress 25% -> 50% -> 75% -> 100% કરવા માટે)
    private fun updateTopicProgress(topic: TopicModel) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayDateStr = sdf.format(Date())
        val todayParsed = try { sdf.parse(todayDateStr) } catch (e: Exception) { null }

        val topicRef = FirebaseDatabase.getInstance().getReference("topics").child(userId).child(topic.id!!)

        topicRef.get().addOnSuccessListener { snapshot ->
            var totalRevisions = 0
            var completedRevisions = 0

            while (snapshot.hasChild("rev${totalRevisions + 1}")) {
                totalRevisions++
                val revDateStr = snapshot.child("rev$totalRevisions").value?.toString() ?: ""
                val revDateParsed = if (revDateStr.isNotEmpty()) {
                    try { sdf.parse(revDateStr) } catch (e: Exception) { null }
                } else null

                if (revDateParsed != null && todayParsed != null && !revDateParsed.after(todayParsed)) {
                    completedRevisions++
                }
            }

            val newProgress = if (totalRevisions > 0) {
                ((completedRevisions.toDouble() / totalRevisions.toDouble()) * 100).toInt().coerceAtMost(100)
            } else {
                100
            }

            val updates = mapOf(
                "progress" to newProgress,
                "lastRevisionDate" to todayDateStr
            )
            topicRef.updateChildren(updates).addOnSuccessListener {
                if (newProgress >= 100) {
                    Toast.makeText(this, "Topic Mastered! 🏆 Repeat option unlocked!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Progress updated to $newProgress%! 🎯", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadSubjectSpecificTopics() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)
            .orderByChild("subject").equalTo(subjectName)

        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                topicList.clear()
                for (ds in snapshot.children) {
                    val topic = ds.getValue(TopicModel::class.java)
                    topic?.let { topicList.add(it) }
                }
                adapter.updateList(topicList)
                // Dashboard update thaya pachi animation refresh karo
                findViewById<RecyclerView>(R.id.rvSubjectTopics).scheduleLayoutAnimation()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@SubjectDetailActivity, "Error loading data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showAddTopicDialog(subjectName: String) {
        val dialogView = layoutInflater.inflate(R.layout.layout_add_topic_dialog, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Animation mate: window background transparent karvu padse
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Animation style (res/values/styles.xml ma add karvo padse)
        dialog.window?.attributes?.windowAnimations = R.style.DialogAnimationForSubDetailToAddTopic

        val etName = dialogView.findViewById<TextInputEditText>(R.id.etDialogTopicName)
        val btnAdd = dialogView.findViewById<Button>(R.id.btnDialogAdd)

        btnAdd.setOnClickListener {
            val topicName = etName.text.toString().trim()
            if (topicName.isNotEmpty()) {
                saveTopicToFirebase(topicName, subjectName)
                dialog.dismiss()
            } else {
                etName.error = "Enter Topic Name"
            }
        }

        dialog.show()
    }

    private fun saveTopicToFirebase(name: String, subject: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)
        val topicId = ref.push().key ?: return

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val calendar = Calendar.getInstance()

        val studyDate = sdf.format(calendar.time) // Aje

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val r1 = sdf.format(calendar.time) // Kale

        calendar.add(Calendar.DAY_OF_YEAR, 2)
        val r2 = sdf.format(calendar.time)

        calendar.add(Calendar.DAY_OF_YEAR, 4)
        val r3 = sdf.format(calendar.time)

        calendar.add(Calendar.DAY_OF_YEAR, 7)
        val r4 = sdf.format(calendar.time)

        // HashMap vaprvathi khali nichena 10 fields j database ma jase
        val topicData = mapOf(
            "id" to topicId,
            "topicName" to name,
            "subject" to subject,
            "studyDate" to studyDate,
            "rev1" to r1,
            "rev2" to r2,
            "rev3" to r3,
            "rev4" to r4,
            "progress" to 20
        )

        ref.child(topicId).setValue(topicData).addOnSuccessListener {
            Toast.makeText(this, "Topic added to your brain stack! 🧠", Toast.LENGTH_SHORT).show()
        }
    }
}