package com.example.chromeredirect.data

import java.util.Locale

sealed interface RuleValidationResult {
    data class Valid(val rule: RedirectRule) : RuleValidationResult
    data object InvalidOrSameAddress : RuleValidationResult
}

object RedirectDomainLogic {

    fun extractHost(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val schemeSeparator = trimmed.indexOf("://")
        val withoutScheme = if (schemeSeparator >= 0) {
            val scheme = trimmed.substring(0, schemeSeparator)
            if (scheme.isEmpty() || !scheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) {
                return ""
            }
            trimmed.substring(schemeSeparator + 3)
        } else {
            trimmed
        }

        val authorityEnd = withoutScheme.indexOfFirst { it == '/' || it == '?' || it == '#' }
        val authority = if (authorityEnd >= 0) {
            withoutScheme.substring(0, authorityEnd)
        } else {
            withoutScheme
        }

        if (authority.isEmpty() || authority.any { it.isWhitespace() }) return ""

        val hostAndPort = authority.substringAfterLast('@')
        if (hostAndPort.isEmpty()) return ""

        val rawHost = if (hostAndPort.startsWith("[")) {
            val closingBracket = hostAndPort.indexOf(']')
            if (closingBracket <= 1) return ""
            hostAndPort.substring(1, closingBracket)
        } else {
            hostAndPort.substringBefore(':')
        }

        val normalized = rawHost.trimEnd('.').lowercase(Locale.ROOT)
        if (!isValidDomainHost(normalized)) return ""
        return normalized
    }

    private fun isValidDomainHost(host: String): Boolean {
        if (host.isEmpty() || !host.contains('.') || host.contains("..")) return false
        val labels = host.split('.')
        return labels.all { label ->
            label.isNotEmpty() &&
                !label.startsWith('-') &&
                !label.endsWith('-') &&
                label.all { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }
        }
    }

    fun normalizeDestination(rawDestination: String): String {
        val trimmed = rawDestination.trim()
        if (trimmed.isEmpty()) return ""
        val schemeSeparator = trimmed.indexOf("://")
        return if (schemeSeparator >= 0) {
            val scheme = trimmed.substring(0, schemeSeparator).lowercase(Locale.ROOT)
            val rest = trimmed.substring(schemeSeparator)
            "$scheme$rest"
        } else {
            "https://$trimmed"
        }
    }

    fun validateRule(sourceInput: String, destinationInput: String): RuleValidationResult {
        val sourceHost = extractHost(sourceInput)
        val normalizedDestination = normalizeDestination(destinationInput)
        val destinationHost = extractHost(normalizedDestination)

        val isInvalid = sourceHost.isEmpty() ||
            destinationHost.isEmpty() ||
            !normalizedDestination.startsWith("https://") ||
            matchesDomain(destinationHost, sourceHost)

        return if (isInvalid) {
            RuleValidationResult.InvalidOrSameAddress
        } else {
            RuleValidationResult.Valid(
                RedirectRule(
                    sourceHost = sourceHost,
                    destinationUrl = normalizedDestination
                )
            )
        }
    }

    fun matchesDomain(currentHost: String, ruleSourceHost: String): Boolean {
        if (currentHost.isEmpty() || ruleSourceHost.isEmpty()) return false
        return currentHost == ruleSourceHost || currentHost.endsWith(".$ruleSourceHost")
    }

    fun findRedirectTarget(currentUrlText: String, rules: Map<String, String>): String? {
        val currentHost = extractHost(currentUrlText)
        if (currentHost.isEmpty()) return null

        val matchedEntry = rules.entries
            .filter { (sourceKey, _) -> matchesDomain(currentHost, sourceKey) }
            .maxByOrNull { (sourceKey, _) -> sourceKey.length }
            ?: return null

        val destinationUrl = matchedEntry.value
        val destinationHost = extractHost(destinationUrl)
        val causesLoop = rules.keys.any { otherSource ->
            matchesDomain(destinationHost, otherSource)
        }
        if (causesLoop) return null

        return destinationUrl
    }
}
