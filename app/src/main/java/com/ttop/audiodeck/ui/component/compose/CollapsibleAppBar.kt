package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsibleAppBarScaffold(
    context: Context,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    showNavigationButton: Boolean = true,
    collapsibleAppBar: Boolean = false,
    miniPlayerMargin: Int = 0,
    onBackClick: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (collapsibleAppBar) {
                MediumTopAppBar(
                    title = { Text(text = title) },
                    navigationIcon = {
                        if (showNavigationButton) {
                            IconButton(onClick = onBackClick,) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_back_24dp),
                                    contentDescription = stringResource(R.string.back_action)
                                )
                            }
                        }
                    },
                    actions = actions,
                    scrollBehavior = scrollBehavior
                )
            } else {
                CenterAlignedTopAppBar(
                    title = { Text(text = title) },
                    colors =  TopAppBarColors(
                        containerColor = Color(context.surfaceColor()),
                        scrolledContainerColor = Color(context.surfaceColor()),
                        navigationIconContentColor = Color(context.primaryColor()),
                        titleContentColor  = Color(context.primaryColor()),
                        actionIconContentColor= Color(context.primaryColor()),
                        subtitleContentColor= Color(context.primaryColor()),
                    ),
                    navigationIcon = {
                        if (showNavigationButton) {
                            IconButton(onClick = onBackClick,) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_back_24dp),
                                    contentDescription = stringResource(R.string.back_action)
                                )
                            }
                        }
                    },
                    actions = actions,
                    scrollBehavior = scrollBehavior
                )
            }
        },
        snackbarHost = snackbarHost,
        contentWindowInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            .add(WindowInsets(bottom = miniPlayerMargin))
    ) { contentPadding ->
        content(contentPadding)
    }
}