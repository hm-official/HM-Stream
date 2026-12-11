package com.vidgrab.app.core.data

import com.vidgrab.app.core.database.PlayHistoryDao
import com.vidgrab.app.core.database.PlayHistoryEntity
import com.vidgrab.app.core.database.SavedVideoDao
import com.vidgrab.app.core.database.asEntity
import com.vidgrab.app.core.database.asModel
import com.vidgrab.app.core.database.LikedVideoDao
import com.vidgrab.app.core.database.SubscriptionDao
import com.vidgrab.app.core.model.ChannelSub
import com.vidgrab.app.core.model.LikedVideo
import com.vidgrab.app.core.model.SavedVideo
import kotlinx.coroutines.flow.map

internal class PlaybackHistoryRepositoryImpl(private val dao: PlayHistoryDao) : PlaybackHistoryRepository {
    override val entries = dao.observe().map { list -> list.map { it.asModel() } }

    override suspend fun all() = dao.all().map { it.asModel() }

    override suspend fun save(key: String, title: String, positionMs: Long, durationMs: Long, opened: Boolean) {
        val old = dao.get(key)
        val now = System.currentTimeMillis()
        dao.upsert(
            PlayHistoryEntity(
                itemKey = key, title = title.ifBlank { old?.title.orEmpty() }, positionMs = positionMs,
                durationMs = if (durationMs > 0) durationMs else old?.durationMs ?: 0,
                openedAt = if (opened || old == null) now else old.openedAt,
            ),
        )
        if (old == null) dao.trim(PlaybackHistoryRepository.MAX_ENTRIES)
    }

    override suspend fun clear() = dao.clear()

    override suspend fun remove(keys: List<String>) = keys.chunked(400).forEach { dao.delete(it) }
}

internal class SavedVideosRepositoryImpl(private val dao: SavedVideoDao) : SavedVideosRepository {
    override val saved = dao.observe().map { list -> list.map { it.asModel() } }
    override fun isSaved(url: String) = dao.isSaved(url)
    override suspend fun save(video: SavedVideo) = dao.upsert(video.asEntity())
    override suspend fun remove(urls: List<String>) = dao.delete(urls)
}

internal class SubscriptionsRepositoryImpl(private val dao: SubscriptionDao) : SubscriptionsRepository {
    override val subscriptions = dao.observe().map { list -> list.map { it.asModel() } }
    override fun isSubscribed(channelUrl: String) = dao.isSubscribed(channelUrl)
    override suspend fun subscribe(sub: ChannelSub) = dao.upsert(sub.asEntity())
    override suspend fun unsubscribe(channelUrl: String) = dao.delete(listOf(channelUrl))
    override suspend fun importAll(subs: List<ChannelSub>): Int {
        val have = dao.urls().toHashSet()
        val fresh = subs.distinctBy { it.channelUrl }.filter { it.channelUrl !in have }
        // Channels already subscribed to are left alone; new ones are added in chunks (SQLite variable limits).
        fresh.chunked(200).forEach { dao.upsertAll(it.map { s -> s.asEntity() }) }
        return fresh.size
    }
}

internal class LikedVideosRepositoryImpl(private val dao: LikedVideoDao) : LikedVideosRepository {
    override val liked = dao.observe().map { list -> list.map { it.asModel() } }
    override fun isLiked(url: String) = dao.isLiked(url)
    override suspend fun like(video: LikedVideo) = dao.upsert(video.asEntity())
    override suspend fun unlike(urls: List<String>) = dao.delete(urls)
}
