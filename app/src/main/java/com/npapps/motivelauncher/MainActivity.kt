package com.npapps.motivelauncher


import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var dateText: TextView
    private lateinit var timeText: TextView
    private lateinit var pm: PackageManager
    private val handler = Handler(Looper.getMainLooper())
    private val timeReceiver = TimeReceiver()

    // System Stats
    private lateinit var ramStatusText: TextView
    private lateinit var cpuStatusText: TextView
    private lateinit var storageStatusText: TextView
    private val statsHandler = Handler(Looper.getMainLooper())
    private var lastCpuTotalTime: Long = 0
    private var lastCpuIdleTime: Long = 0

    private val statsUpdateRunnable = object : Runnable {
        override fun run() {
            updateSystemStats()
            statsHandler.postDelayed(this, 10000) // Update every 10 seconds
        }
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            updateDateTime()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        pm = packageManager

        // This is the new, correct way to handle the back button for a launcher
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Do nothing. This will prevent the activity from being destroyed and relaunched.
            }
        })

        val rootView = findViewById<LinearLayout>(R.id.root)
        rootView.setOnLongClickListener {
            startActivity(Intent(this, LauncherSettingsActivity::class.java))
            true // Consume the long click
        }

        dateText = findViewById(R.id.dateText)
        timeText = findViewById(R.id.timeText)
        ramStatusText = findViewById(R.id.ram_status)
        cpuStatusText = findViewById(R.id.cpu_status)
        storageStatusText = findViewById(R.id.storage_status)

        // Bottom dock - with dynamic package name resolution
        val dialerPackage = getDefaultDialerPackage()
        setAppIconAndClick(R.id.phone, dialerPackage, fallbackIntent = Intent(Intent.ACTION_DIAL), drawableId = R.drawable.ic_phone)

        val smsPackage = getDefaultSmsPackage()
        setAppIconAndClick(R.id.message, smsPackage, fallbackIntent = Intent(Intent.ACTION_VIEW).setData(Uri.parse("sms:")), drawableId = R.drawable.ic_message)

        val cameraPackage = getDefaultCameraPackage()
        setAppIconAndClick(R.id.camera, cameraPackage, fallbackIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE), drawableId = R.drawable.ic_camera)

        val browserPackage = getDefaultBrowserPackage()
        setAppIconAndClick(R.id.chrome, browserPackage, fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://www.google.com")), drawableId = R.drawable.ic_chrome)

        // All apps button
        findViewById<Button>(R.id.allAppsBtn).setOnClickListener {
            startActivity(Intent(this, AppDrawerActivity::class.java))
        }

        // Set initial time
        updateDateTime()
    }

    override fun onResume() {
        super.onResume()
        // Start updating time every second
        handler.post(updateRunnable)
        statsHandler.post(statsUpdateRunnable)

        // Register receiver for minute-by-minute updates and date changes
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        registerReceiver(timeReceiver, filter)
        // Load and display favorites
        loadAndDisplayFavorites()
    }

    override fun onPause() {
        super.onPause()
        // Stop updating time to save battery
        handler.removeCallbacks(updateRunnable)
        statsHandler.removeCallbacks(statsUpdateRunnable)
        unregisterReceiver(timeReceiver)
    }

    private fun loadAndDisplayFavorites() {
        val prefs = getSharedPreferences("favorites", Context.MODE_PRIVATE)
        val app1 = prefs.getString("favorite_app_1", "com.google.android.youtube")
        val app2 = prefs.getString("favorite_app_2", "com.openai.chatgpt")
        val app3 = prefs.getString("favorite_app_3", "com.whatsapp")
        val app4 = prefs.getString("favorite_app_4", "com.whatsapp.w4b")

        setAppIconAndClick(R.id.app1, app1)
        setAppIconAndClick(R.id.app2, app2)
        setAppIconAndClick(R.id.app3, app3)
        setAppIconAndClick(R.id.app4, app4)
    }

    private fun updateDateTime() {
        val now = Date()
        val dateFmt = SimpleDateFormat("EEEE, MMM dd yyyy", Locale.getDefault())
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        dateText.text = dateFmt.format(now).uppercase(Locale.getDefault())
        timeText.text = timeFmt.format(now)
    }

    private fun updateSystemStats() {
        // RAM
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val totalRam = memoryInfo.totalMem
        val usedRam = totalRam - memoryInfo.availMem
        ramStatusText.text = "RAM: ${formatSize(usedRam)}/${formatSize(totalRam)}"

        // Storage
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorage = stat.blockCountLong * stat.blockSizeLong
        val availableStorage = stat.availableBlocksLong * stat.blockSizeLong
        val usedStorage = totalStorage - availableStorage
        storageStatusText.text = "STO: ${formatSize(usedStorage)}/${formatSize(totalStorage)}"

        // CPU
        cpuStatusText.text = "CPU: ${getCpuUsage()}%"
    }

    private fun getCpuUsage(): Int {
        try {
            val reader = RandomAccessFile("/proc/stat", "r")
            val load = reader.readLine()
            reader.close()

            val toks = load.split(" ")

            val currentIdleTime = toks[4].toLong()
            var currentTotalTime: Long = 0
            for (i in 2..8) {
                currentTotalTime += toks[i].toLong()
            }

            val totalDiff = (currentTotalTime - lastCpuTotalTime).toDouble()
            val idleDiff = (currentIdleTime - lastCpuIdleTime).toDouble()

            val cpuUsage = (100.0 * (totalDiff - idleDiff) / totalDiff)

            lastCpuTotalTime = currentTotalTime
            lastCpuIdleTime = currentIdleTime

            if (lastCpuTotalTime == 0L || cpuUsage.isNaN()  ) {
                return 0
            }

            return cpuUsage.toInt()
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return 0
    }


    private fun formatSize(size: Long): String {
        val kb = size / 1024
        val mb = kb / 1024
        val gb = mb / 1024
        return when {
            gb > 0 -> String.format("%.1f GB", mb.toFloat() / 1024)
            mb > 0 -> "$mb MB"
            else -> "$kb KB"
        }
    }

    private fun getDefaultDialerPackage(): String? {
        val intent = Intent(Intent.ACTION_DIAL)
        val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
    }

    private fun getDefaultSmsPackage(): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
        val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
    }



    private fun getDefaultCameraPackage(): String? {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
    }

    private fun getDefaultBrowserPackage(): String? {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://www.google.com"))
        val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
    }

    private fun setAppIconAndClick(
        viewId: Int,
        packageName: String?,
        fallbackIntent: Intent? = null,
        drawableId: Int? = null
    ) {
        val iv = findViewById<ImageView>(viewId)
        var launchIntent: Intent? = null

        if (packageName != null) {
            launchIntent = pm.getLaunchIntentForPackage(packageName)
        }

        if (drawableId != null) {
            iv.setImageResource(drawableId)
        } else {
            val icon: Drawable? = try {
                if (packageName != null) pm.getApplicationIcon(packageName) else null
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
            if (icon != null) iv.setImageDrawable(icon) else iv.setImageResource(R.drawable.ic_app_placeholder)
        }

        iv.setOnClickListener {
            if (launchIntent != null) {
                startActivity(launchIntent)
            } else if (fallbackIntent != null) {
                if (fallbackIntent.resolveActivity(pm) != null) {
                    startActivity(fallbackIntent)
                } else {
                    Toast.makeText(this, "No app can handle this action", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "App not installed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    inner class TimeReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateDateTime()
        }
    }
}
