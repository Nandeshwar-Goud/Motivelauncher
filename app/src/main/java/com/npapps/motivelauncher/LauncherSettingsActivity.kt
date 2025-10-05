package com.npapps.motivelauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity

class LauncherSettingsActivity : AppCompatActivity() {

    companion object {
        const val REQUEST_PICK_APP = 100
        const val RESULT_APP_PACKAGE_NAME = "RESULT_APP_PACKAGE_NAME"
        const val PREFS_NAME = "launcher_settings"
        const val KEY_LAYOUT_STYLE = "layout_style"
        const val LAYOUT_STYLE_LIST = "list"
        const val LAYOUT_STYLE_GRID_4 = "grid_4"
        const val LAYOUT_STYLE_GRID_5 = "grid_5"
    }

    private var currentFavoriteSlot = 0
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launcher_settings)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        findViewById<Button>(R.id.set_favorite_1).setOnClickListener { startAppSelection(1) }
        findViewById<Button>(R.id.set_favorite_2).setOnClickListener { startAppSelection(2) }
        findViewById<Button>(R.id.set_favorite_3).setOnClickListener { startAppSelection(3) }
        findViewById<Button>(R.id.set_favorite_4).setOnClickListener { startAppSelection(4) }

        val layoutStyleRadioGroup = findViewById<RadioGroup>(R.id.layout_style_radio_group)
        val savedStyle = prefs.getString(KEY_LAYOUT_STYLE, LAYOUT_STYLE_LIST)

        when (savedStyle) {
            LAYOUT_STYLE_LIST -> layoutStyleRadioGroup.check(R.id.list_view_radio)
            LAYOUT_STYLE_GRID_4 -> layoutStyleRadioGroup.check(R.id.grid_4_col_radio)
            LAYOUT_STYLE_GRID_5 -> layoutStyleRadioGroup.check(R.id.grid_5_col_radio)
        }

        layoutStyleRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val newStyle = when (checkedId) {
                R.id.grid_4_col_radio -> LAYOUT_STYLE_GRID_4
                R.id.grid_5_col_radio -> LAYOUT_STYLE_GRID_5
                else -> LAYOUT_STYLE_LIST
            }
            prefs.edit().putString(KEY_LAYOUT_STYLE, newStyle).apply()
        }
    }

    private fun startAppSelection(favoriteSlot: Int) {
        currentFavoriteSlot = favoriteSlot
        val intent = Intent(this, AppDrawerActivity::class.java)
        intent.putExtra("is_for_selection", true)
        startActivityForResult(intent, REQUEST_PICK_APP)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_APP && resultCode == Activity.RESULT_OK) {
            val packageName = data?.getStringExtra(RESULT_APP_PACKAGE_NAME)
            if (packageName != null) {
                // Using a different SharedPreferences for favorites for clarity
                val favoritesPrefs = getSharedPreferences("favorites", Context.MODE_PRIVATE).edit()
                favoritesPrefs.putString("favorite_app_$currentFavoriteSlot", packageName)
                favoritesPrefs.apply()
            }
        }
    }
}
