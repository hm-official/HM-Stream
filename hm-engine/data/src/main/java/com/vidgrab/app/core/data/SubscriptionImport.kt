package com.vidgrab.app.core.data

import com.vidgrab.app.core.model.ChannelSub
import org.json.JSONObject

/**
 * Reads a YouTube subscription list from a file the user exported:
 *  - Google Takeout `subscriptions.csv` (Channel ID, Channel URL, Channel title)
 *  - NewPipe / app JSON export (`{"subscriptions":[{"url":…,"name":…}]}`)
 *  - the old YouTube OPML export (`<outline … xmlUrl="…channel_id=UC…">`)
 *  - or just a list of channel links, one per line.
 * Pure function: nothing is fetched, nothing is sent anywhere.
 */
object SubscriptionImport {
    private const val CHANNEL_BASE = "https://www.youtube.com/channel/"
    private val channelId = Regex("""UC[0-9A-Za-z_-]{22}""")

    fun parse(raw: String, now: Long = System.currentTimeMillis()): List<ChannelSub> {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return emptyList()
        val found = when {
            text.startsWith("{") -> parseJson(text)
            text.startsWith("<") -> parseOpml(text)
            else -> parseCsvOrLinks(text)
        }
        // Newest-first order is not known in an export; spread the timestamps so the list keeps the file's order.
        return found.distinctBy { it.channelUrl }.mapIndexed { i, s -> s.copy(subscribedAt = now - i) }
    }

    private fun parseJson(text: String): List<ChannelSub> = runCatching {
        val arr = JSONObject(text).optJSONArray("subscriptions") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val url = normalise(o.optString("url")) ?: return@mapNotNull null
            ChannelSub(url, o.optString("name").ifBlank { url.substringAfterLast('/') })
        }
    }.getOrDefault(emptyList())

    private fun parseOpml(text: String): List<ChannelSub> {
        val out = ArrayList<ChannelSub>()
        Regex("""<outline[^>]*>""").findAll(text).forEach { m ->
            val tag = m.value
            val id = channelId.find(attr(tag, "xmlUrl") ?: "")?.value ?: return@forEach
            val name = attr(tag, "title") ?: attr(tag, "text") ?: id
            out += ChannelSub(CHANNEL_BASE + id, unescape(name))
        }
        return out
    }

    private fun attr(tag: String, name: String) = Regex("""\b$name="([^"]*)"""").find(tag)?.groupValues?.get(1)

    private fun unescape(s: String) = s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")

    private fun parseCsvOrLinks(text: String): List<ChannelSub> {
        val rows = csvRows(text)
        if (rows.isEmpty()) return emptyList()
        val header = rows.first().map { it.trim().lowercase() }
        val idCol = header.indexOfFirst { it == "channel id" || it == "channel_id" }
        val urlCol = header.indexOfFirst { it == "channel url" || it == "channel_url" }
        val nameCol = header.indexOfFirst { it == "channel title" || it == "channel name" || it == "title" }
        if (idCol < 0 && urlCol < 0) {
            // No header: every line that holds a channel link (or id) is one channel.
            return rows.mapNotNull { r ->
                val cell = r.firstOrNull { normalise(it) != null } ?: return@mapNotNull null
                val url = normalise(cell)!!
                ChannelSub(url, r.getOrNull(r.indexOf(cell) + 1)?.trim().orEmpty().ifBlank { url.substringAfterLast('/') })
            }
        }
        return rows.drop(1).mapNotNull { r ->
            val id = r.getOrNull(idCol)?.trim().orEmpty()
            val url = (if (id.matches(channelId)) CHANNEL_BASE + id else null) ?: normalise(r.getOrNull(urlCol).orEmpty()) ?: return@mapNotNull null
            ChannelSub(url, r.getOrNull(nameCol)?.trim().orEmpty().ifBlank { url.substringAfterLast('/') })
        }
    }

    /** A channel link or id as the app's canonical https://www.youtube.com/channel/UC… form (null when it isn't one). */
    internal fun normalise(value: String): String? {
        val v = value.trim()
        if (v.matches(channelId)) return CHANNEL_BASE + v
        val id = channelId.find(v)?.value
        if (id != null && v.contains("youtube.com")) return CHANNEL_BASE + id
        // Handle / custom-name links have no id in them; keep them as they are (https, no query).
        if (v.contains("youtube.com/@") || v.contains("youtube.com/c/") || v.contains("youtube.com/user/")) {
            return "https://www.youtube.com/" + v.substringAfter("youtube.com/").substringBefore('?').trimEnd('/')
        }
        return null
    }

    /** Minimal CSV reader: quoted fields, doubled quotes, commas and line breaks inside quotes. */
    private fun csvRows(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        fun endCell() { row.add(cell.toString()); cell.setLength(0) }
        fun endRow() { endCell(); if (row.any { it.isNotBlank() }) rows.add(row); row = ArrayList() }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                !quoted && c == ',' -> endCell()
                !quoted && c == '\n' -> endRow()
                !quoted && c == '\r' -> Unit
                else -> cell.append(c)
            }
            i++
        }
        endRow()
        return rows
    }
}
