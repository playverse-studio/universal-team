package io.github.playverse.team

import io.github.playverse.team.api.Teams
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import org.slf4j.Logger
import org.slf4j.LoggerFactory

internal object UniversalTeam : ModInitializer {

    const val MOD_ID = "universal_team"
    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    override fun onInitialize() {
        TeamConfig
        TeamSync.register()
        Teams.register()
        TeamChat.register()
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            TeamCommand.register(dispatcher)
            TeamChat.registerCommands(dispatcher)
        }
    }
}
