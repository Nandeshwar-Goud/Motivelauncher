package com.npapps.motivelauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val context: Context,
    private val apps: List<ResolveInfo>,
    private val packageManager: PackageManager,
    private val isForSelection: Boolean,
    private val layoutStyle: String // "list" or "grid"
) : RecyclerView.Adapter<AppAdapter.ViewHolder>() {

    private var appsFiltered: MutableList<ResolveInfo> = apps.toMutableList()

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val appIcon: ImageView = itemView.findViewById(R.id.app_icon)
        val appName: TextView = itemView.findViewById(R.id.app_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val layoutId = if (layoutStyle == "list") {
            R.layout.item_app_list
        } else {
            R.layout.item_app
        }
        val view = LayoutInflater.from(context).inflate(layoutId, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val appInfo = appsFiltered[position]
        val icon = appInfo.loadIcon(packageManager)
        holder.appIcon.setImageDrawable(icon)

        holder.appName.text = appInfo.loadLabel(packageManager)

        holder.itemView.setOnClickListener {
            val packageName = appInfo.activityInfo.packageName
            if (isForSelection) {
                val resultIntent = Intent()
                resultIntent.putExtra(LauncherSettingsActivity.RESULT_APP_PACKAGE_NAME, packageName)
                (context as Activity).setResult(Activity.RESULT_OK, resultIntent)
                (context as Activity).finish()
            } else {
                val launchIntent: Intent? = packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    context.startActivity(launchIntent)
                }
            }
        }
    }

    override fun getItemCount(): Int {
        return appsFiltered.size
    }

    fun filter(query: String) {
        appsFiltered.clear()
        if (query.isEmpty()) {
            appsFiltered.addAll(apps)
        } else {
            for (app in apps) {
                if (app.loadLabel(packageManager).toString().contains(query, ignoreCase = true)) {
                    appsFiltered.add(app)
                }
            }
        }
        notifyDataSetChanged()
    }
}
