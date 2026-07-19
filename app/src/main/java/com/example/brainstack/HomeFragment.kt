package com.example.brainstack

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var topicAdapter: TopicAdapter
    private var todayTopicList = mutableListOf<TopicModel>()


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    requireActivity(),
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        // FAB Setup - Add Topic Activity
        view.findViewById<ExtendedFloatingActionButton>(R.id.fabAddTopic).setOnClickListener {
            startActivity(Intent(requireContext(), AddTopicActivity::class.java))
        }

        // --- 1. Revisions RecyclerView Setup ---
        recyclerView = view.findViewById(R.id.rvRevisions)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        topicAdapter = TopicAdapter(todayTopicList, true) { selectedTopic ->
            showMarkAsReadDialog(selectedTopic)
            Toast.makeText(context, "Topic: ${selectedTopic.topicName}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = topicAdapter

        // --- 2. Data load karvanu start karo ---
        loadDataFromFirebase()
        setupDashboard()
        setupRecurringNotifications()

        return view
    }

    private fun loadDataFromFirebase() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val today = sdf.format(Date())

        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = sdf.format(cal.time)

        // --- Topics Loading to verify initial state ---
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    updateStreakUI(0)
                    val emptyView = view?.findViewById<TextView>(R.id.tvNoTasks)
                    emptyView?.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                    updateDashboardText("No Topics Yet!", "Add a topic to get started.")
                    return
                }

                // --- Streak Reset Logic ---
                userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(userSnapshot: DataSnapshot) {
                        val lastStreakDate = userSnapshot.child("lastStreakDate").getValue(String::class.java) ?: ""

                        // 🔥 સુધારો: જો લાસ્ટ સ્ટ્રીક ડેટ ખાલી હોય (નવો ટૉપિક બનાવ્યો હોય)
                        // અથવા ગઈકાલે કોઈ રિવિઝન ન કર્યું હોય તો સ્ટ્રીક 0 રહેવી જોઈએ.
                        if (lastStreakDate.isEmpty()) {
                            updateStreakUI(0)
                        } else if (lastStreakDate != today && lastStreakDate != yesterday) {
                            userRef.child("currentStreak").setValue(0)
                            updateStreakUI(0)
                        } else {
                            val currentStreak = userSnapshot.child("currentStreak").getValue(Int::class.java) ?: 0
                            updateStreakUI(currentStreak)
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        // --- Topics Loading with Visibility Logic ---
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val tempTodayList = mutableListOf<TopicModel>()

                for (ds in snapshot.children) {
                    val topic = ds.getValue(TopicModel::class.java) ?: continue

                    var isRevisionToday = false
                    for (child in ds.children) {
                        if (child.key?.startsWith("rev") == true && child.value == today) {
                            isRevisionToday = true
                            break
                        }
                    }

                    val isNotCompletedYet = topic.lastRevisionDate != today

                    if (isRevisionToday && isNotCompletedYet) {
                        tempTodayList.add(topic)
                    }
                }

                todayTopicList = tempTodayList
                // Method updated to your adapter's update method if needed
                topicAdapter.updateList(todayTopicList)

                handleEmptyViewLogic()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun handleEmptyViewLogic() {
        val emptyView = view?.findViewById<TextView>(R.id.tvNoTasks)
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        if (todayTopicList.isEmpty()) {
            emptyView?.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE

            FirebaseDatabase.getInstance().getReference("topics").child(userId)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (snapshot.exists()) {
                            // ચેક કરો કે ખરેખર કોઈ રિવિઝન કમ્પ્લીટ થયું છે કે નહીં
                            var hasCompletedAnyRevision = false
                            for (ds in snapshot.children) {
                                val topic = ds.getValue(TopicModel::class.java)
                                if (topic?.lastRevisionDate != null && topic.lastRevisionDate?.isNotEmpty() == true) {
                                    hasCompletedAnyRevision = true
                                    break
                                }
                            }

                            if (hasCompletedAnyRevision) {
                                checkAndUpdateStreak()
                            } else {
                                updateStreakUI(0)
                            }
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        } else {
            emptyView?.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun updateStreakUI(streak: Int) {
        val tvStreakCount = view?.findViewById<TextView>(R.id.tvStreakCount)
        tvStreakCount?.text = "$streak Days"

        val lottieFire = view?.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.lottieFire)
        if (streak > 0) {
            lottieFire?.playAnimation()
            lottieFire?.clearColorFilter()
        } else {
            lottieFire?.cancelAnimation()
            lottieFire?.progress = 0f
        }
    }

    private fun setupDashboard() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val calendar = Calendar.getInstance()
        val todayDate = sdf.format(calendar.time)

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowDate = sdf.format(calendar.time)

        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val todayTopics = mutableListOf<String>()
                val tomorrowTopics = mutableListOf<String>()

                for (ds in snapshot.children) {
                    val topic = ds.getValue(TopicModel::class.java) ?: continue

                    if (isDateMatching(ds, todayDate) && topic.lastRevisionDate != todayDate) {
                        todayTopics.add(topic.topicName ?: "Unknown")
                    }

                    if (isDateMatching(ds, tomorrowDate)) {
                        tomorrowTopics.add(topic.topicName ?: "Unknown")
                    }
                }

                if (snapshot.exists()) {
                    checkForMissedRevisions(snapshot, todayDate)
                }

                if (todayTopicList.isNotEmpty()) {
                    val completedCount = todayTopicList.count { it.lastRevisionDate == todayDate }
                    val totalCount = todayTopicList.size

                    if (completedCount == totalCount) {
                        updateDashboardText("All Revisions Completed! 🎉", "You've mastered today's goals.")
                        checkAndUpdateStreak()
                    } else {
                        updateDashboardText("Today: ${totalCount - completedCount} Pending", "You are $completedCount/$totalCount done!")
                    }
                }

                when {
                    todayTopics.isNotEmpty() -> {
                        val main = if (todayTopics.size == 1) "Today: ${todayTopics[0]}" else "Today: ${todayTopics.size} Topics Pending"
                        val sub = "Ready to master: ${todayTopics.joinToString(", ")}"
                        updateDashboardText(main, sub)
                    }
                    tomorrowTopics.isNotEmpty() -> {
                        val main = if (tomorrowTopics.size == 1) "Upcoming Tomorrow:\n ${tomorrowTopics[0]}" else "Upcoming Tomorrow:\n ${tomorrowTopics.size} Topics"
                        val sub = "Topics: ${tomorrowTopics.joinToString(", ")}"
                        updateDashboardText(main, sub)
                    }
                    else -> {
                        updateDashboardText("No Revisions Remaining Today!", "Relax or start a new topic")
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun isDateMatching(ds: DataSnapshot, date: String): Boolean {
        for (child in ds.children) {
            if (child.key?.startsWith("rev") == true && child.value == date) {
                return true
            }
        }
        return false
    }

    private fun checkForMissedRevisions(snapshot: DataSnapshot, todayDate: String) {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayDate = sdf.format(cal.time)

        for (ds in snapshot.children) {
            val topic = ds.getValue(TopicModel::class.java) ?: continue

            val isDueToday = isDateMatching(ds, todayDate)
            val isDueYesterday = isDateMatching(ds, yesterdayDate)

            if ((isDueYesterday && topic.lastRevisionDate != yesterdayDate && topic.lastRevisionDate != todayDate)) {
                val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
                val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)

                // સુધારેલ રેફરન્સ પાથ
                userRef.child("currentStreak").setValue(0)
                updateStreakUI(0)

                updateDashboardText("⚠️ Streak Interrupted", "You have missed a scheduled revision. Complete today to start fresh Day 1!")
                break
            }
        }
    }

    private fun updateDashboardText(mainText: String, subText: String) {
        val tvMain = view?.findViewById<TextView>(R.id.tvNoTasks)
        val tvSub = view?.findViewById<TextView>(R.id.tvRevisionDetails)

        tvMain?.visibility = View.VISIBLE
        tvMain?.text = mainText
        tvMain?.startAnimation(AnimationUtils.loadAnimation(context, R.anim.slide_up))
        tvSub?.text = subText
        tvSub?.startAnimation(AnimationUtils.loadAnimation(context, R.anim.slide_up))
    }

    private fun setupRecurringNotifications() {
        val constraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()

        // Changed interval to 1 hour as requested
        val reminderRequest = androidx.work.PeriodicWorkRequestBuilder<RevisionReminderWorker>(1, java.util.concurrent.TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        // Use KEEP so it doesn't reset and trigger immediately every time you open the HomeFragment
        androidx.work.WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "RevisionReminder",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            reminderRequest
        )
    }

    private fun checkAndUpdateStreak() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        val topicRef = FirebaseDatabase.getInstance().getReference("topics").child(userId)
        topicRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                // ચેક કરો કે યુઝરે કોઈ રિવિઝન કમ્પ્લીટ કર્યું છે કે નહીં.
                var hasCompletedAnyRevision = false
                for (ds in snapshot.children) {
                    val topic = ds.getValue(TopicModel::class.java)
                    if (topic?.lastRevisionDate != null && topic.lastRevisionDate?.isNotEmpty() == true) {
                        hasCompletedAnyRevision = true
                        break
                    }
                }

                // જો કોઈ રિવિઝન ન કર્યું હોય તો સ્ટ્રીક વધારવી નહીં.
                if (!hasCompletedAnyRevision) {
                    updateStreakUI(0)
                    return
                }

                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val yesterdayDate = sdf.format(cal.time)
                val todayDate = sdf.format(Date())

                userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(userSnapshot: DataSnapshot) {
                        val lastDate = userSnapshot.child("lastStreakDate").getValue(String::class.java) ?: ""
                        var currentStreak = userSnapshot.child("currentStreak").getValue(Int::class.java) ?: 0

                        if (lastDate != todayDate) {
                            if (lastDate == yesterdayDate) {
                                currentStreak += 1
                            } else {
                                currentStreak = 1
                            }

                            val updates = mapOf(
                                "currentStreak" to currentStreak,
                                "lastStreakDate" to todayDate
                            )
                            userRef.updateChildren(updates).addOnSuccessListener {
                                showStreakSuccessDialog(currentStreak)
                                updateStreakUI(currentStreak)
                                triggerStreakEffect(currentStreak)
                            }
                        } else {
                            updateStreakUI(currentStreak)
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun triggerStreakEffect(streakCount: Int) {
        val lottieFire = view?.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.lottieFire)
        val tvStreak = view?.findViewById<TextView>(R.id.tvStreakCount)

        tvStreak?.text = "$streakCount Days"
        lottieFire?.apply {
            playAnimation()
            speed = 1.5f
        }
        Toast.makeText(context, "Boom! 🔥 Streak Updated: $streakCount Days", Toast.LENGTH_SHORT).show()
    }

    private fun showStreakSuccessDialog(newStreak: Int) {
        val context = context ?: return
        val dialog = android.app.Dialog(context, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
        dialog.setContentView(R.layout.layout_streak_dialog)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvCount = dialog.findViewById<TextView>(R.id.tvBigStreakCount)
        val lottieFire = dialog.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.lottieFireMain)
        val lottieConfetti = dialog.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.lottieConfetti)
        val root = dialog.findViewById<View>(R.id.streakRootLayout)

        tvCount.text = "$newStreak Days"
        dialog.show()

        lottieFire.playAnimation()
        lottieConfetti.playAnimation()

        val handler = Handler(Looper.getMainLooper())
        val dismissTask = Runnable { if (dialog.isShowing) dialog.dismiss() }
        handler.postDelayed(dismissTask, 10000)

        root.setOnClickListener {
            handler.removeCallbacks(dismissTask)
            dialog.dismiss()
        }
    }

    private fun showMarkAsReadDialog(topic: TopicModel) {
        val dialog = android.app.Dialog(requireContext())
        dialog.setContentView(R.layout.layout_mark_as_read_dialog)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val btnConfirm = dialog.findViewById<android.widget.Button>(R.id.btnConfirm)
        val btnCancel = dialog.findViewById<android.widget.Button>(R.id.btnCancel)
        val lottie = dialog.findViewById<com.airbnb.lottie.LottieAnimationView>(R.id.lottieSuccess)
        val tvTitle = dialog.findViewById<TextView>(R.id.tvDialogTitle)

        tvTitle.text = "Finish ${topic.topicName}?"

        btnConfirm.setOnClickListener {
            lottie.playAnimation()

            Handler(Looper.getMainLooper()).postDelayed({
                markTopicAsRead(topic)
                dialog.dismiss()
            }, 800)
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun markTopicAsRead(topic: TopicModel) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val topicId = topic.id ?: return

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayDate = sdf.format(Date())

        val currentProgress = topic.progress
        val newProgress = currentProgress + 20

        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId).child(topicId)

        if (newProgress <= 100) {
            val updates = mapOf(
                "progress" to newProgress,
                "lastRevisionDate" to todayDate
            )

            ref.updateChildren(updates).addOnSuccessListener {
                if (isAdded) {
                    Toast.makeText(context, "Progress: $newProgress% | Great job! 📚", Toast.LENGTH_SHORT).show()
                    // 🔥 રિવિઝન પૂર્ણ થતા જ સ્ટ્રીકને યોગ્ય રીતે વધારવા માટે અહીં ચેક કરો
                    checkAndUpdateStreak()
                }
            }.addOnFailureListener {
                Toast.makeText(context, "Update failed!", Toast.LENGTH_SHORT).show()
            }
        } else {
            ref.child("lastRevisionDate").setValue(todayDate)
            Toast.makeText(context, "Topic already mastered! 🏆", Toast.LENGTH_SHORT).show()
        }
    }
}