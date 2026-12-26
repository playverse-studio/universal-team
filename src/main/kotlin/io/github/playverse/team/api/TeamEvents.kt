package io.github.playverse.team.api

import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.EventFactory

/** Events fired on the server thread when teams change. */
object TeamEvents {

    /** Fired after a team is deleted. [Team.members] still holds its former members. */
    @JvmField
    val DELETED: Event<Deleted> = EventFactory.createArrayBacked(Deleted::class.java) { listeners ->
        Deleted { team -> listeners.forEach { it.onDeleted(team) } }
    }

    /** Listener for [DELETED]. */
    fun interface Deleted {
        /** Called with the deleted team. */
        fun onDeleted(team: Team)
    }
}
