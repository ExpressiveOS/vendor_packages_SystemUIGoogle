/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.android.systemui.theme

import android.app.ActivityManager
import android.app.UiModeManager
import android.app.WallpaperManager
import android.content.Context
import android.content.res.Resources
import android.os.Handler
import android.os.UserManager
import com.android.systemui.broadcast.BroadcastDispatcher
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Background
import com.android.systemui.dagger.qualifiers.Main
import com.android.systemui.dump.DumpManager
import com.android.systemui.flags.FeatureFlags
import com.android.systemui.flags.SystemPropertiesHelper
import com.android.systemui.keyguard.WakefulnessLifecycle
import com.android.systemui.keyguard.domain.interactor.KeyguardTransitionInteractor
import com.android.systemui.settings.UserTracker
import com.android.systemui.statusbar.policy.ConfigurationController
import com.android.systemui.statusbar.policy.DeviceProvisionedController
import com.android.systemui.theme.ThemeOverlayApplier
import com.android.systemui.theme.ThemeOverlayController
import com.android.systemui.user.domain.interactor.HeadlessSystemUserMode
import com.android.systemui.user.utils.UserScopedService
import com.android.systemui.util.kotlin.JavaAdapter
import com.android.systemui.util.settings.SecureSettings
import java.io.PrintWriter
import java.util.concurrent.Executor
import javax.inject.Inject

@SysUISingleton
class ThemeOverlayControllerGoogle
@Inject
constructor(
    context: Context,
    broadcastDispatcher: BroadcastDispatcher,
    @Background bgHandler: Handler,
    @Main mainExecutor: Executor,
    @Background bgExecutor: Executor,
    themeOverlayApplier: ThemeOverlayApplier,
    secureSettings: SecureSettings,
    wallpaperManager: WallpaperManager,
    userManager: UserManager,
    deviceProvisionedController: DeviceProvisionedController,
    userTracker: UserTracker,
    dumpManager: DumpManager,
    featureFlags: FeatureFlags,
    @Main resources: Resources,
    wakefulnessLifecycle: WakefulnessLifecycle,
    javaAdapter: JavaAdapter,
    keyguardTransitionInteractor: KeyguardTransitionInteractor,
    uiModeManager: UiModeManager,
    uiModeManagerProvider: UserScopedService<UiModeManager>,
    activityManager: ActivityManager,
    systemPropertiesHelper: SystemPropertiesHelper,
    headlessSystemUserMode: HeadlessSystemUserMode,
    configurationController: ConfigurationController,
) :
    ThemeOverlayController(
        context,
        broadcastDispatcher,
        bgHandler,
        mainExecutor,
        bgExecutor,
        themeOverlayApplier,
        secureSettings,
        wallpaperManager,
        userManager,
        deviceProvisionedController,
        userTracker,
        dumpManager,
        featureFlags,
        resources,
        wakefulnessLifecycle,
        javaAdapter,
        keyguardTransitionInteractor,
        uiModeManager,
        uiModeManagerProvider,
        activityManager,
        systemPropertiesHelper,
        headlessSystemUserMode,
        configurationController,
    ) {
    override fun dump(pw: PrintWriter, args: Array<out String>) {
        super.dump(pw, args)
        pw.println("ThemeOverlayControllerGoogle: yes")
    }
}
