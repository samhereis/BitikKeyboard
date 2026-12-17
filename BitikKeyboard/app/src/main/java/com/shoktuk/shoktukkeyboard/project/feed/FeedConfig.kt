package com.shoktuk.shoktukkeyboard.project.feed

/** Everything the Feed (Bitme) needs to be pointed at. The rest of the app never reads this. */
object FeedConfig {
    /** The Cloudflare Worker, without a trailing slash. Same backend as the iPhone app. */
    const val apiBaseUrl = "https://bitik-feed.samagan888.workers.dev"

    /** Posts live this long; the server deletes them for real, the app also hides them on its own if the cleanup is late. */
    const val postLifetimeMs = 3L * 24 * 60 * 60 * 1000

    const val privacyPolicyUrl = "https://sites.google.com/view/privacy-policy-shoktuk/home"
    const val termsUrl = "https://sites.google.com/view/privacy-policy-shoktuk/terms-of-use-and-community-rules"

    const val maxPostLength = 500
    const val maxThreadParts = 10
    const val editWindowMs = 15L * 60 * 1000
    const val maxBioLength = 150
    const val pageSize = 30
}
