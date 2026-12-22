package com.vaibhav.kharchapaani.domain

/**
 * Invite and friend codes: 8 characters from the server's 32-symbol alphabet. Shared as a web link
 * (site/join.html), which a chat app makes tappable and which opens the app; the app's own
 * `kharchapaani://` form still works. The code sits after `#`, which is never sent to the web server.
 * Parsing is forgiving about how a code was pasted or typed; anything that can't be a valid code is
 * rejected before it reaches the server.
 */
object InviteLink {

    const val SCHEME = "kharchapaani"
    const val HOST = "join"
    const val FRIEND_HOST = "friend"
    const val WEB_HOST = "vaibhavcodesx.github.io"
    const val WEB_PATH = "/kharcha-paani-site/join.html"
    private const val WEB = "https://$WEB_HOST$WEB_PATH"
    private const val FRIEND_MARK = "f-"

    // Matches the server's check constraint: no 0/O or 1/I, so a code read aloud can't be misheard.
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LENGTH = 8
    private val WEB_PATTERN = Regex.escape(WEB)
    private val LINK = Regex("(?:$SCHEME://$HOST/|$WEB_PATTERN#)([A-Za-z0-9-]+)", RegexOption.IGNORE_CASE)
    private val FRIEND_LINK = Regex("(?:$SCHEME://$FRIEND_HOST/|$WEB_PATTERN#$FRIEND_MARK)([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)

    fun linkFor(code: String): String = "$WEB#$code"

    fun friendLinkFor(code: String): String = "$WEB#$FRIEND_MARK$code"

    /** Accepts the link, the bare code, or a shared message containing the link; case, spaces and dashes are ignored. */
    fun parse(input: String): String? {
        val raw = LINK.find(input)?.groupValues?.get(1) ?: input
        val code = raw.uppercase().filterNot { it.isWhitespace() || it == '-' }
        return code.takeIf(::isValid)
    }

    /** A scanned QR must contain only the app's invite link. */
    fun parseQr(input: String): String? = LINK.matchEntire(input.trim())?.groupValues?.get(1)?.let(::parse)

    /** The code in a friend link. A bare code is not one: it could as easily be a group's. */
    fun parseFriend(input: String): String? =
        FRIEND_LINK.find(input)?.groupValues?.get(1)?.uppercase()?.takeIf(::isValid)

    fun isValid(code: String): Boolean = code.length == LENGTH && code.all { it in ALPHABET }
}
