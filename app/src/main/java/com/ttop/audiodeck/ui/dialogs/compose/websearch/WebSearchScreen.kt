package com.ttop.audiodeck.ui.dialogs.compose.websearch

import android.content.Context
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.WebSearchEngine
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.searchQuery
import com.ttop.audiodeck.extensions.openWeb
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.TitledCard
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebSearchBottomSheet(
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    song: Song?,
    context: Context
) {
    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val engines = WebSearchEngine.entries.toTypedArray()

    BottomSheetDialogSurface(playerColorScheme = playerColorScheme, true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BottomSheetDefaults.DragHandle(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = playerColorScheme.primary
                )

                TitledCard(
                    title = song!!.title,
                    color = playerColorScheme.primary,
                    textColor = playerColorScheme.surface,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                              context.startActivity(
                                    song.searchQuery(engines[0]).openWeb().toChooser(context.getString(R.string.web_search))
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally),
                            enabled = true,
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.surface,
                                contentColor = playerColorScheme.primary
                            ),
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            Text(
                                text = WebSearchEngine.entries[0].name
                            )
                        }

                        Button(
                            onClick = {
                                context.startActivity(
                                    song.searchQuery(engines[1]).openWeb().toChooser(context.getString(R.string.web_search))
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally),
                            enabled = true,
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.surface,
                                contentColor = playerColorScheme.primary
                            ),
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            Text(
                                text = WebSearchEngine.entries[1].name
                            )
                        }

                        Button(
                            onClick = {
                                context.startActivity(
                                    song.searchQuery(engines[2]).openWeb().toChooser(context.getString(R.string.web_search))
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally),
                            enabled = true,
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.surface,
                                contentColor = playerColorScheme.primary
                            ),
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            Text(
                                text = WebSearchEngine.entries[2].name
                            )
                        }

                        Button(
                            onClick = {
                                context.startActivity(
                                    song.searchQuery(engines[3]).openWeb().toChooser(context.getString(R.string.web_search))
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally),
                            enabled = true,
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = playerColorScheme.surface,
                                contentColor = playerColorScheme.primary
                            ),
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            Text(
                                text = WebSearchEngine.entries[3].name
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}