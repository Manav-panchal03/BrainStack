package com.example.brainstack

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.CountDownLatch

class RevisionReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.failure()
        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        val latch = CountDownLatch(1)
        var result = Result.success()

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var pendingCount = 0
                for (ds in snapshot.children) {
                    val topic = ds.getValue(TopicModel::class.java) ?: continue
                    
                    var isDueToday = false
                    for (child in ds.children) {
                        if (child.key?.startsWith("rev") == true && child.value == today) {
                            isDueToday = true
                            break
                        }
                    }

                    if (isDueToday && topic.lastRevisionDate != today) {
                        pendingCount++
                    }
                }

                if (pendingCount > 0) {
                    showNotification("BrainStack Reminder 🧠", "$pendingCount topics are waiting for revision! 🔥")
                }
                latch.countDown()
            }
            override fun onCancelled(error: DatabaseError) {
                result = Result.retry()
                latch.countDown()
            }
        })

        try {
            latch.await()
        } catch (e: InterruptedException) {
            return Result.retry()
        }

        return result
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "study_reminders"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Daily Reminders", NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 
            0, 
            intent, 
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        manager.notify(1001, builder.build())
    }
}
