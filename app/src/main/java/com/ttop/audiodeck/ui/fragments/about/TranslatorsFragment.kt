/*
 * Copyright (c) 2025 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.fragments.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.ttop.audiodeck.extensions.getOnBackPressedDispatcher
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.ui.screens.about.TranslatorsScreen
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.viewmodels.about.AboutViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class TranslatorsFragment : Fragment() {
    private val viewModel: AboutViewModel by viewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return ComposeView(requireContext()).apply {
            setContent {
                AudioDeckTheme(dynamicColor = Preferences.generalTheme == GeneralTheme.MD3) {
                    TranslatorsScreen(
                        viewModel = viewModel,
                        onBackButtonClick = {
                            getOnBackPressedDispatcher().onBackPressed()
                        },
                        onTranslatorClick = { contribution ->
                            contribution.url?.let {
                                context.openUrl(it)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        materialSharedAxis(view)
    }
}