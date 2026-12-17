package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The like button as the screen shows it, which can be ahead of the server for a moment. */
data class FeedLikeState(val liked: Boolean, val count: Int)

/** The Home list, and what changes it. One per Feed tab (kept while the tab is away). */
class FeedStore : ViewModel() {
    var posts by mutableStateOf<List<FeedPost>>(emptyList()); private set
    var isLoading by mutableStateOf(false); private set
    var canLoadMore by mutableStateOf(true); private set
    var following by mutableStateOf(false); private set
    var loadError by mutableStateOf<FeedApiError?>(null); private set

    /** Likes the person just changed win over what a list was loaded with, so a like shows everywhere at once. */
    private val likeOverrides = mutableStateMapOf<String, FeedLikeState>()
    private val likesInFlight = mutableSetOf<String>()
    private var generation = 0
    private var job: Job? = null

    fun isLiked(post: FeedPost) = likeOverrides[post.id]?.liked ?: post.likedByMe
    fun likeCount(post: FeedPost) = likeOverrides[post.id]?.count ?: post.likeCount

    fun refresh() = load(before = null, replacing = true)

    fun showFollowing(value: Boolean) {
        if (value == following) return
        following = value; posts = emptyList(); canLoadMore = true; loadError = null
        refresh()
    }

    fun loadMoreIfNeeded(after: FeedPost) {
        if (canLoadMore && !isLoading && after.id == posts.lastOrNull()?.id) load(before = after.createdAt, replacing = false)
    }

    private fun load(before: Long?, replacing: Boolean) {
        if (!replacing && isLoading) return
        job?.cancel()
        val mine = ++generation
        if (following && !FeedSession.isSignedIn) { posts = emptyList(); canLoadMore = false; return }
        isLoading = true
        job = viewModelScope.launch {
            try {
                val query = mutableMapOf("limit" to FeedConfig.pageSize.toString())
                if (following) query["following"] = "1"
                if (before != null) query["before"] = before.toString()
                val response = FeedApi.send("GET", "/posts", FeedPostsResponse::class.java, query = query, token = FeedSession.token)
                if (mine != generation) return@launch
                loadError = null
                canLoadMore = response.posts.size >= FeedConfig.pageSize
                val fresh = response.posts.filter { !it.isExpired }
                posts = if (replacing) fresh else posts + fresh.filter { n -> posts.none { it.id == n.id } }
                if (replacing) likeOverrides.clear()
            } catch (e: FeedApiError.Unauthorized) {
                FeedSession.handleUnauthorized()
                if (mine == generation) { isLoading = false; load(before, replacing) }
                return@launch
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (mine == generation) loadError = e as? FeedApiError ?: FeedApiError.Server
            } finally {
                if (mine == generation) isLoading = false
            }
        }
    }

    /** Likes or unlikes at once on screen, then tells the server; goes back if the server refuses. */
    fun toggleLike(post: FeedPost, onNeedsSignIn: () -> Unit) {
        if (!FeedSession.isSignedIn) { onNeedsSignIn(); return }
        if (!likesInFlight.add(post.id)) return
        val before = FeedLikeState(isLiked(post), likeCount(post))
        val after = if (before.liked) FeedLikeState(false, (before.count - 1).coerceAtLeast(0)) else FeedLikeState(true, before.count + 1)
        likeOverrides[post.id] = after
        viewModelScope.launch {
            try {
                val r = FeedApi.send(if (after.liked) "POST" else "DELETE", "/posts/${post.id}/like", FeedLikeResponse::class.java, token = FeedSession.token)
                likeOverrides[post.id] = FeedLikeState(r.likedByMe, r.likeCount)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                likeOverrides[post.id] = before
                if (e is FeedApiError.Unauthorized) FeedSession.handleUnauthorized()
            } finally {
                likesInFlight.remove(post.id)
            }
        }
    }

    // One-off reads for the other screens. They return the answer; the screen keeps it.
    suspend fun post(id: String): FeedPost = FeedApi.send("GET", "/posts/$id", FeedPost::class.java, token = FeedSession.token)
    suspend fun replies(id: String): List<FeedPost> = FeedApi.send("GET", "/posts/$id/replies", FeedPostsResponse::class.java, token = FeedSession.token).posts.filter { !it.isExpired }
    suspend fun user(id: String): FeedUser = FeedApi.send("GET", "/users/$id", FeedUserResponse::class.java, token = FeedSession.token).user
    suspend fun user(username: String, byName: Boolean): FeedUser = FeedApi.send("GET", "/users/by-name/$username", FeedUserResponse::class.java, token = FeedSession.token).user
    suspend fun userPosts(id: String, replies: Boolean): List<FeedPost> {
        val query = mutableMapOf("author" to id, "limit" to FeedConfig.pageSize.toString())
        if (replies) query["replies"] = "1"
        return FeedApi.send("GET", "/posts", FeedPostsResponse::class.java, query = query, token = FeedSession.token).posts.filter { !it.isExpired }
    }
    suspend fun search(q: String): FeedSearchResponse = FeedApi.send("GET", "/search", FeedSearchResponse::class.java, query = mapOf("q" to q), token = FeedSession.token)
}
