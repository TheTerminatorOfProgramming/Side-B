package com.ttop.audiodeck.ui.fragments.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.ttop.audiodeck.extensions.getOnBackPressedDispatcher
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.ui.screens.about.OSSLicensesScreen
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

class LicensesFragment : Fragment() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return ComposeView(requireContext()).apply {
            setContent {
                AudioDeckTheme(dynamicColor = Preferences.generalTheme == GeneralTheme.MD3) {
                    OSSLicensesScreen {
                        getOnBackPressedDispatcher().onBackPressed()
                    }
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        materialSharedAxis(view)
    }
}