package io.github.playverse.team

import io.github.playverse.config.api.Config
import io.github.playverse.config.api.ConfigSide

internal object TeamConfig : Config(UniversalTeam.MOD_ID, ConfigSide.SERVER) {

    /** Whether global chat looks like team chat. If not, it is left to the game and other mods. */
    val formatsGlobalChat by toggle("chat.format", true)
    val globalTag by text("chat.global_tag", "[전체]", 32)
}
