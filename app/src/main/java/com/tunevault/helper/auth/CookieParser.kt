package com.tunevault.helper.auth


/**
 * Cookie/token parsing compatible with Metrolist's TokenLoginScreen and
 * LastWave's CookieNormalizer: accepts the structured
 * `***INNERTUBE COOKIE*** =…` token blob, a raw Cookie header, a browser
 * JSON export, or a Netscape cookies.txt — and emits the same structured
 * token text those clients paste.
 */
object CookieParser {

    private val AUTH_NAMES = listOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")

    data class ParsedToken(
        val cookie: String,
        val visitorData: String?,
        val dataSyncId: String?,
        val authUser: String?,
        val isStructured: Boolean,
        val accountName: String?,
        val accountEmail: String?,
        val accountChannelHandle: String?,
    )

    private fun tokenFieldRegex(name: String) =
        Regex("""\*\*\*$name\*\*\*[ \t]*=?[ \t]*(.*?)(?=\n\*\*\*|$)""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    private val COOKIE_REGEX = tokenFieldRegex("INNERTUBE COOKIE")
    private val VISITOR_DATA_REGEX = tokenFieldRegex("VISITOR DATA")
    private val DATASYNC_ID_REGEX = tokenFieldRegex("DATASYNC ID")
    private val ACCOUNT_NAME_REGEX = tokenFieldRegex("ACCOUNT NAME")
    private val ACCOUNT_EMAIL_REGEX = tokenFieldRegex("ACCOUNT EMAIL")
    private val ACCOUNT_HANDLE_REGEX = tokenFieldRegex("ACCOUNT CHANNEL HANDLE")
    private val AUTH_USER_REGEX = Regex(
        """(?:\*\*\*AUTH USER\*\*\*|x-goog-authuser|X-Goog-AuthUser|SESSION_INDEX)["']?\s*[:=]?\s*["']?([0-9]+)""",
        setOf(RegexOption.IGNORE_CASE),
    )

    fun sanitizeCookie(cookie: String): String = normalizeCookieInput(cookie).removeSuffix(";").trim()

    fun normalizeCookieInput(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return ""

        // JSON cookie exports (browser extensions): regex extraction per object
        // block, like LastWave's CookieNormalizer. Deliberately avoids org.json
        // so this logic is unit-testable on the JVM (android.jar stubs throw).
        val jsonCookies = if (value.startsWith("[") || value.startsWith("{")) {
            val blockPattern = Regex("""\{[^{}]*\}""")
            val namePattern = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"")
            val valuePattern = Regex("\"value\"\\s*:\\s*\"([^\"]*)\"")
            val domainPattern = Regex("\"domain\"\\s*:\\s*\"([^\"]*)\"")
            buildList {
                for (match in blockPattern.findAll(value)) {
                    val block = match.value
                    val domain = domainPattern.find(block)?.groupValues?.get(1)
                    if (!isYouTubeCookieDomain(domain)) continue
                    val name = namePattern.find(block)?.groupValues?.get(1)
                    val cookieValue = valuePattern.find(block)?.groupValues?.get(1)
                    cookieEntry(name, cookieValue)?.let(::add)
                }
            }.takeIf { it.isNotEmpty() }
        } else null
        if (jsonCookies != null) return jsonCookies.joinToString("; ")

        val headerCookies = mutableListOf<String>()
        val netscapeCookies = mutableListOf<String>()
        value.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith("Cookie:", ignoreCase = true) ->
                    line.substringAfter(':').trim().takeIf { it.isNotBlank() }?.let(headerCookies::add)
                line.startsWith("Set-Cookie:", ignoreCase = true) ->
                    line.substringAfter(':').substringBefore(';').trim()
                        .takeIf { it.isNotBlank() }?.let(headerCookies::add)
                line.count { it == '\t' } >= 6 -> {
                    val fields = line.split('\t')
                    val domain = fields.firstOrNull()?.removePrefix("#HttpOnly_")
                    if (!isYouTubeCookieDomain(domain)) return@forEach
                    cookieEntry(fields.getOrNull(fields.lastIndex - 1), fields.lastOrNull())
                        ?.let(netscapeCookies::add)
                }
            }
        }
        if (headerCookies.isNotEmpty()) return headerCookies.joinToString("; ")
        if (netscapeCookies.isNotEmpty()) return netscapeCookies.joinToString("; ")

        return value.removePrefix("Cookie:").removePrefix("cookie:").trim()
    }

    private fun cookieEntry(name: String?, value: String?): String? {
        if (name.isNullOrBlank() || value == null) return null
        if (!Regex("[!#\$%&'*+.^_`|~0-9A-Za-z-]+").matches(name)) return null
        if (value.any { it <= '\u001F' || it == '\u007F' || it == ';' }) return null
        return "$name=$value"
    }

    private fun isYouTubeCookieDomain(domain: String?): Boolean {
        val normalized = domain?.trim()?.removePrefix(".")?.lowercase() ?: return false
        return normalized == "youtube.com" || normalized.endsWith(".youtube.com")
    }

    fun sanitizeDataSyncId(dataSyncId: String): String =
        dataSyncId.trim().substringBefore("||").ifBlank {
            dataSyncId.trim().substringAfter("||", "").trim()
        }

    fun sanitizeVisitorData(visitorData: String): String =
        visitorData.filterNot(Char::isWhitespace).removePrefix("=")

    fun sanitizeAuthUser(authUser: String): String =
        authUser.filter { it.isDigit() }.ifBlank { "0" }

    fun parseCookieString(cookie: String): Map<String, String> =
        cookie.split(';').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
        }.toMap()

    /** First supported signing cookie (SAPISID family), or null. */
    fun sapisid(cookie: String): String? {
        val map = parseCookieString(cookie)
        return AUTH_NAMES.firstNotNullOfOrNull { map[it]?.takeIf { v -> v.isNotEmpty() } }
    }

    fun hasAuthCookie(cookie: String): Boolean = sapisid(cookie) != null

    fun parseToken(token: String): ParsedToken {
        val isStructured = token.contains("***")
        val cookie = COOKIE_REGEX.find(token)?.groupValues?.get(1)?.let(::sanitizeCookie)
            ?: if (!isStructured) sanitizeCookie(token) else ""
        fun field(regex: Regex) = regex.find(token)?.groupValues?.get(1)?.trim()
        return ParsedToken(
            cookie = cookie,
            visitorData = field(VISITOR_DATA_REGEX)?.let(::sanitizeVisitorData),
            dataSyncId = field(DATASYNC_ID_REGEX)?.let(::sanitizeDataSyncId),
            authUser = AUTH_USER_REGEX.find(token)?.groupValues?.get(1),
            isStructured = isStructured,
            accountName = field(ACCOUNT_NAME_REGEX),
            accountEmail = field(ACCOUNT_EMAIL_REGEX),
            accountChannelHandle = field(ACCOUNT_HANDLE_REGEX),
        )
    }

    /** The exact blob Metrolist/Prism/BitChord token login accepts. */
    fun buildTokenText(
        cookie: String, visitorData: String, dataSyncId: String, authUser: String,
        accountName: String = "", accountEmail: String = "", accountChannelHandle: String = "",
    ): String = buildList {
        sanitizeCookie(cookie).takeIf { it.isNotBlank() }?.let { add("***INNERTUBE COOKIE*** =$it") }
        sanitizeVisitorData(visitorData).takeIf { it.isNotBlank() }?.let { add("***VISITOR DATA*** =$it") }
        sanitizeDataSyncId(dataSyncId).takeIf { it.isNotBlank() }?.let { add("***DATASYNC ID*** =$it") }
        add("***AUTH USER*** =${sanitizeAuthUser(authUser)}")
        add("***ACCOUNT NAME*** =$accountName")
        add("***ACCOUNT EMAIL*** =$accountEmail")
        add("***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandle")
    }.joinToString("\n")
}
