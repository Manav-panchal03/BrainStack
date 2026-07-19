package com.example.brainstack

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class CalendarFragment : Fragment() {

    private lateinit var calendarView: CalendarView
    private lateinit var recyclerView: RecyclerView
    private lateinit var topicAdapter: TopicAdapter
    private lateinit var tvNoTasks: TextView
    private var scheduleList = mutableListOf<TopicModel>() // Corrected dynamic typing structure

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_calendar, container, false)

        val toolbar = view.findViewById<Toolbar>(R.id.toolbar)
        (activity as? AppCompatActivity)?.setSupportActionBar(toolbar)

        calendarView = view.findViewById(R.id.calendarView)
        recyclerView = view.findViewById(R.id.rvSchedule)
        tvNoTasks = view.findViewById(R.id.tvNoTasksSchedule)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        topicAdapter = TopicAdapter(scheduleList, false) { selectedTopic ->
            // Card click par khali preview thase, full schedule dialog 3-dot thi j khulse
        }
        recyclerView.adapter = topicAdapter

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val today = sdf.format(Date())
        loadScheduleForDate(today)

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val selectedDate = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
            loadScheduleForDate(selectedDate)
        }

        return view
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.calendar_menu, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_manage_subjects -> {
                showSubjectsBottomSheet()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadScheduleForDate(date: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                scheduleList.clear()
                for (ds in snapshot.children) {
                    var isScheduledForThisDate = false

                    for (field in ds.children) {
                        val key = field.key ?: ""
                        val value = field.value.toString()

                        if (key.startsWith("rev") && value == date) {
                            isScheduledForThisDate = true
                            break
                        }
                    }

                    if (isScheduledForThisDate) {
                        val topic = ds.getValue(TopicModel::class.java)
                        topic?.let { scheduleList.add(it) }
                    }
                }

                topicAdapter.updateList(scheduleList)

                if (scheduleList.isEmpty()) {
                    tvNoTasks.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                    tvNoTasks.text = "No revisions scheduled for $date"
                } else {
                    tvNoTasks.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun addSlotToContainer(
        container: LinearLayout,
        label: String,
        date: String?,
        isLocked: Boolean,
        isDeletable: Boolean
    ) {
        val slotView = layoutInflater.inflate(R.layout.item_edit_slot, null)
        val tvLabel = slotView.findViewById<TextView>(R.id.tvSlotLabel)
        val tvDate = slotView.findViewById<TextView>(R.id.tvSlotDate)
        val ivLock = slotView.findViewById<android.widget.ImageView>(R.id.ivLockStatus)
        val btnDelete = slotView.findViewById<android.widget.ImageView>(R.id.btnDeleteSlot)

        tvLabel.text = label
        tvDate.text = date ?: "Select Date"

        if (isLocked) {
            ivLock.visibility = View.VISIBLE
            btnDelete.visibility = View.GONE
            slotView.alpha = 0.5f
            slotView.isEnabled = false
        } else {
            ivLock.visibility = View.GONE

            if (isDeletable) {
                btnDelete.visibility = View.VISIBLE
                btnDelete.setOnClickListener {
                    container.removeView(slotView)
                    for (i in 0 until container.childCount) {
                        val v = container.getChildAt(i)
                        v.findViewById<TextView>(R.id.tvSlotLabel).text = "Revision ${i + 1}"
                    }
                }
            } else {
                btnDelete.visibility = View.GONE
            }

            slotView.setOnClickListener {
                showDatePicker(tvDate) { /* Date updated directly */ }
            }
        }
        container.addView(slotView)
    }

    private fun showDatePicker(textView: TextView, onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        android.app.DatePickerDialog(
            requireContext(),
            { _, y, m, d ->
                val date = String.format("%02d/%02d/%d", d, m + 1, y)
                textView.text = date
                onDateSelected(date)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showSubjectsBottomSheet() {
        val dialog = BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme)
        val view = layoutInflater.inflate(R.layout.layout_subject_selector, null)
        dialog.setContentView(view)

        // Adjusting soft input for full bottom sheet usability
        dialog.window?.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        )

        val bottomSheet = dialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        )

        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.skipCollapsed = true
            behavior.isDraggable = true
            it.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        }

        val container = view.findViewById<LinearLayout>(R.id.llSubjectContainer)
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val subjects = mutableSetOf<String>()

                for (ds in snapshot.children) {
                    val subject = ds.child("subject").value?.toString()
                    if (subject != null) subjects.add(subject)
                }

                container.removeAllViews()

                subjects.forEach { subjectName ->
                    val tvSub = TextView(requireContext()).apply {
                        text = subjectName
                        textSize = 16f
                        setPadding(16, 24, 16, 24)
                        setTextColor(resources.getColor(android.R.color.black))
                        setBackgroundResource(R.drawable.bg_date_box)

                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            setMargins(0, 8, 0, 8)
                        }
                    }

                    tvSub.setOnClickListener {
                        dialog.dismiss()
                        showTopicsForSubject(subjectName)
                    }

                    container.addView(tvSub)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        dialog.show()
    }

    private fun showTopicsForSubject(subject: String) {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.layout_topic_selector, null)
        dialog.setContentView(view)

        val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.skipCollapsed = true
            it.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        }

        val container = view.findViewById<LinearLayout>(R.id.llTopicContainer)
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.orderByChild("subject").equalTo(subject)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    container.removeAllViews()
                    for (ds in snapshot.children) {
                        val topic = ds.getValue(TopicModel::class.java)
                        if (topic != null) {
                            val tvTopic = TextView(requireContext()).apply {
                                text = topic.topicName
                                textSize = 16f
                                setPadding(16, 20, 16, 20)
                                setBackgroundResource(R.drawable.bg_date_box)
                                val params = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                )
                                params.setMargins(0, 8, 0, 8)
                                layoutParams = params
                            }

                            tvTopic.setOnClickListener {
                                dialog.dismiss()
                                showEditScheduleDialog(topic)
                            }
                            container.addView(tvTopic)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
        dialog.show()
    }

    private fun showEditScheduleDialog(topic: TopicModel) {
        val dialog = BottomSheetDialog(requireContext())
        val dialogView = layoutInflater.inflate(R.layout.layout_edit_schedule, null)
        dialog.setContentView(dialogView)

        val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            it.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
            behavior.peekHeight = 1600
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        val tvHeader = dialogView.findViewById<TextView>(R.id.tvTopicNameHeader)
        val container = dialogView.findViewById<LinearLayout>(R.id.llSlotsContainer)
        val btnSave = dialogView.findViewById<android.widget.Button>(R.id.btnSaveSchedule)
        val btnAddExtra = dialogView.findViewById<android.widget.Button>(R.id.btnAddExtraRev)

        tvHeader.text = topic.topicName

        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null && topic.id != null) {
            FirebaseDatabase.getInstance().getReference("topics")
                .child(userId).child(topic.id!!)
                .get().addOnSuccessListener { snapshot ->
                    container.removeAllViews()

                    var i = 1
                    var isDefaultLoaded = false
                    val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

                    while (snapshot.hasChild("rev$i")) {
                        isDefaultLoaded = true
                        val dateVal = snapshot.child("rev$i").value?.toString() ?: ""
                        val isDeletable = i > 4

                        // **સુધારેલ લોજિક:** જો રિવિઝનની તારીખ આજની તારીખ કે તેના પહેલાંની હોય, તો તે લૉક થઈ જશે.
                        val isLocked = dateVal.isNotEmpty() && (dateVal == topic.lastRevisionDate || compareDates(dateVal, todayStr))

                        addSlotToContainer(container, "Revision $i", dateVal, isLocked, isDeletable)
                        i++
                    }

                    if (!isDefaultLoaded) {
                        val defaultSlots = listOfNotNull(topic.rev1, topic.rev2, topic.rev3, topic.rev4)
                        defaultSlots.forEachIndexed { index, date ->
                            val isLocked = date.isNotEmpty() && (date == topic.lastRevisionDate || compareDates(date, todayStr))
                            addSlotToContainer(container, "Revision ${index + 1}", date, isLocked, isDeletable = false)
                        }
                    }
                }
        }

        btnAddExtra.setOnClickListener {
            val nextRevIndex = container.childCount + 1
            addSlotToContainer(container, "Revision $nextRevIndex", "Select Date", isLocked = false, isDeletable = true)
            dialogView.post {
                val scrollView = dialogView.findViewById<android.widget.ScrollView>(R.id.dialogScrollView)
                scrollView?.fullScroll(View.FOCUS_DOWN)
            }
        }

        btnSave.setOnClickListener {
            val userIdObj = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener
            val topicRef = FirebaseDatabase.getInstance().getReference("topics").child(userIdObj).child(topic.id!!)

            topicRef.get().addOnSuccessListener { snapshot ->
                val updates = mutableMapOf<String, Any?>()

                var k = 1
                while (snapshot.hasChild("rev$k")) {
                    updates["rev$k"] = null
                    k++
                }

                for (i in 0 until container.childCount) {
                    val slotView = container.getChildAt(i)
                    val dateText = slotView.findViewById<TextView>(R.id.tvSlotDate).text.toString()

                    if (dateText != "Select Date") {
                        updates["rev${i + 1}"] = dateText
                    }
                }

                topicRef.updateChildren(updates).addOnSuccessListener {
                    Toast.makeText(context, "Schedule Updated! 📅", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    // Helper function to check if the revision date is past or equal to a current one
    private fun compareDates(d1: String, d2: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date1 = sdf.parse(d1)
            val date2 = sdf.parse(d2)
            if (date1 != null && date2 != null) {
                !date1.after(date2) // True if date1 <= date2
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
}