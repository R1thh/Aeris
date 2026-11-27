package com.metrolist.shared.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

@Stable
@Serializable
data class UserPlaylist(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
    val songCount: Int?,
    val author: String? = null,
    val isAutoPlaylist: Boolean = false,
    /**
     * Epoch millis at which the playlist entered the library, when known. Home uses it to order
     * "recently added" shelves by real library timestamps instead of guessing.
     */
    val addedAt: Long? = null,
)
