@file:Suppress("unused")

package com.lagradost.cloudstream3.syncproviders

import com.lagradost.cloudstream3.syncproviders.providers.AniListApi
import com.lagradost.cloudstream3.utils.UiText

data class AuthUser(
    val name: String? = null,
    val id: Int = 0,
    val profilePicture: String? = null,
)

open class SyncAPI {
    open var requireLibraryRefresh: Boolean = true
    open val mainUrl: String = "NONE"
    open val syncIdName: SyncIdName? = null
    open val idPrefix: String = ""
    open var name: String = "None"

    data class LibraryMetadata(
        val allLibraryLists: List<LibraryList> = emptyList(),
    )

    data class LibraryList(
        val name: UiText = UiText.DynamicString(""),
        val items: List<LibraryItem> = emptyList(),
    )

    data class LibraryItem(
        val name: String = "",
        val url: String = "",
        val syncId: String = "",
        val episodesCompleted: Int? = null,
        val episodesTotal: Int? = null,
        val posterUrl: String? = null,
    )
}

class SyncRepo(val api: SyncAPI) {
    val syncIdName: SyncIdName? = api.syncIdName

    var requireLibraryRefresh: Boolean
        get() = api.requireLibraryRefresh
        set(value) {
            api.requireLibraryRefresh = value
        }

    fun authUser(): AuthUser? = null

    suspend fun library(): Result<SyncAPI.LibraryMetadata?> = Result.success(null)
}

abstract class AccountManager {
    companion object {
        const val NONE_ID: Int = -1
        val aniListApi: AniListApi = AniListApi()
    }
}
