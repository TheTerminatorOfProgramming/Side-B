import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.fragment.app.DialogFragment
import coil3.load
import coil3.request.placeholder
import coil3.size.Precision
import coil3.size.Scale
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.databinding.DialogCreatePlaylistBinding
import com.ttop.audiodeck.extensions.extraNotNull
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.ReloadType
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * @author SifouByte
 */
class EditPlaylistDialog : DialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val playlistEntity: PlaylistEntity by extraNotNull(EXTRA_PLAYLIST)

    private var _binding: DialogCreatePlaylistBinding? = null
    private val binding get() = _binding!!

    private var selectedImageUri: String? = null

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            selectedImageUri = it.toString()
            loadImage(it)
        }
    }

    private fun loadImage(uri: Uri?) {
        Glide.with(this)
            .load(uri)
            .placeholder(R.drawable.default_audio_art)
            .error(R.drawable.default_audio_art)
            .into(binding.playlistCoverImage)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCreatePlaylistBinding.inflate(layoutInflater)

        // Pre-fill existing data
        binding.playlistNameEditText.setText(playlistEntity.playlistName)
        binding.playlistDescriptionEditText.setText(playlistEntity.description ?: "")

        // Set initial image
        selectedImageUri = playlistEntity.customCoverUri
        if (!playlistEntity.customCoverUri.isNullOrEmpty()) {
            loadImage(playlistEntity.customCoverUri?.toUri())
        } else {
            // Load default icon for playlists without custom covers
            loadImage(null)
        }

        binding.selectCoverFab.setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.action_edit_playlist)
            .setView(binding.root)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val playlistName = binding.playlistNameEditText.text?.toString()?.trim()
                val description = binding.playlistDescriptionEditText.text?.toString()?.trim()

                if (playlistName.isNullOrEmpty()) {
                    showToast(R.string.playlist_name_cannot_be_empty)
                    return@setPositiveButton
                }

                libraryViewModel.updatePlaylist(
                    playlistId = playlistEntity.playListId,
                    newName = playlistName,
                    customCoverUri = selectedImageUri,
                    description = description?.ifEmpty { null }
                )

                libraryViewModel.forceReload(ReloadType.Playlists)
                showToast(R.string.playlist_updated)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val EXTRA_PLAYLIST = "extra_playlist"

        fun create(playlist: PlaylistEntity) =
            EditPlaylistDialog().withArgs { putParcelable(EXTRA_PLAYLIST, playlist) }
    }
}