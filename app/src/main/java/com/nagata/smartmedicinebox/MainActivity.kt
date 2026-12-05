package com.nagata.smartmedicinebox

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.nagata.smartmedicinebox.databinding.ActivityMainBinding
import com.nagata.smartmedicinebox.service.MedicineMonitorService
import com.nagata.smartmedicinebox.ui.viewmodel.MedicineViewModel
import com.nagata.smartmedicinebox.util.NetworkUtils
import com.nagata.smartmedicinebox.util.SessionManager

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var session: SessionManager
    private val medicineViewModel: MedicineViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && session.isLoggedIn() && session.getDeviceId().isNotBlank()) {
            MedicineMonitorService.start(this)
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread { binding.tvOfflineBanner.visibility = View.GONE }
        }

        override fun onLost(network: Network) {
            runOnUiThread {
                if (!NetworkUtils.isOnline(this@MainActivity)) {
                    binding.tvOfflineBanner.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHost.navController

        setupBottomNav()
        observeDestinationChanges()
        registerNetworkMonitor()
    }

    private fun setupBottomNav() {
        binding.tabHome.setOnClickListener { selectTab(R.id.homeFragment) }
        binding.tabMeds.setOnClickListener { selectTab(R.id.medicationsFragment) }
        binding.tabHistory.setOnClickListener { selectTab(R.id.historyFragment) }
        binding.tabProfile.setOnClickListener { selectTab(R.id.profileFragment) }
    }

    fun selectTab(destinationId: Int) {
        if (navController.currentDestination?.id == destinationId) return
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.homeFragment, inclusive = false)
            .build()
        navController.navigate(destinationId, null, options)
    }

    private fun observeDestinationChanges() {
        val mainTabs = setOf(
            R.id.homeFragment,
            R.id.medicationsFragment,
            R.id.historyFragment,
            R.id.profileFragment
        )
        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id in mainTabs) {
                binding.bottomNavBar.visibility = View.VISIBLE
                updateActiveTabUI(destination.id)
            } else {
                binding.bottomNavBar.visibility = View.GONE
            }
        }
    }

    private fun updateActiveTabUI(activeId: Int) {
        val tabs = listOf(
            Triple(R.id.homeFragment, binding.tabHome, Pair(binding.ivTabHome, binding.tvTabHome)),
            Triple(R.id.medicationsFragment, binding.tabMeds, Pair(binding.ivTabMeds, binding.tvTabMeds)),
            Triple(R.id.historyFragment, binding.tabHistory, Pair(binding.ivTabHistory, binding.tvTabHistory)),
            Triple(R.id.profileFragment, binding.tabProfile, Pair(binding.ivTabProfile, binding.tvTabProfile))
        )
        val activeColor = getColor(R.color.primary_teal)
        val inactiveColor = getColor(R.color.text_primary)

        for ((id, container, views) in tabs) {
            styleTab(container, views.first, views.second, id == activeId, activeColor, inactiveColor)
        }
    }

    private fun styleTab(
        container: LinearLayout,
        icon: ImageView,
        label: TextView,
        isActive: Boolean,
        activeColor: Int,
        inactiveColor: Int
    ) {
        if (isActive) {
            container.setBackgroundResource(R.drawable.bg_nav_active_pill)
            icon.setColorFilter(activeColor)
            label.setTextColor(activeColor)
        } else {
            container.background = null
            icon.setColorFilter(inactiveColor)
            label.setTextColor(inactiveColor)
        }
    }

    fun onUserAuthenticated() {
        medicineViewModel.startObservingIfNeeded()
        requestNotificationPermissionAndStartService()
    }

    fun restartMonitorService() {
        if (session.isLoggedIn() && session.getDeviceId().isNotBlank()) {
            MedicineMonitorService.start(this)
        }
    }

    fun logoutUser() {
        MedicineMonitorService.stop(this)
        medicineViewModel.resetObservation()
        session.clearSession()
        val options = NavOptions.Builder()
            .setPopUpTo(R.id.nav_graph, inclusive = true)
            .build()
        navController.navigate(R.id.splashFragment, null, options)
    }

    private fun requestNotificationPermissionAndStartService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        if (session.getDeviceId().isNotBlank()) {
            MedicineMonitorService.start(this)
        }
    }

    private fun registerNetworkMonitor() {
        binding.tvOfflineBanner.visibility =
            if (NetworkUtils.isOnline(this)) View.GONE else View.VISIBLE
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(req, networkCallback)
    }

    override fun onDestroy() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        try {
            cm?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
