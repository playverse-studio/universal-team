package io.github.playverse.team.api

import io.github.playverse.team.TeamStorage
import io.github.playverse.team.TeamSync
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.minecraft.ChatFormatting
import net.minecraft.server.MinecraftServer
import net.minecraft.world.entity.player.Player
import java.util.Collections
import java.util.UUID

/**
 * Looks up, creates and changes [teams][Team].
 *
 * Changes are saved with the world and synced to every connected client. A player can be in one team at a time.
 * All members must be used on the server thread, and changes require a running server.
 */
object Teams {

    /** The maximum length of a team's symbol. */
    const val MAX_SYMBOL_LENGTH = 8

    /** The maximum length of a team's display name. */
    const val MAX_DISPLAY_NAME_LENGTH = 32

    private val NAME_PATTERN = Regex("[a-z0-9_.+-]{1,16}")

    private val teamsByName = Object2ObjectLinkedOpenHashMap<String, Team>()
    private val teamsByPlayer = Object2ObjectOpenHashMap<UUID, Team>()

    private var server: MinecraftServer? = null
    private var storage: TeamStorage? = null
    private var tabEnabled = false

    /** A read-only view of all teams, in the order they were created. */
    @JvmStatic
    val all: Collection<Team> = Collections.unmodifiableCollection(teamsByName.values)

    /** Whether team symbols are shown in the tab list. */
    @JvmStatic
    var isTabEnabled: Boolean
        get() = tabEnabled
        set(value) {
            requireServer()
            tabEnabled = value
            changed()
        }

    /** Returns the team with the given name, or `null` if there is none. */
    @JvmStatic
    fun get(name: String): Team? = teamsByName[name]

    /** Returns the team the player is in, or `null` if there is none. */
    @JvmStatic
    fun of(player: UUID): Team? = teamsByPlayer[player]

    /** Returns the team the player is in, or `null` if there is none. */
    @JvmStatic
    fun of(player: Player): Team? = of(player.uuid)

    /** Returns whether [name] can be used as a team name: 1 to 16 of `a-z`, `0-9`, `_`, `.`, `+` and `-`. */
    @JvmStatic
    fun isValidName(name: String): Boolean = NAME_PATTERN.matches(name)

    /**
     * Creates an empty team.
     *
     * @return the new team, or `null` if the name is taken
     * @throws IllegalArgumentException if the name is not [valid][isValidName], [displayName] is blank or longer than
     * [MAX_DISPLAY_NAME_LENGTH], or [color] is not a color
     */
    @JvmStatic
    fun create(name: String, displayName: String, color: ChatFormatting): Team? {
        requireServer()
        require(isValidName(name)) { "Invalid team name: $name" }
        require(displayName.isNotBlank() && displayName.length <= MAX_DISPLAY_NAME_LENGTH) { "Invalid display name: $displayName" }
        requireColor(color)
        if (name in teamsByName) return null
        val team = Team(name, displayName, color)
        teamsByName[name] = team
        changed()
        return team
    }

    /** Deletes a team. Its members are left without a team. */
    @JvmStatic
    fun delete(team: Team) {
        requireServer()
        teamsByName.remove(team.name)
        team.members.forEach { teamsByPlayer.remove(it.uuid) }
        changed()
        TeamEvents.DELETED.invoker().onDeleted(team)
    }

    /** Adds a player to a team, moving them out of their current one. */
    @JvmStatic
    fun join(team: Team, player: Player) = join(team, player.uuid, player.gameProfile.name)

    /** Adds a player who may be offline to a team, moving them out of their current one. */
    @JvmStatic
    fun join(team: Team, player: UUID, accountName: String) {
        requireServer()
        if (player in team) return
        teamsByPlayer[player]?.remove(player)
        team.add(Member(player, accountName))
        teamsByPlayer[player] = team
        changed()
    }

    /** Removes a player from their team. If they were the leader, the team is left without one. */
    @JvmStatic
    fun leave(player: UUID) {
        requireServer()
        val team = teamsByPlayer.remove(player) ?: return
        team.remove(player)
        changed()
    }

    /**
     * Makes a member the leader of their team.
     *
     * @return `false` if the player is not in the team
     */
    @JvmStatic
    fun setLeader(team: Team, player: UUID): Boolean {
        requireServer()
        team.leader = team.getMember(player) ?: return false
        changed()
        return true
    }

    /**
     * Changes a team's color.
     *
     * @throws IllegalArgumentException if [color] is not a color
     */
    @JvmStatic
    fun setColor(team: Team, color: ChatFormatting) {
        requireServer()
        requireColor(color)
        team.color = color
        changed()
    }

    /**
     * Changes the text shown before member names in the tab list. An empty string removes it.
     *
     * @throws IllegalArgumentException if [symbol] is longer than [MAX_SYMBOL_LENGTH]
     */
    @JvmStatic
    fun setSymbol(team: Team, symbol: String) {
        requireServer()
        require(symbol.length <= MAX_SYMBOL_LENGTH) { "Symbol is too long: $symbol" }
        team.symbol = symbol
        changed()
    }

    internal fun register() {
        ServerLifecycleEvents.SERVER_STARTING.register { load(it) }
        ServerLifecycleEvents.SERVER_STOPPED.register {
            server = null
            storage = null
            teamsByName.clear()
            teamsByPlayer.clear()
            tabEnabled = false
        }
        ServerPlayConnectionEvents.JOIN.register { handler, _, server ->
            val profile = handler.player.gameProfile
            val team = of(profile.id)
            if (team != null && team.getMember(profile.id)?.accountName != profile.name) {
                team.add(Member(profile.id, profile.name))
                save()
            }
            server.execute { TeamSync.broadcast(server) }
        }
    }

    private fun load(server: MinecraftServer) {
        teamsByName.clear()
        teamsByPlayer.clear()

        val storage = TeamStorage(server)
        val data = storage.load()
        for ((name, saved) in data.teams) {
            val color = ChatFormatting.getByName(saved.color)?.takeIf { it.isColor } ?: ChatFormatting.WHITE
            teamsByName[name] = Team(name, saved.displayName, color).apply { symbol = saved.symbol.orEmpty() }
        }
        for ((player, teamName) in data.playerTeams) {
            val team = teamsByName[teamName] ?: continue
            team.add(Member(player, data.playerNames[player] ?: player.toString()))
            teamsByPlayer[player] = team
        }
        for ((name, saved) in data.teams) {
            val team = teamsByName.getValue(name)
            team.leader = saved.leader?.let(team::getMember)
        }

        this.server = server
        this.storage = storage
        tabEnabled = data.tabEnabled
    }

    private fun changed() {
        save()
        TeamSync.broadcast(requireServer())
    }

    private fun save() {
        val data = TeamStorage.Data(isTabEnabled)
        for (team in all) {
            data.teams[team.name] = TeamStorage.SavedTeam(team.displayName, team.color.getName(), team.leader?.uuid, team.symbol)
            for (member in team.members) {
                data.playerTeams[member.uuid] = team.name
                data.playerNames[member.uuid] = member.accountName
            }
        }
        storage?.save(data)
    }

    private fun requireServer(): MinecraftServer = checkNotNull(server) { "Teams can only be changed while a server is running" }

    private fun requireColor(color: ChatFormatting) = require(color.isColor) { "Not a color: ${color.getName()}" }
}
