package io.github.playverse.team.client

import io.github.playverse.config.api.Config
import io.github.playverse.config.api.ConfigSide
import io.github.playverse.team.TeamSyncPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.network.chat.Component
import java.util.UUID

internal object TeamClientConfig : Config("universal_team", ConfigSide.CLIENT) {

    val showsSymbols by toggle("tab.symbols", true)
}

internal object ClientTeams : ClientModInitializer {

    private var tabEnabled = false
    private var teams: Map<UUID, TeamSyncPayload.Entry> = emptyMap()

    override fun onInitializeClient() {
        TeamClientConfig
        ClientPlayNetworking.registerGlobalReceiver(TeamSyncPayload.TYPE) { payload, _ ->
            tabEnabled = payload.tabEnabled
            teams = payload.entries.associateBy { it.player }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                tabEnabled = false
                teams = emptyMap()
            }
        }
    }

    @JvmStatic
    fun tabPrefix(player: UUID): Component? {
        val team = teams[player]?.takeIf { tabEnabled && TeamClientConfig.showsSymbols && it.symbol.isNotEmpty() } ?: return null
        return Component.literal("${team.symbol} ").withStyle(team.color)
    }
}
