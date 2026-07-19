package com.example.brainstack

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import com.airbnb.lottie.LottieAnimationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ProfileFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvCurrentStreak: TextView
    private lateinit var tvDisplayFullName: TextView
    private lateinit var tvDisplayStudyField: TextView
    private lateinit var tvDisplayCity: TextView
    private lateinit var tvDisplayAddress: TextView
    private lateinit var lottieStreakFire: LottieAnimationView
    private lateinit var llInfoCards: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        auth = FirebaseAuth.getInstance()
        initializeViews(view)

        // ડેટા લોડ કરો
        loadUserProfile()
        loadUserStatistics()

        // એક્શન લિસ્ટનર્સ સેટઅપ
        setupClickListeners(view)

        return view
    }

    private fun initializeViews(view: View) {
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvCurrentStreak = view.findViewById(R.id.tvCurrentStreak)

        tvDisplayFullName = view.findViewById(R.id.tvDisplayFullName)
        tvDisplayStudyField = view.findViewById(R.id.tvDisplayStudyField)
        tvDisplayCity = view.findViewById(R.id.tvDisplayCity)
        tvDisplayAddress = view.findViewById(R.id.tvDisplayAddress)

        lottieStreakFire = view.findViewById(R.id.lottieStreakFire)
        llInfoCards = view.findViewById(R.id.llInfoCards)
    }

    private fun loadUserProfile() {
        val user = auth.currentUser
        if (user != null) {
            tvProfileName.text = user.displayName ?: "Manav Panchal"
            tvProfileEmail.text = user.email ?: "gymrat0309@gmail.com"
        }
    }

    private fun loadUserStatistics() {
        val userId = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance()

        val userRef = database.getReference("users").child(userId)
        userRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isAdded) {
                    val fullName = snapshot.child("fullName").value?.toString() ?: "Manav Panchal"
                    val studyField = snapshot.child("studyField").value?.toString() ?: "I.T."
                    val city = snapshot.child("city").value?.toString() ?: "Bilimora"
                    val address = snapshot.child("address").value?.toString() ?: "Society"
                    val streak = snapshot.child("currentStreak").getValue(Int::class.java) ?: 0

                    tvProfileName.text = fullName
                    tvDisplayFullName.text = fullName
                    tvDisplayStudyField.text = studyField
                    tvDisplayCity.text = city
                    tvDisplayAddress.text = address
                    tvCurrentStreak.text = "$streak"

                    // લૂપ એનિમેશન ચાલુ કરો
                    lottieStreakFire.playAnimation()

                    // સ્મૂધ એનિમેશન
                    val fade_in = AnimationUtils.loadAnimation(context, R.anim.fade_in_profile)
                    llInfoCards.startAnimation(fade_in)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setupClickListeners(view: View) {

        view.findViewById<RelativeLayout>(R.id.rlEditFullName).setOnClickListener {
            showEditDialog("fullName", "Full Name", tvDisplayFullName.text.toString())
        }
        view.findViewById<RelativeLayout>(R.id.rlEditStudyField).setOnClickListener {
            showEditDialog("studyField", "Field of Study", tvDisplayStudyField.text.toString())
        }
        view.findViewById<RelativeLayout>(R.id.rlEditCity).setOnClickListener {
            showEditDialog("city", "City", tvDisplayCity.text.toString())
        }
        view.findViewById<RelativeLayout>(R.id.rlEditAddress).setOnClickListener {
            showEditDialog("address", "Address", tvDisplayAddress.text.toString())
        }

    }

    private fun showEditDialog(dbField: String, title: String, currentValue: String) {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.layout_edit_field_dialog) // તમારું કસ્ટમ એડિટ ડાયલોગ લેઆઉટ
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvDialogTitle = dialog.findViewById<TextView>(R.id.tvDialogTitle)
        val etValue = dialog.findViewById<EditText>(R.id.etDialogValue)
        val btnSave = dialog.findViewById<Button>(R.id.btnSave)
        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)

        tvDialogTitle.text = "Update $title"
        etValue.setText(currentValue)

        btnSave.setOnClickListener {
            val newValue = etValue.text.toString().trim()
            if (newValue.isNotEmpty()) {
                val userId = auth.currentUser?.uid
                if (userId != null) {
                    FirebaseDatabase.getInstance().getReference("users").child(userId)
                        .child(dbField).setValue(newValue)
                        .addOnSuccessListener {
                            Toast.makeText(context, "$title updated successfully!", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Failed to update", Toast.LENGTH_SHORT).show()
                        }
                }
            } else {
                etValue.error = "Field cannot be empty"
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

   }