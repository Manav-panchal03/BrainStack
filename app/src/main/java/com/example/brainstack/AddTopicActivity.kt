package com.example.brainstack

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTopicActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_topic)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference

        findViewById<MaterialButton>(R.id.btnSaveTopic).setOnClickListener {
            val name = findViewById<TextInputEditText>(R.id.etTopicName).text.toString().trim()
            val subject = findViewById<TextInputEditText>(R.id.etSubject).text.toString().trim()

            if (name.isNotEmpty() && subject.isNotEmpty()) {
                saveTopicWithRule(name, subject)
            }
        }

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun saveTopicWithRule(name: String, subject: String) {
        val userId = auth.currentUser?.uid ?: return
        val topicId = database.child(userId).child("topics").push().key ?: return

        // Date Formatting
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val calendar = Calendar.getInstance()

        // --- DAY 0: STUDY DATE (AJE) ---
        val studyDate = sdf.format(calendar.time)

        // --- DAY 1: REVISION 1 (KALE) ---
        calendar.add(Calendar.DAY_OF_YEAR, 1) // +1 divas
        val r1 = sdf.format(calendar.time)

        // --- DAY 3: REVISION 2 (+2 DIVAS) ---
        calendar.add(Calendar.DAY_OF_YEAR, 2) // Day 1 + 2 = Day 3
        val r2 = sdf.format(calendar.time)

        // --- DAY 7: REVISION 3 (+4 DIVAS) ---
        calendar.add(Calendar.DAY_OF_YEAR, 4) // Day 3 + 4 = Day 7
        val r3 = sdf.format(calendar.time)

        // --- DAY 14: REVISION 4 (+7 DIVAS) ---
        calendar.add(Calendar.DAY_OF_YEAR, 7) // Day 7 + 7 = Day 14
        val r4 = sdf.format(calendar.time)

        val topicData = mapOf(
            "id" to topicId,
            "topicName" to name,
            "subject" to subject,
            "studyDate" to studyDate,
            "rev1" to r1,
            "rev2" to r2,
            "rev3" to r3,
            "rev4" to r4,
            "progress" to 20 // Starting progress
        )

        database.child("topics").child(userId).child(topicId).setValue(topicData)
            .addOnSuccessListener {
                Toast.makeText(this, "Topic added to your brain stack! 🧠", Toast.LENGTH_SHORT).show()
                finish() // Go back to Home
            }
    }
}