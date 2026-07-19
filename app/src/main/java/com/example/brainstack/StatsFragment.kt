package com.example.brainstack

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class StatsFragment : Fragment() {

    private lateinit var barChart: BarChart
    private lateinit var pieChart: PieChart
    private lateinit var tvSummary: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_stats, container, false)

        barChart = view.findViewById(R.id.barChartStats)
        pieChart = view.findViewById(R.id.pieChartStats)
        tvSummary = view.findViewById(R.id.tvStatsSummary)

        loadAnalyticsData()
        return view
    }

    private fun loadAnalyticsData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("topics").child(userId)

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    var totalTopics = 0L
                    var completedCount = 0
                    var averageProgress = 0f
                    var progressSum = 0f
                    var needsWork = 0

                    for (ds in snapshot.children) {
                        totalTopics++
                        val progress = ds.child("progress").getValue(Int::class.java) ?: 0
                        progressSum += progress.toFloat()

                        if (progress >= 100) {
                            completedCount++
                        } else {
                            needsWork++
                        }
                    }

                    if (totalTopics > 0) {
                        averageProgress = progressSum / totalTopics
                    }

                    tvSummary.text = "Topics Covered: $totalTopics | Avg Progress: ${String.format("%.1f", averageProgress)}%"

                    // ગ્રાફ અપડેટ કરો
                    setupBarChart(totalTopics.toFloat(), completedCount.toFloat(), needsWork.toFloat())
                    setupPieChart(completedCount.toFloat(), needsWork.toFloat())
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Error handled gracefully
            }
        })
    }

    private fun setupBarChart(total: Float, completed: Float, pending: Float) {
        val entries = ArrayList<BarEntry>()
        entries.add(BarEntry(0f, total))
        entries.add(BarEntry(1f, completed))
        entries.add(BarEntry(2f, pending))

        val barDataSet = BarDataSet(entries, "Topic Analytics")
        barDataSet.colors = listOf(
            Color.parseColor("#3498db"),
            Color.parseColor("#2ecc71"),
            Color.parseColor("#e74c3c")
        )
        barDataSet.valueTextSize = 12f
        barDataSet.valueTextColor = Color.BLACK

        val barData = BarData(barDataSet)
        barChart.data = barData

        val labels = listOf("Total Topics", "Completed", "In Progress")
        val xAxis = barChart.xAxis
        xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawGridLines(false)

        barChart.axisRight.isEnabled = false
        barChart.setDrawValueAboveBar(true)
        barChart.description.isEnabled = false
        barChart.animateY(1500, Easing.EaseInOutQuad)
        barChart.invalidate()
    }

    private fun setupPieChart(completed: Float, pending: Float) {
        val entries = ArrayList<PieEntry>()
        entries.add(PieEntry(completed, "Mastered"))
        entries.add(PieEntry(pending, "In-Progress"))

        val pieDataSet = PieDataSet(entries, "Mastery Distribution")
        pieDataSet.sliceSpace = 3f
        pieDataSet.selectionShift = 5f
        pieDataSet.colors = mutableListOf(
            Color.parseColor("#2ecc71"),
            Color.parseColor("#f39c12")
        )

        val pieData = PieData(pieDataSet)
        pieData.setValueTextSize(12f)
        pieData.setValueTextColor(Color.WHITE)

        pieChart.data = pieData
        pieChart.description.isEnabled = false
        pieChart.setUsePercentValues(true)
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(Color.WHITE)
        pieChart.setTransparentCircleColor(Color.LTGRAY)
        pieChart.animateY(1500, Easing.EaseInOutQuad)
        pieChart.invalidate()
    }
}