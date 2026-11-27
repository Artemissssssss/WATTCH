package com.wattch.app

import android.app.Application
import com.wattch.app.data.ApplianceRepository
import com.wattch.app.data.AttendanceRepository
import com.wattch.app.data.AuthRepository
import com.wattch.app.data.BillingRepository
import com.wattch.app.data.ConsumptionRepository
import com.wattch.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class WattchApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val attendanceRepository: AttendanceRepository by lazy { AttendanceRepository(this) }
    val applianceRepository: ApplianceRepository by lazy { ApplianceRepository(this) }
    val authRepository: AuthRepository by lazy { AuthRepository(this) }
    val consumptionRepository: ConsumptionRepository by lazy { ConsumptionRepository(this, applianceRepository) }

    val billingRepository: BillingRepository by lazy { BillingRepository(this, applianceRepository) }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        // Start saving consumption summaries as soon as the app runs, whichever screen opens first.
        consumptionRepository.start(appScope)
        // Same for this month's bill.
        billingRepository.start(appScope)
    }
}
