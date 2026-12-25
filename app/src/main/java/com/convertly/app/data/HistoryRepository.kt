package com.convertly.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(val id: String, val name: String, val from: String, val to: String,
                        val bytes: Long, val time: Long, val uri: String)

private val Context.historyStore by preferencesDataStore("history")

/** Newest first, at most 50 entries. Only metadata is stored, never file copies. */
class HistoryRepository(private val context: Context) {
    private val key = stringPreferencesKey("entries")
    val entries = context.historyStore.data.map { parse(it[key]) }

    private fun parse(json: String?): List<HistoryEntry> = runCatching {
        val a = JSONArray(json ?: "[]")
        List(a.length()) { i ->
            val o = a.getJSONObject(i)
            HistoryEntry(o.getString("id"), o.getString("name"), o.getString("from"), o.getString("to"),
                o.getLong("bytes"), o.getLong("time"), o.getString("uri"))
        }
    }.getOrDefault(emptyList())

    private suspend fun update(change: (List<HistoryEntry>) -> List<HistoryEntry>) {
        context.historyStore.edit { p ->
            p[key] = JSONArray(change(parse(p[key])).map {
                JSONObject().put("id", it.id).put("name", it.name).put("from", it.from).put("to", it.to)
                    .put("bytes", it.bytes).put("time", it.time).put("uri", it.uri)
            }).toString()
        }
    }

    suspend fun add(e: HistoryEntry) = update { (listOf(e) + it).take(50) }
    suspend fun remove(id: String) = update { list -> list.filter { it.id != id } }
    suspend fun clear() = update { emptyList() }
}
