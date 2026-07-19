package com.example.brainstack

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class LibraryFragment : Fragment() {

    private lateinit var rvLibrary: RecyclerView
    private lateinit var subjectAdapter: SubjectAdapter
    private var subjectList = mutableListOf<String>()
    private lateinit var tvEmpty: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_library, container, false)

        // UI Setup
        rvLibrary = view.findViewById(R.id.rvLibrary)
        tvEmpty = view.findViewById(R.id.tvNoSubjects) // XML ma ID add karjo

        // 2 Columns Grid Layout
        rvLibrary.layoutManager = GridLayoutManager(requireContext(), 2)

        subjectAdapter = SubjectAdapter(subjectList, { subjectName ->
            // Click: Open Subject Details
            val intent = Intent(requireContext(), SubjectDetailActivity::class.java)
            intent.putExtra("SUBJECT_NAME", subjectName)
            startActivity(intent)
        }, { subjectName ->
            // Long Click: Subject Options
            showSubjectOptionsDialog(subjectName)
        })

        rvLibrary.adapter = subjectAdapter

        loadAllSubjects()

        return view
    }

    private fun loadAllSubjects() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tempSet = mutableSetOf<String>()

                for (ds in snapshot.children) {
                    val subject = ds.child("subject").getValue(String::class.java)
                    subject?.let { tempSet.add(it) }
                }

                subjectList.clear()
                subjectList.addAll(tempSet.sorted()) // Alphabetical order mate
                subjectAdapter.updateList(subjectList)

                // Visibility logic
                if (subjectList.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    rvLibrary.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    rvLibrary.visibility = View.VISIBLE
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun showSubjectOptionsDialog(subjectName: String) {
        val options = arrayOf("Rename Subject", "Delete Subject")
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(subjectName)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showRenameSubjectDialog(subjectName)
                    1 -> showDeleteConfirmation(subjectName)
                }
            }.show()
    }

    private fun showRenameSubjectDialog(oldName: String) {
        val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Rename Subject")
        val input = android.widget.EditText(requireContext())
        input.setText(oldName)
        builder.setView(input)

        builder.setPositiveButton("Update") { _, _ ->
            val newName = input.text.toString().trim()
            if (newName.isNotEmpty() && newName != oldName) {
                updateSubjectInAllTopics(oldName, newName)
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun updateSubjectInAllTopics(oldName: String, newName: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.orderByChild("subject").equalTo(oldName)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val updates = mutableMapOf<String, Any?>()
                    for (ds in snapshot.children) {
                        updates["${ds.key}/subject"] = newName
                    }
                    ref.updateChildren(updates)
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun showDeleteConfirmation(subjectName: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Delete Everything?")
            .setMessage("All units in '$subjectName' will be deleted. Process is irreversible!")
            .setPositiveButton("Delete") { _, _ ->
                deleteAllTopicsBySubject(subjectName)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAllTopicsBySubject(subjectName: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.orderByChild("subject").equalTo(subjectName)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (ds in snapshot.children) {
                        ds.ref.removeValue()
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

}