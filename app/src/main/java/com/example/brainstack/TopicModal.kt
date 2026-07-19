package com.example.brainstack

import com.google.firebase.database.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@IgnoreExtraProperties
data class TopicModel(
    val id: String? = null,
    val topicName: String? = null,
    val subject: String? = null,
    val studyDate: String? = null,
    val rev1: String? = null,
    val rev2: String? = null,
    val rev3: String? = null,
    val rev4: String? = null,
    val rev5: String? = null,
    val rev6: String? = null,
    val rev7: String? = null,
    val rev8: String? = null,
    val rev9: String? = null,
    val rev10: String? = null,
    val rev11: String? = null,
    val rev12: String? = null,
    val rev13: String? = null,
    val rev14: String? = null,
    val rev15: String? = null,
    val rev16: String? = null,
    val rev17: String? = null,
    val rev18: String? = null,
    val rev19: String? = null,
    val rev20: String? = null,
    val progress: Int = 0,
    val status: String? = "pending",
    val lastRevisionDate: String? = ""
)
