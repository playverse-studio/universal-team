package io.github.playverse.team.api

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import java.util.Collections
import java.util.UUID

/**
 * A group of players. Use [Teams] to look up, create and change teams.
 *
 * @property name the unique ID used in commands and saves
 * @property displayName the name shown to players
 */
class Team internal constructor(val name: String, val displayName: String, color: ChatFormatting) {

    private val membersByUuid = Object2ObjectLinkedOpenHashMap<UUID, Member>()
    private var leaderUuid: UUID? = null

    /** The team color. Change it with [Teams.setColor]. */
    var color: ChatFormatting = color
        internal set

    /** The text shown before member names in the tab list, or an empty string. Change it with [Teams.setSymbol]. */
    var symbol: String = ""
        internal set

    /** The team leader, or `null` if there is none. Change it with [Teams.setLeader]. */
    var leader: Member?
        get() = leaderUuid?.let(membersByUuid::get)
        internal set(value) {
            leaderUuid = value?.uuid
        }

    /** A read-only view of all members, including offline ones, in the order they joined. */
    val members: Collection<Member> = Collections.unmodifiableCollection(membersByUuid.values)

    /** Returns whether the player is a member of this team. */
    operator fun contains(player: UUID): Boolean = membersByUuid.containsKey(player)

    /** Returns the member with the given UUID, or `null` if the player is not in this team. */
    fun getMember(player: UUID): Member? = membersByUuid[player]

    /** Returns whether the player leads this team. */
    fun isLeader(player: UUID): Boolean = leaderUuid == player

    /** Returns the members who are currently online. */
    fun onlinePlayers(server: MinecraftServer): List<ServerPlayer> = members.mapNotNull { server.playerList.getPlayer(it.uuid) }

    /** Sends a system message to every online member. */
    fun broadcast(server: MinecraftServer, message: Component) {
        onlinePlayers(server).forEach { it.sendSystemMessage(message) }
    }

    /** Returns a new component with [displayName] in the team color. */
    fun coloredName(): MutableComponent = Component.literal(displayName).withStyle(color)

    /** Returns a new component with [displayName] in square brackets and the team color, for prefixing messages. */
    fun tag(): MutableComponent = Component.literal("[$displayName]").withStyle(color)

    internal fun add(member: Member) {
        membersByUuid[member.uuid] = member
    }

    internal fun remove(player: UUID) {
        membersByUuid.remove(player)
        if (isLeader(player)) leader = null
    }
}
