package org.setu.padelcourtlocator.models

class PadelCourtMemStore : PadelCourtStore {

    private val courts = mutableListOf<PadelCourt>()
    private var nextId = 1L

    override fun findAll(): List<PadelCourt> {
        return courts.toList()
    }

    override fun findOne(id: Long): PadelCourt? {
        return courts.find { it.id == id }
    }

    override fun create(court: PadelCourt): PadelCourt {
        court.validate()

        // Restored records may already use sequential IDs.
        while (courts.any { it.id == nextId }) nextId++
        val newCourt = court.copy(id = nextId++)
        courts.add(newCourt)
        return newCourt
    }

    override fun update(court: PadelCourt): Boolean {
        court.validate()

        val index = courts.indexOfFirst {
            it.id == court.id
        }

        if (index == -1) {
            return false
        }

        courts[index] = court
        return true
    }

    override fun replaceAll(courts: List<PadelCourt>) {
        val snapshot = courts.toList()
        require(snapshot.map { it.id }.distinct().size == snapshot.size) {
            "Court IDs must be unique."
        }
        snapshot.forEach { it.validate() }
        this.courts.clear()
        this.courts.addAll(snapshot)
        nextId = 1L
    }

    override fun delete(id: Long): Boolean {
        return courts.removeAll { it.id == id }
    }
}
