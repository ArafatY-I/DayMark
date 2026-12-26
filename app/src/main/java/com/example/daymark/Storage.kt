package com.example.daymark

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class AppData(
    val tasks: List<Task>,
    val notes: Map<LocalDate, String>,
    val trackers: List<Tracker>,
    val entries: List<TrackerEntry>,
    val sessions: List<TimeSession>,
    val swAccumulated: Long,
    val swStartMillis: Long,
    val swName: String,
    val swTrackerId: Long?,
    val nextId: Long
)

private fun emptyData() = AppData(
    emptyList(), emptyMap(), emptyList(), emptyList(), emptyList(),
    0L, 0L, "", null, 1L
)

private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    (0 until length()).map { transform(getJSONObject(it)) }

/** Saves and loads everything as one JSON text inside the app's private storage. */
class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("daymark_data", Context.MODE_PRIVATE)

    fun load(): AppData {
        val text = prefs.getString(KEY, null) ?: return emptyData()
        return try {
            parse(JSONObject(text))
        } catch (e: Exception) {
            // Keep a copy of unreadable data instead of silently losing it.
            prefs.edit().putString(KEY_BACKUP, text).apply()
            emptyData()
        }
    }

    fun save(data: AppData) {
        prefs.edit().putString(KEY, toJson(data).toString()).apply()
    }

    fun loadProfile(): Profile {
        val age = prefs.getInt("profile_age", -1)
        return Profile(
            name = prefs.getString("profile_name", "") ?: "",
            age = if (age > 0) age else null,
            photoPath = prefs.getString("profile_photo", null)
        )
    }

    fun saveProfile(profile: Profile) {
        val editor = prefs.edit()
        editor.putString("profile_name", profile.name)
        editor.putInt("profile_age", profile.age ?: -1)
        if (profile.photoPath == null) {
            editor.remove("profile_photo")
        } else {
            editor.putString("profile_photo", profile.photoPath)
        }
        editor.apply()
    }

    companion object {
        private const val KEY = "data"
        private const val KEY_BACKUP = "data_corrupt_backup"

        fun serializeAppDataString(d: AppData): String = toJson(d).toString()

        fun parseAppDataString(json: String): AppData = parse(JSONObject(json))

        fun serializeFocusHistoryString(history: List<FocusSession>): String {
            val arr = JSONArray()
            history.forEach { s ->
                arr.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("name", s.name)
                        .put("date", s.date.toString())
                        .put("minutes", s.minutes)
                        .put("endMillis", s.endMillis)
                )
            }
            return arr.toString()
        }

        fun parseFocusHistoryString(json: String): List<FocusSession> {
            val arr = JSONArray(json)
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                FocusSession(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    date = LocalDate.parse(o.getString("date")),
                    minutes = o.getInt("minutes"),
                    endMillis = o.getLong("endMillis")
                )
            }
        }

        fun toJson(d: AppData): JSONObject {
            val root = JSONObject()
            root.put("version", 1)
            root.put("nextId", d.nextId)

            val tasks = JSONArray()
            d.tasks.forEach { t ->
                tasks.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("date", t.date.toString())
                        .put("title", t.title)
                        .put("done", t.done)
                )
            }
            root.put("tasks", tasks)

            val notes = JSONObject()
            d.notes.forEach { (date, text) -> notes.put(date.toString(), text) }
            root.put("notes", notes)

            val trackers = JSONArray()
            d.trackers.forEach { t ->
                trackers.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("name", t.name)
                        .put("kind", t.kind.name)
                        .put("unit", t.unit)
                        .put("target", t.target ?: JSONObject.NULL)
                        .put("colorIndex", t.colorIndex)
                        .put("archived", t.archived)
                )
            }
            root.put("trackers", trackers)

            val entries = JSONArray()
            d.entries.forEach { e ->
                entries.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("trackerId", e.trackerId)
                        .put("date", e.date.toString())
                        .put("value", e.value)
                        .put("note", e.note)
                )
            }
            root.put("entries", entries)

            val sessions = JSONArray()
            d.sessions.forEach { s ->
                sessions.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("name", s.name)
                        .put("trackerId", s.trackerId ?: JSONObject.NULL)
                        .put("date", s.date.toString())
                        .put("endMillis", s.endMillis)
                        .put("durationMillis", s.durationMillis)
                        .put("entryId", s.entryId ?: JSONObject.NULL)
                )
            }
            root.put("sessions", sessions)

            root.put("swAccumulated", d.swAccumulated)
            root.put("swStartMillis", d.swStartMillis)
            root.put("swName", d.swName)
            root.put("swTrackerId", d.swTrackerId ?: JSONObject.NULL)
            return root
        }

        fun parse(o: JSONObject): AppData {
            val tasks = (o.optJSONArray("tasks") ?: JSONArray()).mapObjects {
                Task(
                    it.getLong("id"),
                    LocalDate.parse(it.getString("date")),
                    it.getString("title"),
                    it.getBoolean("done")
                )
            }

            val notesObj = o.optJSONObject("notes") ?: JSONObject()
            val notes = notesObj.keys().asSequence()
                .associate { LocalDate.parse(it) to notesObj.getString(it) }

            val trackers = (o.optJSONArray("trackers") ?: JSONArray()).mapObjects {
                Tracker(
                    id = it.getLong("id"),
                    name = it.getString("name"),
                    kind = TrackerKind.valueOf(it.getString("kind")),
                    unit = it.getString("unit"),
                    target = if (it.isNull("target")) null else it.getDouble("target"),
                    colorIndex = it.getInt("colorIndex"),
                    archived = it.getBoolean("archived")
                )
            }

            val entries = (o.optJSONArray("entries") ?: JSONArray()).mapObjects {
                TrackerEntry(
                    id = it.getLong("id"),
                    trackerId = it.getLong("trackerId"),
                    date = LocalDate.parse(it.getString("date")),
                    value = it.getDouble("value"),
                    note = it.optString("note", "")
                )
            }

            val sessions = (o.optJSONArray("sessions") ?: JSONArray()).mapObjects {
                TimeSession(
                    id = it.getLong("id"),
                    name = it.getString("name"),
                    trackerId = if (it.isNull("trackerId")) null else it.getLong("trackerId"),
                    date = LocalDate.parse(it.getString("date")),
                    endMillis = it.getLong("endMillis"),
                    durationMillis = it.getLong("durationMillis"),
                    entryId = if (it.isNull("entryId")) null else it.getLong("entryId")
                )
            }

            return AppData(
                tasks = tasks,
                notes = notes,
                trackers = trackers,
                entries = entries,
                sessions = sessions,
                swAccumulated = o.optLong("swAccumulated", 0L),
                swStartMillis = o.optLong("swStartMillis", 0L),
                swName = o.optString("swName", ""),
                swTrackerId = if (o.isNull("swTrackerId")) null else o.getLong("swTrackerId"),
                nextId = o.optLong("nextId", 1L)
            )
        }
    }
}
