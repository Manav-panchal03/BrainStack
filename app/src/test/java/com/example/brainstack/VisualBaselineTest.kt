package com.example.brainstack

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class VisualBaselineTest {

    @Test
    fun captureProfileInitialState() {
        val baseContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(baseContext, R.style.Theme_BrainStack)
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.fragment_profile, null, false)

        measureAndLayout(view, 1080)
        ShadowLooper.idleMainLooper()

        val bitmap = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        view.draw(canvas)

        saveScreenshot(bitmap, "testProfileLayout_01_initial")
    }

    @Test
    fun captureProfilePopulatedState() {
        val baseContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(baseContext, R.style.Theme_BrainStack)
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.fragment_profile, null, false)

        view.findViewById<TextView>(R.id.tvProfileName).text = "Manav Panchal"
        view.findViewById<TextView>(R.id.tvProfileEmail).text = "gymrat0309@gmail.com"
        view.findViewById<TextView>(R.id.tvCurrentStreak).text = "5"
        view.findViewById<TextView>(R.id.tvDisplayFullName).text = "Manav Panchal"
        view.findViewById<TextView>(R.id.tvDisplayStudyField).text = "Information Technology"
        view.findViewById<TextView>(R.id.tvDisplayCity).text = "Bilimora"
        view.findViewById<TextView>(R.id.tvDisplayAddress).text = "123 BrainStack Way"

        measureAndLayout(view, 1080)
        ShadowLooper.idleMainLooper()

        val bitmap = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        view.draw(canvas)

        saveScreenshot(bitmap, "testProfileLayout_02_populatedData")
    }

    private fun measureAndLayout(view: View, widthPx: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    }

    private fun saveScreenshot(bitmap: Bitmap, fileName: String) {
        val buildDir = File("build/outputs/screenshots/${this::class.java.simpleName}")
        if (!buildDir.exists()) {
            buildDir.mkdirs()
        }
        val file = File(buildDir, "$fileName.png")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            println("SCREENSHOT_DIR: ${buildDir.absolutePath}")
        } catch (e: IOException) {
            e.printStackTrace()
        }

        val artifactDir = File("C:/Manav/BrainStack/migration_artifacts/before_screenshots")
        if (!artifactDir.exists()) {
            artifactDir.mkdirs()
        }
        val artifactFile = File(artifactDir, "$fileName.png")
        try {
            FileOutputStream(artifactFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
