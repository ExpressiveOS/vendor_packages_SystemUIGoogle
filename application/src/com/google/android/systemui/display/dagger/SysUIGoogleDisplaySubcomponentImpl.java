/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.google.android.systemui.display.dagger;

import com.android.systemui.bundle.core.PerDisplayPodModuleCore;
import com.android.systemui.bundle.phone.PerDisplayPodModulePhone;
import com.android.systemui.display.dagger.DisplayId;
import com.android.systemui.display.dagger.PerDisplayReferenceSystemUIModule;
import com.android.systemui.display.dagger.PerDisplaySingleton;
import com.android.systemui.display.dagger.PerDisplaySystemUIModule;
import com.android.systemui.display.dagger.ReferenceSysUIDisplaySubcomponent;

import dagger.BindsInstance;
import dagger.Subcomponent;

/**
 * Display-aware subcomponent implementation for SystemUIGoogle, mirroring AOSP
 * {@code ReferenceSysUIDisplaySubcomponentImpl} at the application level so per-display pod
 * modules can be included.
 */
@PerDisplaySingleton
@Subcomponent(
        modules = {
            PerDisplaySystemUIModule.class,
            PerDisplayReferenceSystemUIModule.class,
            PerDisplayPodModuleCore.class,
            PerDisplayPodModulePhone.class,
        })
public interface SysUIGoogleDisplaySubcomponentImpl extends ReferenceSysUIDisplaySubcomponent {

    @Subcomponent.Factory
    interface Factory extends ReferenceSysUIDisplaySubcomponent.Factory {
        @Override
        SysUIGoogleDisplaySubcomponentImpl create(@BindsInstance @DisplayId int displayId);
    }
}
