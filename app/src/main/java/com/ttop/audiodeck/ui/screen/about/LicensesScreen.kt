package com.ttop.audiodeck.ui.screen.about

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.ui.compose.DefaultChipColors
import com.mikepenz.aboutlibraries.ui.compose.DefaultLibraryColors
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OSSLicensesScreen(
    context: Context,
    onBackClick: () -> Unit
) {
    val libraries by produceLibraries(R.raw.aboutlibraries)
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.licenses)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back_24dp),
                            contentDescription = stringResource(R.string.back_action)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
               colors =  TopAppBarColors(
                        containerColor = Color(context.surfaceColor()),
                        scrolledContainerColor = Color(context.surfaceColor()),
                        navigationIconContentColor = Color(context.primaryColor()),
                        titleContentColor  = Color(context.primaryColor()),
                        actionIconContentColor= Color(context.primaryColor()),
                        subtitleContentColor= Color(context.primaryColor()),
                    )
            )
        },
        containerColor = Color(context.surfaceColor()),
        content = { paddingValues ->
            LibrariesContainer(
                colors = DefaultLibraryColors(
                    libraryBackgroundColor = Color(context.surfaceColor()),
                    libraryContentColor = Color(context.primaryColor()),
                    versionChipColors = DefaultChipColors(
                        containerColor = Color(context.primaryColor()),
                        contentColor = Color(context.surfaceColor())),
                    licenseChipColors = DefaultChipColors(
                        containerColor = Color(context.primaryColor()),
                        contentColor = Color(context.surfaceColor())),
                    fundingChipColors = DefaultChipColors(
                        containerColor = Color(context.primaryColor()),
                        contentColor = Color(context.surfaceColor())),
                    dialogBackgroundColor = Color(context.surfaceColor()),
                    dialogContentColor = Color(context.primaryColor()),
                    dialogConfirmButtonColor = Color(context.primaryColor()),
                ),
                libraries = libraries,
                modifier = Modifier.fillMaxSize(),
                contentPadding = paddingValues,
                showDescription = true,
                licenseDialogConfirmText = stringResource(R.string.close_action)
            )
        }
    )
}