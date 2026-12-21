package com.shoktuk.shoktukkeyboard.project.feed

/** Where the Feed tab is: a page on top of the tab's own back stack. */
sealed interface FeedPage {
    data object Settings : FeedPage
    data object Account : FeedPage
    data object Blocked : FeedPage
    data object EditProfile : FeedPage
    /** The composer sheet: a new bitme, or (with a parent) a reply; [draft] is text already typed in the reply bar. */
    data class Compose(val parent: FeedPost? = null, val draft: String = "") : FeedPage
    /** [focusReply]: opened by the comment button, so the reply bar takes focus and the keyboard opens. */
    data class Post(val id: String, val first: FeedPost?, val focusReply: Boolean = false) : FeedPage
    data class Profile(val userId: String?, val username: String?) : FeedPage
    data class FollowList(val userId: String, val followers: Boolean) : FeedPage
}

/** What any Feed screen can ask for. Built once by [FeedRoot]. */
class FeedNav(
    val openPost: (FeedPost) -> Unit,
    val openProfile: (String) -> Unit,
    val openMention: (String) -> Unit,
    val push: (FeedPage) -> Unit,
    val back: () -> Unit,
    /** Opens the report sheet for a post (or, with a null post, for a person). */
    val report: (post: FeedPost?, userId: String) -> Unit,
    val edit: (FeedPost) -> Unit,
    val needSignIn: () -> Unit,
    /** False on the post's own page, where tapping a post does nothing. */
    val opensPost: Boolean = true,
    /** The comment button: opens the post with the reply bar focused; on the post's own page it only focuses the bar. */
    val reply: (FeedPost) -> Unit = openPost,
) {
    /** The same, except that tapping the post does nothing (on the post's own page). */
    fun withoutOpenPost() = FeedNav({}, openProfile, openMention, push, back, report, edit, needSignIn, opensPost = false, reply = reply)

    /** The same, with another comment-button action (on the post's own page: focus the reply bar). */
    fun withReply(action: (FeedPost) -> Unit) = FeedNav(openPost, openProfile, openMention, push, back, report, edit, needSignIn, opensPost, action)
}
