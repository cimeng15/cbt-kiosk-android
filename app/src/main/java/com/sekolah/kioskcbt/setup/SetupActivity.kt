package com.sekolah.kioskcbt.setup

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sekolah.kioskcbt.data.ConfigStore
import com.sekolah.kioskcbt.kiosk.KioskActivity
import com.sekolah.kioskcbt.ui.screens.DashboardScreen
import com.sekolah.kioskcbt.ui.screens.LoginScreen
import com.sekolah.kioskcbt.ui.theme.KioskCBTTheme

/**
 * Login (ID yayasan) → Dashboard.
 *
 * Dashboard memantau sesi ruang siswa; tombol Start hanya aktif saat `terkunci=true`.
 */
class SetupActivity : ComponentActivity() {

    private var profile by mutableStateOf<Pair<String, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        profile = ConfigStore.getProfile(this)

        setContent {
            KioskCBTTheme {
                val p = profile
                if (p == null) {
                    LoginScreen(onLoggedIn = { profile = ConfigStore.getProfile(this) })
                } else {
                    DashboardScreen(
                        idYayasan = p.first,
                        nama = p.second,
                        onStartExam = { startKiosk() },
                        onLogout = {
                            ConfigStore.appendLog(this, "Logout: ${p.first}")
                            ConfigStore.clearProfile(this)
                            profile = null
                        },
                    )
                }
            }
        }
    }

    private fun startKiosk() {
        startActivity(Intent(this, KioskActivity::class.java))
        finish()
    }
}
