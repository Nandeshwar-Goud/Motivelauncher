package com.npapps.motivelauncher

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AppDrawerActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AppAdapter
    private lateinit var fastScrollInput: EditText
    private lateinit var apps: List<ResolveInfo>
    private lateinit var noAppsFoundText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_drawer)

        val isForSelection = intent.getBooleanExtra("is_for_selection", false)

        recyclerView = findViewById(R.id.recyclerApps)
        noAppsFoundText = findViewById(R.id.no_apps_found_text)

        // Read user preference for layout style
        val prefs = getSharedPreferences(LauncherSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val layoutStyle = prefs.getString(LauncherSettingsActivity.KEY_LAYOUT_STYLE, LauncherSettingsActivity.LAYOUT_STYLE_LIST) ?: LauncherSettingsActivity.LAYOUT_STYLE_LIST

        // Set layout manager based on preference
        recyclerView.layoutManager = when (layoutStyle) {
            LauncherSettingsActivity.LAYOUT_STYLE_GRID_4 -> GridLayoutManager(this, 4)
            LauncherSettingsActivity.LAYOUT_STYLE_GRID_5 -> GridLayoutManager(this, 5)
            else -> LinearLayoutManager(this)
        }

        apps = loadApps()
        adapter = AppAdapter(this, apps, packageManager, isForSelection, layoutStyle)
        recyclerView.adapter = adapter

        fastScrollInput = findViewById(R.id.fast_scroll_input)
        fastScrollInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s.toString())
                updateNoAppsFoundView()
            }

            override fun afterTextChanged(s: Editable?) {}
        })
        updateNoAppsFoundView() // Initial check
    }

    private fun updateNoAppsFoundView() {
        if (adapter.itemCount == 0) {
            recyclerView.visibility = View.GONE
            noAppsFoundText.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            noAppsFoundText.visibility = View.GONE
        }
    }

    private fun loadApps(): List<ResolveInfo> {
        val mainIntent = Intent(Intent.ACTION_MAIN, null)
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER)
        // Sort the apps alphabetically
        return packageManager.queryIntentActivities(mainIntent, 0).sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) {
                packageManager.getApplicationLabel(it.activityInfo.applicationInfo).toString()
            }
        )
    }
}
