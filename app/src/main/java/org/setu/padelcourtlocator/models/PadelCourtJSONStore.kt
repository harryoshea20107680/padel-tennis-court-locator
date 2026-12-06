package org.setu.padelcourtlocator.models

import android.content.Context
import com.google.gson.*
import com.google.gson.reflect.TypeToken
import org.setu.padelcourtlocator.helpers.*
import timber.log.Timber
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.lang.reflect.Type
import java.util.*

const val JSON_FILE = "padelCourts.json"
val gsonBuilder: Gson = GsonBuilder().setPrettyPrinting()
    .create()

val listType: Type = object : TypeToken<ArrayList<PadelCourt>>() {}.type

fun generateRandomId(): Long {
    return Random().nextLong()
}

class PadelCourtJSONStore(private val context: Context) : PadelCourtStore {

    var padelCourts = mutableListOf<PadelCourt>()

    init {
        if (exists(context, JSON_FILE)) {
            deserialize()
        }
    }

    @Synchronized
    override fun findAll(): MutableList<PadelCourt> {
        logAll()
        return padelCourts.toMutableList()
    }

    @Synchronized
    override fun findOne(id: Long): PadelCourt? {
        return padelCourts.find { it.id == id }
    }

    @Synchronized
    override fun create(court: PadelCourt): PadelCourt {
        court.validate()

        val newCourt = court.copy(id = generateRandomId())

        padelCourts.add(newCourt)
        serialize()

        return newCourt
    }

    @Synchronized
    override fun update(court: PadelCourt): Boolean {
        court.validate()

        val index = padelCourts.indexOfFirst {
            it.id == court.id
        }

        if (index == -1) {
            return false
        }

        padelCourts[index] = court
        serialize()

        return true
    }

    @Synchronized
    override fun delete(id: Long): Boolean {
        val deleted = padelCourts.removeAll {
            it.id == id
        }

        if (deleted) {
            serialize()
        }

        return deleted
    }

    // Write the complete replacement in the same directory, then atomically move it
    // over the original file. Never use the helper that swallows write exceptions.
    @Synchronized
    override fun replaceAll(courts: List<PadelCourt>) {
        val snapshot = courts.toMutableList()
        require(snapshot.map { it.id }.distinct().size == snapshot.size) {
            "Court IDs must be unique."
        }
        snapshot.forEach { it.validate() }
        val json = gsonBuilder.toJson(snapshot, listType)
        val target = context.getFileStreamPath(JSON_FILE)
        val temporary = File.createTempFile("padel-restore-", ".json", context.filesDir)
        try {
            temporary.outputStream().use { output ->
                output.write(json.toByteArray(Charsets.UTF_8))
                output.fd.sync()
            }
            Files.move(
                temporary.toPath(), target.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING
            )
            // Commit the in-memory state only after the file replacement succeeds.
            padelCourts = snapshot
        } finally {
            temporary.delete()
        }
    }

    private fun serialize() {
        val jsonString = gsonBuilder.toJson(padelCourts, listType)
        write(context, JSON_FILE, jsonString)
    }

    private fun deserialize() {
        val jsonString = read(context, JSON_FILE)

        if (jsonString.isBlank()) return

        try {
            val restored =
                gsonBuilder.fromJson<ArrayList<PadelCourt>>(
                    jsonString,
                    listType
                )

            padelCourts = restored?.toMutableList()
                ?: mutableListOf()

        } catch (e: JsonParseException) {
            Timber.e(e, "Cannot parse padel courts JSON")
        }
    }

    private fun logAll() {
        padelCourts.forEach { Timber.i("$it") }
    }
}