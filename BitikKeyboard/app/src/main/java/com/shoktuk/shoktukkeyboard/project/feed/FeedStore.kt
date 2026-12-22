package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

    /** The newest activity (likes, replies, follows) of the signed-in person, and the newest one they have looked at: a dot on the tab for what is new. */
    var latestActivity by androidx.compose.runtime.mutableLongStateOf(0L); private set
    var activitySeenUpTo by androidx.compose.runtime.mutableLongStateOf(0L); private set
    val hasUnseenActivity: Boolean get() = latestActivity > activitySeenUpTo
    private fun seenKey() = "seen." + (FeedSession.user?.id ?: "")

    /** Reads what this account has already seen and asks the server what is new. Quietly does nothing without an account or a connection. */
    suspend fun refreshActivity(context: android.content.Context) {
        if (!FeedSession.isSignedIn) { latestActivity = 0; activitySeenUpTo = 0; return }
        activitySeenUpTo = context.getSharedPreferences("FeedActivity", android.content.Context.MODE_PRIVATE).getLong(seenKey(), 0L)
        activity()?.maxOfOrNull { it.at }?.let { latestActivity = it }
    }

    /** The Activity tab was looked at: nothing up to [newest] is new any more. */
    fun markActivitySeen(context: android.content.Context, newest: Long) {
        if (newest <= activitySeenUpTo) return
        activitySeenUpTo = newest
        if (newest > latestActivity) latestActivity = newest
        context.getSharedPreferences("FeedActivity", android.content.Context.MODE_PRIVATE).edit().putLong(seenKey(), newest).apply()
    }

    /** Likes the person just changed win over what a list was loaded with, so a like shows everywhere at once. */
    private val likeOverrides = mutableStateMapOf<String, FeedLikeState>()
    /** Posts deleted in this run, so the lists that keep their own copy (profiles, replies, search) drop them at once. */
    private val deletedIds = mutableStateListOf<String>()
    fun isDeleted(id: String) = id in deletedIds
    /** Words the person just changed, so a list that kept its own copy of the post shows them at once. */
    private val edits = mutableStateMapOf<String, FeedPost>()
    fun withEdit(post: FeedPost): FeedPost = edits[post.id]?.let { post.copy(text = it.text, editedAt = it.editedAt, scriptProfile = it.scriptProfile) } ?: post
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
                posts = if (replacing) fresh else {
                    val have = posts.mapTo(HashSet()) { it.id }
                    posts + fresh.filter { it.id !in have }
                }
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
    fun toggleLike(post: FeedPost, onNeedsSignIn: () -> Unit) = toggleLike(post.id, isLiked(post), likeCount(post), onNeedsSignIn)

    /** The like state of a post known only by its id (a line of the Activity tab): what the server said, unless it was changed here since. */
    fun likeState(id: String, liked: Boolean, count: Int) = likeOverrides[id] ?: FeedLikeState(liked, count)

    fun toggleLike(id: String, liked: Boolean, count: Int, onNeedsSignIn: () -> Unit) {
        if (!FeedSession.isSignedIn) { onNeedsSignIn(); return }
        if (!likesInFlight.add(id)) return
        val before = likeState(id, liked, count)
        val after = if (before.liked) FeedLikeState(false, (before.count - 1).coerceAtLeast(0)) else FeedLikeState(true, before.count + 1)
        likeOverrides[id] = after
        viewModelScope.launch {
            try {
                val r = FeedApi.send(if (after.liked) "POST" else "DELETE", "/posts/$id/like", FeedLikeResponse::class.java, token = FeedSession.token)
                likeOverrides[id] = FeedLikeState(r.likedByMe, r.likeCount)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                likeOverrides[id] = before
                if (e is FeedApiError.Unauthorized) FeedSession.handleUnauthorized()
            } finally {
                likesInFlight.remove(id)
            }
        }
    }

    // One-off reads for the other screens. They return the answer; the screen keeps it.
    suspend fun post(id: String): FeedPost = FeedApi.send("GET", "/posts/$id", FeedPost::class.java, token = FeedSession.token)
    suspend fun replies(id: String): List<FeedPost> = FeedApi.send("GET", "/posts/$id/replies", FeedPostsResponse::class.java, token = FeedSession.token).posts.filter { !it.isExpired }
    /** What a reply is a reply to, oldest first (the top-level post first, its direct parent last). */
    suspend fun ancestors(id: String): List<FeedPost> = FeedApi.send("GET", "/posts/$id/ancestors", FeedPostsResponse::class.java, token = FeedSession.token).posts.filter { !it.isExpired }
    suspend fun user(id: String): FeedUser = FeedApi.send("GET", "/users/$id", FeedUserResponse::class.java, token = FeedSession.token).user
    suspend fun user(username: String, byName: Boolean): FeedUser = FeedApi.send("GET", "/users/by-name/$username", FeedUserResponse::class.java, token = FeedSession.token).user
    suspend fun userPosts(id: String, replies: Boolean): List<FeedPost> {
        val query = mutableMapOf("author" to id, "limit" to FeedConfig.pageSize.toString())
        if (replies) query["replies"] = "1"
        return FeedApi.send("GET", "/posts", FeedPostsResponse::class.java, query = query, token = FeedSession.token).posts.filter { !it.isExpired }
    }
    suspend fun search(q: String): FeedSearchResponse = FeedApi.send("GET", "/search", FeedSearchResponse::class.java, query = mapOf("q" to q), token = FeedSession.token)

    // ---- Things that need an account ----

    private suspend fun <T> signedCall(block: suspend () -> T): T = try { block() } catch (e: FeedApiError.Unauthorized) { FeedSession.handleUnauthorized(); throw e }

    /** Writes a post, or a reply when [parentId] is given. Returns what the server stored. */
    /** Goes up when a reply is sent, so an open post page loads again. */
    var postedTick by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    suspend fun publish(context: android.content.Context, text: String, parentId: String? = null, imageIds: List<String> = emptyList(), videoId: String? = null, more: List<String> = emptyList()): FeedPost = signedCall {
        val body = mutableMapOf<String, Any?>("text" to text, "scriptProfile" to FeedScript.currentProfile(context))
        if (more.isNotEmpty()) body["more"] = FeedApi.gson.toJson(more)
        if (parentId != null) body["parentId"] = parentId
        if (imageIds.isNotEmpty()) body["imageIds"] = imageIds.joinToString(",")
        if (videoId != null) body["videoId"] = videoId
        FeedApi.send("POST", "/posts", FeedPost::class.java, body = body, token = FeedSession.token)
    }.also { if (parentId == null) refresh() else postedTick++ }

    /** Uploads a prepared video and its still picture; the returned id goes into [publish]'s `videoId`. */
    suspend fun uploadVideo(video: FeedPreparedVideo): FeedVideo = signedCall {
        val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { video.file.readBytes() }
        val uploaded = FeedApi.send("POST", "/videos", FeedVideo::class.java, query = mapOf("w" to "${video.width}", "h" to "${video.height}", "ms" to "${video.milliseconds}"), file = bytes, fileType = "video/mp4", token = FeedSession.token, timeoutMs = 120_000)
        FeedApi.send("PUT", "/videos/${uploaded.id}/poster", FeedEmpty::class.java, file = video.poster, token = FeedSession.token, timeoutMs = 60_000)
        uploaded
    }

    suspend fun uploadImage(jpeg: ByteArray, width: Int, height: Int): FeedImage = signedCall {
        FeedApi.send("POST", "/images", FeedImage::class.java, query = mapOf("w" to "$width", "h" to "$height"), file = jpeg, token = FeedSession.token)
    }

    /** Changes the words of your own post (the server only allows it for 15 minutes). */
    suspend fun edit(context: android.content.Context, post: FeedPost, text: String): FeedPost = signedCall {
        val saved = FeedApi.send("PATCH", "/posts/${post.id}", FeedPost::class.java, body = mapOf("text" to text, "scriptProfile" to FeedScript.currentProfile(context)), token = FeedSession.token)
        edits[saved.id] = saved
        posts = posts.map { if (it.id == saved.id) saved else it }
        saved
    }

    suspend fun delete(post: FeedPost): Boolean = runCatching { signedCall { FeedApi.send("DELETE", "/posts/${post.id}", FeedEmpty::class.java, token = FeedSession.token) } }.isSuccess.also { ok -> if (ok) { deletedIds.add(post.id); posts = posts.filter { it.id != post.id } } }

    suspend fun report(post: FeedPost, reason: String, note: String): Boolean = runCatching { signedCall { FeedApi.send("POST", "/posts/${post.id}/report", FeedEmpty::class.java, body = reportBody(reason, note), token = FeedSession.token) } }.isSuccess
    suspend fun reportUser(id: String, reason: String, note: String): Boolean = runCatching { signedCall { FeedApi.send("POST", "/users/$id/report", FeedEmpty::class.java, body = reportBody(reason, note), token = FeedSession.token) } }.isSuccess
    private fun reportBody(reason: String, note: String): Map<String, Any?> = if (note.isEmpty()) mapOf("reason" to reason) else mapOf("reason" to reason, "note" to note)

    suspend fun setFollowing(follow: Boolean, userId: String): FeedFollowResponse? =
        runCatching { signedCall { FeedApi.send(if (follow) "POST" else "DELETE", "/users/$userId/follow", FeedFollowResponse::class.java, token = FeedSession.token) } }.getOrNull()

    /** Hides everything by that person, here and from now on (the server remembers it for this account). */
    suspend fun block(userId: String): Boolean = runCatching { signedCall { FeedApi.send("POST", "/users/$userId/block", FeedEmpty::class.java, token = FeedSession.token) } }.isSuccess.also { ok -> if (ok) posts = posts.filter { it.userId != userId } }
    suspend fun unblock(userId: String): Boolean = runCatching { signedCall { FeedApi.send("DELETE", "/users/$userId/block", FeedEmpty::class.java, token = FeedSession.token) } }.isSuccess.also { if (it) refresh() }
    suspend fun blockedUsers(): List<FeedUser>? = runCatching { signedCall { FeedApi.send("GET", "/blocks", FeedUsersResponse::class.java, token = FeedSession.token) }.users }.getOrNull()
    suspend fun followList(userId: String, followers: Boolean): List<FeedUser>? =
        runCatching { FeedApi.send("GET", "/users/$userId/${if (followers) "followers" else "following"}", FeedUsersResponse::class.java, token = FeedSession.token).users }.getOrNull()

    suspend fun activity(): List<FeedActivityItem>? = runCatching { signedCall { FeedApi.send("GET", "/activity", FeedActivityResponse::class.java, token = FeedSession.token) }.items }.getOrNull()

    /** Changes the signed-in person's own profile: only the fields given are sent. */
    suspend fun updateMe(fields: Map<String, Any?>): FeedUser = signedCall {
        val user = FeedApi.send("PATCH", "/me", FeedUserResponse::class.java, body = fields, token = FeedSession.token).user
        FeedSession.updateUser(user)
        user
    }

    /** Sets a photo as the signed-in person's picture (a square JPEG; it replaces any symbols). */
    suspend fun uploadAvatar(jpeg: ByteArray): FeedUser = signedCall {
        val user = FeedApi.send("PUT", "/me/avatar", FeedUserResponse::class.java, file = jpeg, token = FeedSession.token).user
        FeedSession.updateUser(user)
        user
    }

    /** Takes the picture away (photo or symbols): back to the Bitik letter. */
    suspend fun removeAvatar(): FeedUser = signedCall {
        val user = FeedApi.send("DELETE", "/me/avatar", FeedUserResponse::class.java, token = FeedSession.token).user
        FeedSession.updateUser(user)
        user
    }

    suspend fun loadMe() { runCatching { signedCall { FeedApi.send("GET", "/me", FeedUserResponse::class.java, token = FeedSession.token) }.user }.onSuccess { FeedSession.updateUser(it) } }

    /** Removes the account and everything of it on the server, then signs out here. */
    suspend fun deleteAccount(): Boolean {
        val ok = runCatching { signedCall { FeedApi.send("DELETE", "/me", FeedEmpty::class.java, token = FeedSession.token) } }.isSuccess
        if (ok) { FeedPush.forget(); signOut() }
        return ok
    }

    fun signOut() {
        FeedPush.unregister() // before the session goes, so the Worker still knows who is asking
        FeedSession.signOut()
        posts = emptyList(); likeOverrides.clear(); following = false
        refresh()
    }
}
