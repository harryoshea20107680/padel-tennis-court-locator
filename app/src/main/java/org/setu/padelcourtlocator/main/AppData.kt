package org.setu.padelcourtlocator.main

import org.setu.padelcourtlocator.models.PadelCourtStore
import org.setu.padelcourtlocator.models.PadelCourtFirebaseStore

object AppData {
    lateinit var courts: PadelCourtStore
    lateinit var cloudStore: PadelCourtFirebaseStore
}
