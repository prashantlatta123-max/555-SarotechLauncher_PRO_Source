package com.sarotech.launcher.ui

import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.sarotech.launcher.R
import com.sarotech.launcher.data.AppItem
import com.sarotech.launcher.data.LauncherPrefs
import com.sarotech.launcher.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: LauncherPrefs
    private lateinit var gestureDetector: GestureDetector

    private var allApps = listOf<AppItem>()
    private lateinit var homeAdapter: AppAdapter
    private lateinit var dockAdapter: AppAdapter
    private lateinit var drawerAdapter: AppAdapter

    private var isDrawerOpen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = LauncherPrefs(this)

        setupRecyclerViews()
        setupGestures()
        setupSearch()
        loadInstalledApps()

        binding.searchBar.setOnClickListener { openDrawer() }
        binding.homeContainer.setOnLongClickListener {
            showHomeEditDialog()
            true
        }
    }

    override fun onResume() {
        super.onResume()
        val sat = prefs.globalSaturation
        homeAdapter.updateData(getHomeApps(), sat)
        dockAdapter.updateData(getDockApps(), sat)
        drawerAdapter.updateData(allApps, sat)
    }

    private fun setupRecyclerViews() {
        homeAdapter = AppAdapter(
            emptyList(), prefs.globalSaturation, true,
            onAppClick = { app, view -> launchApp(app, view) },
            onAppLongClick = { app, view -> showAppContextMenu(app, view, "home") }
        )
        dockAdapter = AppAdapter(
            emptyList(), prefs.globalSaturation, false,
            onAppClick = { app, view -> launchApp(app, view) },
            onAppLongClick = { app, view -> showAppContextMenu(app, view, "dock") }
        )
        drawerAdapter = AppAdapter(
            emptyList(), prefs.globalSaturation, true,
            onAppClick = { app, view -> launchApp(app, view) },
            onAppLongClick = { app, view -> showAppContextMenu(app, view, "drawer") }
        )

        binding.homeRecyclerView.layoutManager = GridLayoutManager(this, 4)
        binding.homeRecyclerView.adapter = homeAdapter

        binding.dockRecyclerView.layoutManager = GridLayoutManager(this, 4)
        binding.dockRecyclerView.adapter = dockAdapter

        binding.drawerRecyclerView.layoutManager = GridLayoutManager(this, 4)
        binding.drawerRecyclerView.adapter = drawerAdapter
    }

    private fun setupGestures() {
        gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float
            ): Boolean {
                if (e1 == null) return false
                val diffY = e2.y - e1.y
                if (diffY < -100 && !isDrawerOpen) {
                    openDrawer()
                    return true
                } else if (diffY > 120 && isDrawerOpen && !binding.drawerRecyclerView.canScrollVertically(-1)) {
                    closeDrawer()
                    return true
                }
                return false
            }
        })
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    private fun setupSearch() {
        binding.drawerSearchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim()?.lowercase() ?: ""
                val filtered = if (query.isEmpty()) allApps
                else allApps.filter { it.label.lowercase().contains(query) }
                drawerAdapter.updateData(filtered, prefs.globalSaturation)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun loadInstalledApps() {
        lifecycleScope.launch(Dispatchers.IO) {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                .filter { it.activityInfo.packageName != packageName }
                .map {
                    AppItem(
                        packageName = it.activityInfo.packageName,
                        activityName = it.activityInfo.name,
                        label = it.loadLabel(pm).toString(),
                        icon = it.loadIcon(pm)
                    )
                }.sortedBy { it.label.lowercase() }

            withContext(Dispatchers.Main) {
                allApps = resolved
                if (prefs.getDockPackages().isEmpty() && allApps.size >= 4) {
                    prefs.saveDockPackages(allApps.take(4).map { it.packageName })
                }
                if (prefs.getHomePackages().isEmpty() && allApps.size >= 8) {
                    prefs.saveHomePackages(allApps.drop(4).take(4).map { it.packageName })
                }
                homeAdapter.updateData(getHomeApps(), prefs.globalSaturation)
                dockAdapter.updateData(getDockApps(), prefs.globalSaturation)
                drawerAdapter.updateData(allApps, prefs.globalSaturation)
            }
        }
    }

    private fun getHomeApps(): List<AppItem> {
        val saved = prefs.getHomePackages()
        return saved.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }
    }

    private fun getDockApps(): List<AppItem> {
        val saved = prefs.getDockPackages()
        return saved.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }
    }

    private fun launchApp(app: AppItem, view: View) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        val options = ActivityOptions.makeCustomAnimation(
            this, R.anim.app_open_enter, R.anim.app_open_exit
        )
        startActivity(launchIntent, options.toBundle())
    }

    private fun openDrawer() {
        isDrawerOpen = true
        binding.drawerContainer.visibility = View.VISIBLE
        binding.drawerContainer.translationY = binding.rootContainer.height.toFloat()
        binding.drawerContainer.animate()
            .translationY(0f)
            .setDuration(prefs.animDurationMs)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun closeDrawer() {
        isDrawerOpen = false
        binding.drawerContainer.animate()
            .translationY(binding.rootContainer.height.toFloat())
            .setDuration(prefs.animDurationMs)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { binding.drawerContainer.visibility = View.GONE }
            .start()
    }

    private fun showAppContextMenu(app: AppItem, anchor: View, source: String) {
        val popup = PopupMenu(this, anchor)
        when (source) {
            "dock" -> {
                popup.menu.add(0, 1, 0, "Move to Home Screen")
                popup.menu.add(0, 2, 1, "Remove from Dock")
            }
            "home" -> {
                popup.menu.add(0, 3, 0, "Add to Dock")
                popup.menu.add(0, 4, 1, "Remove from Home")
            }
            "drawer" -> {
                popup.menu.add(0, 5, 0, "Add to Home Screen")
                popup.menu.add(0, 3, 1, "Add to Dock")
            }
        }
        popup.menu.add(0, 99, 2, "Uninstall")

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> { // Dock -> Home
                    val dock = prefs.getDockPackages().apply { remove(app.packageName) }
                    val home = prefs.getHomePackages().apply { add(app.packageName) }
                    prefs.saveDockPackages(dock)
                    prefs.saveHomePackages(home)
                    dockAdapter.updateData(getDockApps())
                    homeAdapter.updateData(getHomeApps())
                    Toast.makeText(this, "Moved to Home Screen", Toast.LENGTH_SHORT).show()
                }
                2 -> { // Remove from Dock
                    val dock = prefs.getDockPackages().apply { remove(app.packageName) }
                    prefs.saveDockPackages(dock)
                    dockAdapter.updateData(getDockApps())
                }
                3 -> { // Add to Dock
                    val dock = prefs.getDockPackages()
                    if (dock.size >= 4) {
                        Toast.makeText(this, "Dock is full (Max 4 apps)", Toast.LENGTH_SHORT).show()
                    } else {
                        dock.add(app.packageName)
                        prefs.saveDockPackages(dock)
                        dockAdapter.updateData(getDockApps())
                        Toast.makeText(this, "Added to Dock", Toast.LENGTH_SHORT).show()
                    }
                }
                4 -> { // Remove from Home
                    val home = prefs.getHomePackages().apply { remove(app.packageName) }
                    prefs.saveHomePackages(home)
                    homeAdapter.updateData(getHomeApps())
                }
                5 -> { // Drawer -> Home
                    val home = prefs.getHomePackages().apply { add(app.packageName) }
                    prefs.saveHomePackages(home)
                    homeAdapter.updateData(getHomeApps())
                    Toast.makeText(this, "Added to Home Screen", Toast.LENGTH_SHORT).show()
                }
                99 -> { // Uninstall
                    val uri = Uri.parse("package:${app.packageName}")
                    startActivity(Intent(Intent.ACTION_DELETE, uri))
                }
            }
            true
        }
        popup.show()
    }

    private fun showHomeEditDialog() {
        val options = arrayOf("Wallpapers", "Launcher Settings")
        AlertDialog.Builder(this)
            .setTitle("Sarotech Launcher")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                    1 -> startActivity(Intent(this, SettingsActivity::class.java))
                }
            }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isDrawerOpen) closeDrawer()
        // Home screen ignores back press
    }
}
