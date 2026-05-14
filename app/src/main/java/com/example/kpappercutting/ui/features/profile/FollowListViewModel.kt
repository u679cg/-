package com.example.kpappercutting.ui.features.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.data.network.ApiService
import kotlinx.coroutines.launch

enum class FollowListTab {
    Following,
    Followers
}

data class FollowListUiState(
    val profileUser: UserProfile? = null,
    val followingUsers: List<UserProfile> = emptyList(),
    val followerUsers: List<UserProfile> = emptyList(),
    val isFollowingLoading: Boolean = false,
    val isFollowersLoading: Boolean = false,
    val updatingUserIds: Set<Long> = emptySet()
)

class FollowListViewModel : ViewModel() {
    private val apiService = ApiService.create()

    var uiState by mutableStateOf(FollowListUiState())
        private set

    fun load(profileUser: UserProfile) {
        uiState = uiState.copy(profileUser = profileUser)
        loadFollowing(profileUser.id)
        loadFollowers(profileUser.id)
    }

    fun refresh() {
        val userId = uiState.profileUser?.id ?: return
        loadFollowing(userId)
        loadFollowers(userId)
    }

    fun toggleFollow(
        targetUser: UserProfile,
        onChanged: () -> Unit
    ) {
        val currentUserId = UserSession.currentUser?.id ?: return
        if (currentUserId == targetUser.id || targetUser.id in uiState.updatingUserIds) return

        viewModelScope.launch {
            uiState = uiState.copy(updatingUserIds = uiState.updatingUserIds + targetUser.id)
            try {
                val response = apiService.toggleFollow(
                    mapOf("followerId" to currentUserId, "followingId" to targetUser.id)
                )

                if (response.isSuccessful) {
                    response.body()?.let { followResponse ->
                        val isViewingOwnProfile = uiState.profileUser?.id == currentUserId
                        UserSession.currentUser = UserSession.currentUser?.copy(
                            followingCount = followResponse.currentUserFollowingCount
                        )

                        val updatedUser = targetUser.copy(
                            isFollowing = followResponse.isFollowing,
                            followerCount = followResponse.followerCount
                        )

                        uiState = uiState.copy(
                            followingUsers = updateUserList(
                                users = uiState.followingUsers,
                                updatedUser = updatedUser,
                                shouldRemove = isViewingOwnProfile && !followResponse.isFollowing,
                                shouldAdd = isViewingOwnProfile && followResponse.isFollowing
                            ),
                            followerUsers = updateUserList(
                                users = uiState.followerUsers,
                                updatedUser = updatedUser,
                                shouldRemove = false,
                                shouldAdd = false
                            )
                        )
                        onChanged()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                uiState = uiState.copy(updatingUserIds = uiState.updatingUserIds - targetUser.id)
            }
        }
    }

    private fun loadFollowing(userId: Long) {
        val viewerId = UserSession.currentUser?.id
        viewModelScope.launch {
            uiState = uiState.copy(isFollowingLoading = true)
            try {
                val response = apiService.getFollowingUsers(userId, viewerId)
                if (response.isSuccessful) {
                    uiState = uiState.copy(followingUsers = response.body() ?: emptyList())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                uiState = uiState.copy(isFollowingLoading = false)
            }
        }
    }

    private fun loadFollowers(userId: Long) {
        val viewerId = UserSession.currentUser?.id
        viewModelScope.launch {
            uiState = uiState.copy(isFollowersLoading = true)
            try {
                val response = apiService.getFollowerUsers(userId, viewerId)
                if (response.isSuccessful) {
                    uiState = uiState.copy(followerUsers = response.body() ?: emptyList())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                uiState = uiState.copy(isFollowersLoading = false)
            }
        }
    }

    private fun updateUserList(
        users: List<UserProfile>,
        updatedUser: UserProfile,
        shouldRemove: Boolean,
        shouldAdd: Boolean
    ): List<UserProfile> {
        return when {
            shouldRemove -> users.filterNot { it.id == updatedUser.id }
            users.any { it.id == updatedUser.id } -> users.map { if (it.id == updatedUser.id) updatedUser else it }
            shouldAdd -> users + updatedUser
            else -> users
        }
    }
}
