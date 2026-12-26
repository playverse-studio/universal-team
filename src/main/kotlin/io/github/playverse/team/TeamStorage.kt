package io.github.playverse.team

import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

internal class TeamStorage(server: MinecraftServer) {

    class Data(
        val tabEnabled: Boolean = false,
        val teams: MutableMap<String, SavedTeam> = linkedMapOf(),
        val playerTeams: MutableMap<UUID, String> = linkedMapOf(),
        val playerNames: MutableMap<UUID, String> = linkedMapOf()
    )

    class SavedTeam(
        val displayName: String = "",
        val color: String = "white",
        val leader: UUID? = null,
        val symbol: String? = null
    )

    private val root: Path = server.getWorldPath(LevelResource.ROOT)
    private val file: Path = root.resolve(UniversalTeam.MOD_ID).resolve("teams.json")

    private var writable = true

    fun load(): Data {
        val candidates = listOf(file, root.resolve("playverse-cobblemon-sports-day/teams.json"), root.resolve("universal_nickname/teams.json"))
        val source = candidates.firstOrNull { it.exists() } ?: return Data()
        return try {
            GSON.fromJson(source.readText(), Data::class.java) ?: Data()
        } catch (e: IOException) {
            failed(source, e)
        } catch (e: JsonParseException) {
            failed(source, e)
        }
    }

    private fun failed(source: Path, e: Exception): Data {
        writable = false
        UniversalTeam.LOGGER.error("Failed to load {}. Team changes will not be saved until it is fixed.", source, e)
        return Data()
    }

    fun save(data: Data) {
        if (!writable) return
        try {
            file.parent.createDirectories()
            val temp = file.resolveSibling("teams.json.tmp")
            temp.writeText(GSON.toJson(data))
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            UniversalTeam.LOGGER.error("Failed to save {}", file, e)
        }
    }

    private companion object {
        val GSON = GsonBuilder().setPrettyPrinting().create()
    }
}
