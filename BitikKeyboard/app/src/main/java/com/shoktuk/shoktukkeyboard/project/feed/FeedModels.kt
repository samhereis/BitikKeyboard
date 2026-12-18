package com.shoktuk.shoktukkeyboard.project.feed

/** A person. [username] is null until they chose one right after the first sign-in. */
data class FeedUser(
    val id: String,
    val username: String? = null,
    val bio: String? = null,
    val blockedByMe: Boolean? = null,
    /** Up to two symbols as the picture, or (when [avatarVersion] is set) a photo at /users/<id>/avatar. */
    val avatarText: String? = null,
    val avatarVersion: Long? = null,
    /** An index into [FeedTheme.palette]; null = the default from the id. */
    val avatarColor: Int? = null,
    val usernameNextChange: Long? = null,
    val followerCount: Int? = null,
    val followingCount: Int? = null,
    val followedByMe: Boolean? = null,
)

data class FeedImage(val id: String, val w: Int, val h: Int)

/** The one short video of a post (a post has photos or a video, not both); [ms] is its length. */
data class FeedVideo(val id: String, val w: Int, val h: Int, val ms: Int)

data class FeedPost(
    val id: String,
    val userId: String,
    val authorName: String,
    val text: String,
    /** Milliseconds since 1970, as the server stores it. */
    val createdAt: Long,
    val parentId: String? = null,
    val parentAuthorName: String? = null,
    val likeCount: Int = 0,
    val replyCount: Int = 0,
    val likedByMe: Boolean = false,
    val avatarText: String? = null,
    val avatarVersion: Long? = null,
    val avatarColor: Int? = null,
    val images: List<FeedImage>? = null,
    val video: FeedVideo? = null,
    /** The author's Bitik settings when they wrote it (e.g. "var=std;ang=1;ay=0"); null for older posts. */
    val scriptProfile: String? = null,
    val editedAt: Long? = null,
    val threadCount: Int = 0,
) {
    /** When the post deletes itself. */
    val expiresAt: Long get() = createdAt + FeedConfig.postLifetimeMs
    val isExpired: Boolean get() = expiresAt <= System.currentTimeMillis()
    val canStillEdit: Boolean get() = System.currentTimeMillis() - createdAt < FeedConfig.editWindowMs
}

/** One line of the Activity tab. */
data class FeedActivityItem(
    /** like, reply, follow or mention */
    val kind: String,
    val at: Long,
    val actorId: String,
    val actorName: String,
    val actorAvatarText: String? = null,
    val actorAvatarVersion: Long? = null,
    val actorAvatarColor: Int? = null,
    val postId: String? = null,
    val excerpt: String = "",
    val context: String? = null,
    val itemId: String? = null,
    val likeCount: Int? = null,
    val replyCount: Int? = null,
    val likedByMe: Boolean? = null,
    val followedByMe: Boolean? = null,
)

data class FeedPostsResponse(val posts: List<FeedPost> = emptyList())
data class FeedUserResponse(val user: FeedUser)
data class FeedUsersResponse(val users: List<FeedUser> = emptyList())
data class FeedActivityResponse(val items: List<FeedActivityItem> = emptyList())
data class FeedLikeResponse(val likeCount: Int, val likedByMe: Boolean)
data class FeedFollowResponse(val followedByMe: Boolean, val followerCount: Int)
data class FeedAuthResponse(val token: String, val user: FeedUser)
data class FeedSearchResponse(val users: List<FeedUser> = emptyList(), val posts: List<FeedPost> = emptyList())

class FeedEmpty

/** Why someone is reported: the code is what the server stores. */
val feedReportReasons = listOf("spam" to "reasonSpam", "harassment" to "reasonHarassment", "hate" to "reasonHate", "violence" to "reasonViolence",
    "selfHarm" to "reasonSelfHarm", "impersonation" to "reasonImpersonation", "other" to "reasonOther")
