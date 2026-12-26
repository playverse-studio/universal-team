package io.github.playverse.team.api

import io.github.playverse.nickname.api.Nicknames
import java.util.UUID

/**
 * A player who belongs to a [Team]. Members stay in their team while offline.
 *
 * @property uuid the player's UUID
 * @property accountName the account name the player last joined with
 */
class Member internal constructor(val uuid: UUID, val accountName: String) {

    /** The player's nickname, or [accountName] if none is set. */
    val displayName: String
        get() = Nicknames.nameOf(uuid, accountName)
}
