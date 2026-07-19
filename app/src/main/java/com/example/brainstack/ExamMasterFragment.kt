package com.example.brainstack

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExamMasterFragment : Fragment() {

    private lateinit var etExamDate: EditText
    private lateinit var etSubjectName: EditText
    private lateinit var etChapters: EditText
    private lateinit var btnAddSubject: Button
    private lateinit var btnGeneratePlan: Button
    private lateinit var btnCopyBlueprint: ImageView
    private lateinit var tvRevisionPlan: TextView
    private lateinit var llSubjectsContainer: LinearLayout

    private val subjectList = mutableListOf<SubjectData>()

    data class SubjectData(val name: String, val date: String, val chapters: Int)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_exam_master, container, false)

        etExamDate = view.findViewById(R.id.etExamDate)
        etSubjectName = view.findViewById(R.id.etSubjectName)
        etChapters = view.findViewById(R.id.etChapters)
        btnAddSubject = view.findViewById(R.id.btnAddSubject)
        btnGeneratePlan = view.findViewById(R.id.btnGeneratePlan)
        btnCopyBlueprint = view.findViewById(R.id.btnCopyBlueprint)
        tvRevisionPlan = view.findViewById(R.id.RevisionMasterOutput)
        llSubjectsContainer = view.findViewById(R.id.llSubjectsContainer)

        etExamDate.setOnClickListener {
            showDatePicker()
        }

        btnAddSubject.setOnClickListener {
            addSubjectToList()
        }

        btnGeneratePlan.setOnClickListener {
            generateRevisionBlueprint()
        }

        btnCopyBlueprint.setOnClickListener {
            copyBlueprintToClipboard()
        }

        return view
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
            val selectedDate = Calendar.getInstance()
            selectedDate.set(selectedYear, selectedMonth, selectedDay)

            val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            etExamDate.setText(dateFormat.format(selectedDate.time))
        }, year, month, day)

        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun addSubjectToList() {
        val subjectName = etSubjectName.text.toString().trim()
        val chaptersStr = etChapters.text.toString().trim()
        val examDateStr = etExamDate.text.toString().trim()

        if (subjectName.isEmpty() || chaptersStr.isEmpty() || examDateStr.isEmpty()) {
            Toast.makeText(context, "Please fill in all subject details!", Toast.LENGTH_SHORT).show()
            return
        }

        val chapters = chaptersStr.toIntOrNull() ?: 0
        if (chapters <= 0) {
            Toast.makeText(context, "Invalid chapter count.", Toast.LENGTH_SHORT).show()
            return
        }

        val newSubject = SubjectData(subjectName, examDateStr, chapters)
        subjectList.add(newSubject)

        // UI માં સબ્જેક્ટ સ્ટૅક દેખાડો
        val subjectRow = TextView(requireContext())
        subjectRow.text = "• $subjectName ($chapters Chapters) — Exam: $examDateStr"
        subjectRow.textSize = 13f
        subjectRow.setPadding(8, 6, 8, 6)
        subjectRow.setTextColor(resources.getColor(R.color.black, null))
        llSubjectsContainer.addView(subjectRow)

        // ઇનપુટ ફિલ્ડ રીસેટ કરો
        etSubjectName.text?.clear()
        etChapters.text?.clear()
        etExamDate.text?.clear()

        Toast.makeText(context, "Subject added to stack!", Toast.LENGTH_SHORT).show()
        tvRevisionPlan.text = "Subject added. Add more or generate the blueprint."
    }

    private fun generateRevisionBlueprint() {
        if (subjectList.isEmpty()) {
            Toast.makeText(context, "Add at least one subject first!", Toast.LENGTH_SHORT).show()
            return
        }

        // બધી તારીખો અને શેડ્યૂલને કમ્બાઈન કરવા માટે Map બનાવીએ
        val combinedSchedule = mutableMapOf<String, MutableList<String>>()
        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())

        for (subjectData in subjectList) {
            val examDate = dateFormat.parse(subjectData.date)
            val todayCalendar = Calendar.getInstance()
            val diff = examDate?.time?.minus(todayCalendar.time.time) ?: 0

            // પરીક્ષાના આગલા દિવસ સુધીનું પ્લાનિંગ (1 દિવસ પહેલા સુધી)
            val daysLeft = (diff / (1000 * 60 * 60 * 24)).toInt() - 1

            if (daysLeft > 0) {
                val currentDayCal = Calendar.getInstance()
                currentDayCal.add(Calendar.DAY_OF_YEAR, 1) // આજ પછીના દિવસથી શરૂ

                for (i in 1..daysLeft) {
                    val formattedDate = dateFormat.format(currentDayCal.time)
                    val targetChapter = Math.ceil((i.toDouble() * subjectData.chapters) / daysLeft).toInt()

                    val entry = "• ${subjectData.name}: Chapter $targetChapter"

                    if (!combinedSchedule.containsKey(formattedDate)) {
                        combinedSchedule[formattedDate] = mutableListOf()
                    }
                    combinedSchedule[formattedDate]?.add(entry)

                    currentDayCal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }

        // આખા ટેબલને સળંગ ટેક્સ્ટમાં કન્વર્ટ કરો
        val stringBuilder = StringBuilder()
        stringBuilder.append("===================================\n")
        stringBuilder.append("   🤖 BRAINSTACK: MASTER BLUEPRINT \n")
        stringBuilder.append("===================================\n\n")

        for (date in combinedSchedule.keys.sorted()) {
            stringBuilder.append("📅 $date\n")
            val items = combinedSchedule[date]
            if (items != null) {
                for (item in items) {
                    stringBuilder.append("  $item\n")
                }
            }
            stringBuilder.append("-----------------------------------\n")
        }

        stringBuilder.append("\n✨ Good luck with your preparation, study hard!")

        tvRevisionPlan.text = stringBuilder.toString()

        val animation = AnimationUtils.loadAnimation(context, android.R.anim.fade_in)
        tvRevisionPlan.startAnimation(animation)
    }

    private fun copyBlueprintToClipboard() {
        val blueprintText = tvRevisionPlan.text.toString()
        if (blueprintText.isEmpty() || blueprintText.startsWith("Subject added")) {
            Toast.makeText(context, "No blueprint to copy yet!", Toast.LENGTH_SHORT).show()
            return
        }

        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Master Blueprint", blueprintText)
        clipboard.setPrimaryClip(clip)

        Toast.makeText(context, "Blueprint copied to clipboard! 📋", Toast.LENGTH_SHORT).show()
    }
}