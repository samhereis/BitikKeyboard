package com.shoktuk.shoktukkeyboard.project.feed

/** Everything the Feed (Bitme) needs to be pointed at. The rest of the app never reads this. */
object FeedConfig {
    /** The Cloudflare Worker, without a trailing slash. Same backend as the iPhone app. */
    const val apiBaseUrl = "https://bitik-feed.samagan888.workers.dev"

    /** Posts live this long; the server deletes them for real, the app also hides them on its own if the cleanup is late. */
    const val postLifetimeMs = 3L * 24 * 60 * 60 * 1000

    const val privacyPolicyUrl = "https://sites.google.com/view/privacy-policy-shoktuk/home"
    const val termsUrl = "https://sites.google.com/view/privacy-policy-shoktuk/terms-of-use-and-community-rules"

    /**
     * The *Web application* OAuth client id from Google Cloud Console (not the Android one): the Android app asks Google for a token meant for it,
     * and the Worker must list it in GOOGLE_CLIENT_ID. Empty = the Google button is hidden.
     */
    const val googleWebClientId = "107862473000-qjisd69uetejmsh7ffksf28pova51g9t.apps.googleusercontent.com"

    /** The Apple *Services ID* (with the Worker's /auth/apple/callback as its return URL): Apple signs in on Android through a web page. Empty = the Apple button is hidden. */
    const val appleServicesId = "com.shoktuk.bitikkeyboard.android"

    const val maxPostLength = 500
    const val maxThreadParts = 10
    const val editWindowMs = 15L * 60 * 1000
    const val maxBioLength = 150
    const val pageSize = 30
}
