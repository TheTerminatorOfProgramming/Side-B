/*
 * Copyright 2018 Google Inc. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.ttop.audiodeck.util

import android.content.Context
import androidx.annotation.XmlRes

/**
 * This version of PackageValidator validates all connections.
 *
 * At the moment, we're not sure how advisable this is.
 * See for more details: https://github.com/mardous/BoomingMusic/issues/550
 */
class PackageValidator(context: Context, @XmlRes xmlResId: Int = 0) {
    fun isKnownCaller(callingPackage: String, callingUid: Int): Boolean {
        return true
    }
}