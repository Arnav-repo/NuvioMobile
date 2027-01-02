package com.nuvio.app.features.plugins

internal sealed interface CloudStreamSettingsOutcome {
    data object OpenedNative : CloudStreamSettingsOutcome
    data class OpenFallbackDialog(val layoutJson: String) : CloudStreamSettingsOutcome
    data class Error(val message: String) : CloudStreamSettingsOutcome
}

internal sealed interface CloudStreamRepoInput {
    data class DirectUrl(val url: String) : CloudStreamRepoInput
    data class ShortCode(val code: String, val lookupUrl: String) : CloudStreamRepoInput
    data class Invalid(val message: String) : CloudStreamRepoInput
}

private val CS3_SCHEME_REGEX = Regex("^(cloudstreamrepo://|https://cs\\.repo/\\??)", RegexOption.IGNORE_CASE)
private val CS3_SHORTCODE_REGEX = Regex("^[a-zA-Z0-9_-]+$")
private val CS3_PYMD_SHORTCODE_REGEX = Regex("^![a-zA-Z0-9_-]+$")
private val CS3_SHORTLINK_HOST_REGEX = Regex("^https?://(www\\.)?(cutt\\.ly|py\\.md)/([^/?#]+).*", RegexOption.IGNORE_CASE)

internal fun isCloudStreamRepoSchemeOrShortCode(rawInput: String): Boolean {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return false
    return CS3_SCHEME_REGEX.containsMatchIn(trimmed) ||
        CS3_SHORTCODE_REGEX.matches(trimmed) ||
        CS3_PYMD_SHORTCODE_REGEX.matches(trimmed) ||
        CS3_SHORTLINK_HOST_REGEX.matches(trimmed)
}

internal fun isCloudStreamShortLinkUrl(url: String): Boolean =
    CS3_SHORTLINK_HOST_REGEX.matches(url.trim())

internal fun parseCloudStreamRepoInput(rawInput: String): CloudStreamRepoInput {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
        return CloudStreamRepoInput.Invalid("Enter a CloudStream repository URL or shortcode.")
    }

    // Handle cloudstreamrepo:// and https://cs.repo/? links (fixed so stripped http(s):// isn't reverted)
    if (CS3_SCHEME_REGEX.containsMatchIn(trimmed)) {
        val stripped = trimmed.replace(CS3_SCHEME_REGEX, "").trim()
        if (stripped.isEmpty()) {
            return CloudStreamRepoInput.Invalid("Invalid CloudStream repository link.")
        }
        if (CS3_PYMD_SHORTCODE_REGEX.matches(stripped) || CS3_SHORTCODE_REGEX.matches(stripped)) {
            return parseCloudStreamRepoInput(stripped)
        }
        val normalized = if (stripped.startsWith("http://", ignoreCase = true) || stripped.startsWith("https://", ignoreCase = true)) {
            stripped
        } else {
            "https://$stripped"
        }
        return parseCloudStreamRepoInput(normalized)
    }

    // Handle !shortcode -> py.md
    if (CS3_PYMD_SHORTCODE_REGEX.matches(trimmed)) {
        val code = trimmed.removePrefix("!")
        return CloudStreamRepoInput.ShortCode(
            code = trimmed,
            lookupUrl = "https://py.md/$code",
        )
    }

    // Handle shortcode -> cutt.ly
    if (CS3_SHORTCODE_REGEX.matches(trimmed)) {
        return CloudStreamRepoInput.ShortCode(
            code = trimmed,
            lookupUrl = "https://cutt.ly/$trimmed",
        )
    }

    val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else {
        "https://$trimmed"
    }

    // Resolve direct cutt.ly / py.md shortlinks too
    val shortMatch = CS3_SHORTLINK_HOST_REGEX.matchEntire(withScheme)
    if (shortMatch != null) {
        val host = shortMatch.groupValues[2].lowercase()
        val code = shortMatch.groupValues[3]
        if (!code.equals("404", ignoreCase = true)) {
            return CloudStreamRepoInput.ShortCode(
                code = code,
                lookupUrl = "https://$host/$code",
            )
        }
    }

    return CloudStreamRepoInput.DirectUrl(withScheme.substringBefore("#"))
}

internal fun isInvalidShortCodeRedirect(location: String): Boolean {
    val normalized = location.trim().removeSuffix("/").lowercase()
    if (normalized.isEmpty()) return true
    return normalized == "https://cutt.ly" ||
        normalized == "http://cutt.ly" ||
        normalized.startsWith("https://cutt.ly/404") ||
        normalized.startsWith("http://cutt.ly/404") ||
        normalized == "https://py.md" ||
        normalized == "http://py.md" ||
        normalized.startsWith("https://py.md/404") ||
        normalized.startsWith("http://py.md/404")
}
