package com.google.android.systemui.keyguard

import android.app.AlarmManager
import android.content.Context
import android.content.IntentFilter
import android.os.UserHandle
import com.android.keyguard.KeyguardUpdateMonitor
import com.android.systemui.CoreStartable
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.user.domain.interactor.SelectedUserInteractor
import com.google.android.systemui.ambientmusic.AmbientIndicationService
import com.google.android.systemui.keyguard.domain.interactor.AmbientIndicationInteractor
import javax.inject.Inject

@SysUISingleton
class AmbientIndicationCoreStartable
@Inject
constructor(
    private val alarmManager: AlarmManager,
    @Application private val context: Context,
    private val keyguardUpdateMonitor: KeyguardUpdateMonitor,
    private val selectedUserInteractor: SelectedUserInteractor,
    private val ambientIndicationInteractor: AmbientIndicationInteractor,
) : CoreStartable {

    private var ambientIndicationService: AmbientIndicationService? = null

    override fun start() {
        val isPixel =
            "google".equals(android.os.Build.BRAND, ignoreCase = true) ||
                "google".equals(android.os.Build.MANUFACTURER, ignoreCase = true)
        val hasGoogleNowPlaying =
            isPixel &&
                (isPackageEnabled("com.google.android.apps.pixel.nowplaying") ||
                    isPackageEnabled("com.google.android.as"))
        if (!hasGoogleNowPlaying) {
            return
        }
        if (ambientIndicationService != null) {
            return
        }
        val service =
            AmbientIndicationService(
                alarmManager = alarmManager,
                context = context,
                keyguardUpdateMonitor = keyguardUpdateMonitor,
                selectedUserInteractor = selectedUserInteractor,
                ambientIndicationInteractor = ambientIndicationInteractor,
            )
        ambientIndicationService = service
        val intentFilter =
            IntentFilter().apply {
                addAction("com.google.android.ambientindication.action.AMBIENT_INDICATION_SHOW")
                addAction("com.google.android.ambientindication.action.AMBIENT_INDICATION_EXPAND")
                addAction("com.google.android.ambientindication.action.AMBIENT_INDICATION_HIDE")
                addAction(
                    "com.google.android.ambientindication.action.UPDATE_QUICK_AFFORDANCE_STATE"
                )
            }
        context.registerReceiverAsUser(
            service,
            UserHandle.ALL,
            intentFilter,
            "com.google.android.ambientindication.permission.AMBIENT_INDICATION",
            null,
            Context.RECEIVER_EXPORTED,
        )
        keyguardUpdateMonitor.registerCallback(service.mCallback)
    }

    private fun isPackageEnabled(packageName: String): Boolean =
        try {
            context.packageManager.getApplicationInfo(packageName, 0).enabled
        } catch (e: Exception) {
            false
        }
}
