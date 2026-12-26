package io.github.playverse.team

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType
import io.github.playverse.team.api.Team
import io.github.playverse.team.api.Teams
import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands.argument
import net.minecraft.commands.Commands.literal
import net.minecraft.commands.SharedSuggestionProvider
import net.minecraft.commands.arguments.ColorArgument
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.network.chat.Component
import java.util.UUID

private typealias Context = CommandContext<CommandSourceStack>

internal object TeamCommand {

    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        val root = dispatcher.register(
            literal("teams")
                .then(literal("list").executes(::list))
                .then(literal("info").then(teamArgument().executes(::info)))
                .then(literal("join").then(teamArgument().executes(::join)))
                .then(literal("leave").executes(::leave))
                .then(literal("promote").then(argument("player", EntityArgument.player()).executes(::promote)))
                .then(
                    admin("create").then(
                        argument("id", StringArgumentType.word()).then(
                            argument("color", ColorArgument.color()).then(
                                argument("name", StringArgumentType.greedyString()).executes(::create)
                            )
                        )
                    )
                )
                .then(admin("delete").then(teamArgument().executes(::delete)))
                .then(admin("add").then(teamArgument().then(argument("players", EntityArgument.players()).executes(::add))))
                .then(admin("remove").then(argument("players", EntityArgument.players()).executes(::remove)))
                .then(admin("leader").then(teamArgument().then(argument("player", EntityArgument.player()).executes(::leader))))
                .then(admin("color").then(teamArgument().then(argument("color", ColorArgument.color()).executes(::color))))
                .then(
                    admin("symbol").then(
                        teamArgument()
                            .executes { symbol(it, "") }
                            .then(argument("symbol", StringArgumentType.greedyString()).executes {
                                symbol(it, StringArgumentType.getString(it, "symbol"))
                            })
                    )
                )
                .then(
                    admin("tab")
                        .then(literal("on").executes { tab(it, true) })
                        .then(literal("off").executes { tab(it, false) })
                )
        )
        dispatcher.register(literal("팀").redirect(root))
    }

    private fun list(context: Context): Int {
        val teams = Teams.all
        if (teams.isEmpty()) {
            context.reply("생성된 팀이 없습니다.")
            return 0
        }
        context.reply(Component.literal("===== 팀 목록 =====").withStyle(ChatFormatting.GOLD))
        for (team in teams) {
            context.reply(team.coloredName().append(" (${team.name}) - ${team.members.size}명"))
        }
        return teams.size
    }

    private fun info(context: Context): Int {
        val team = context.team()
        context.reply(Component.literal("===== 팀 정보 =====").withStyle(ChatFormatting.GOLD))
        context.reply(Component.literal("이름: ").append(team.coloredName()).append(" (${team.name})"))
        context.reply("심볼: ${team.symbol.ifEmpty { "없음" }}")
        context.reply("팀장: ${team.leader?.displayName ?: "없음"}")
        context.reply("팀원 (${team.members.size}명): ${team.members.joinToString { it.displayName }.ifEmpty { "없음" }}")
        return 1
    }

    private fun join(context: Context): Int {
        val player = context.source.playerOrException
        val team = context.team()
        if (player.uuid in team) fail("이미 이 팀에 소속되어 있습니다.")
        requireNotLeader(player.uuid)
        Teams.join(team, player)
        context.reply(team.tag().append(" 팀에 가입했습니다."))
        return 1
    }

    private fun leave(context: Context): Int {
        val player = context.source.playerOrException
        if (Teams.of(player) == null) fail("소속된 팀이 없습니다.")
        requireNotLeader(player.uuid)
        Teams.leave(player.uuid)
        context.reply("팀에서 탈퇴했습니다.")
        return 1
    }

    private fun promote(context: Context): Int {
        val player = context.source.playerOrException
        val target = EntityArgument.getPlayer(context, "player")
        val team = Teams.of(player) ?: fail("소속된 팀이 없습니다.")
        if (!team.isLeader(player.uuid)) fail("팀장만 권한을 넘길 수 있습니다.")
        if (target.uuid == player.uuid) fail("이미 팀장입니다.")
        if (!Teams.setLeader(team, target.uuid)) fail("같은 팀의 팀원에게만 넘길 수 있습니다.")
        announceLeader(context, team)
        return 1
    }

    private fun create(context: Context): Int {
        val id = StringArgumentType.getString(context, "id").lowercase()
        val name = StringArgumentType.getString(context, "name").trim()
        if (!Teams.isValidName(id)) fail("팀 ID는 영문, 숫자, _ . + - 로 16자까지 쓸 수 있습니다.")
        if (name.isEmpty() || name.length > Teams.MAX_DISPLAY_NAME_LENGTH) fail("팀 이름은 1~${Teams.MAX_DISPLAY_NAME_LENGTH}자여야 합니다.")
        val team = Teams.create(id, name, context.color()) ?: fail("이미 있는 팀 ID입니다: $id")
        context.reply(team.tag().append(" 팀을 만들었습니다."), true)
        return 1
    }

    private fun delete(context: Context): Int {
        val team = context.team()
        team.broadcast(context.source.server, team.tag().append(" 팀이 해체되었습니다."))
        Teams.delete(team)
        context.reply(team.tag().append(" 팀을 삭제했습니다."), true)
        return 1
    }

    private fun add(context: Context): Int {
        val team = context.team()
        val players = EntityArgument.getPlayers(context, "players").filter { it.uuid !in team }
        if (players.isEmpty()) fail("모두 이미 이 팀에 소속되어 있습니다.")
        for (player in players) {
            Teams.join(team, player)
            player.sendSystemMessage(team.tag().append(" 팀에 배정되었습니다."))
        }
        context.reply(team.tag().append(" 팀에 ${players.size}명을 추가했습니다."), true)
        return players.size
    }

    private fun remove(context: Context): Int {
        val players = EntityArgument.getPlayers(context, "players").filter { Teams.of(it.uuid) != null }
        if (players.isEmpty()) fail("팀에 소속된 플레이어가 없습니다.")
        for (player in players) {
            Teams.leave(player.uuid)
            player.sendSystemMessage(Component.literal("팀에서 제외되었습니다."))
        }
        context.reply("${players.size}명을 팀에서 제외했습니다.", true)
        return players.size
    }

    private fun leader(context: Context): Int {
        val team = context.team()
        val target = EntityArgument.getPlayer(context, "player")
        if (!Teams.setLeader(team, target.uuid)) fail("이 팀의 팀원만 팀장이 될 수 있습니다.")
        announceLeader(context, team)
        return 1
    }

    private fun color(context: Context): Int {
        val team = context.team()
        Teams.setColor(team, context.color())
        context.reply(team.tag().append(" 팀의 색상을 변경했습니다."), true)
        return 1
    }

    private fun symbol(context: Context, symbol: String): Int {
        val team = context.team()
        if (symbol.length > Teams.MAX_SYMBOL_LENGTH) fail("심볼은 ${Teams.MAX_SYMBOL_LENGTH}자까지 쓸 수 있습니다.")
        Teams.setSymbol(team, symbol)
        context.reply(
            team.tag().append(if (symbol.isEmpty()) " 팀의 심볼을 제거했습니다." else " 팀의 심볼: $symbol"),
            true
        )
        return 1
    }

    private fun tab(context: Context, enabled: Boolean): Int {
        Teams.isTabEnabled = enabled
        context.reply("TAB 팀 심볼 표시를 ${if (enabled) "켰습니다" else "껐습니다"}.", true)
        return 1
    }

    private fun requireNotLeader(uuid: UUID) {
        if (Teams.of(uuid)?.isLeader(uuid) == true) {
            fail("팀장은 먼저 /teams promote 로 권한을 넘겨야 합니다.")
        }
    }

    private fun announceLeader(context: Context, team: Team) {
        val message = team.tag().append(" 팀의 팀장: ${team.leader?.displayName}")
        team.broadcast(context.source.server, message)
        val source = context.source.player
        if (source == null || source.uuid !in team) context.reply(message)
    }

    private fun admin(name: String): LiteralArgumentBuilder<CommandSourceStack> =
        literal(name).requires { it.hasPermission(2) }

    private fun teamArgument(): RequiredArgumentBuilder<CommandSourceStack, String> =
        argument("team", StringArgumentType.word()).suggests { _, builder ->
            SharedSuggestionProvider.suggest(Teams.all.map { it.name }, builder)
        }

    private fun Context.team(): Team {
        val name = StringArgumentType.getString(this, "team").lowercase()
        return Teams.get(name) ?: fail("존재하지 않는 팀입니다: $name")
    }

    private fun Context.color(): ChatFormatting {
        val color = ColorArgument.getColor(this, "color")
        return if (color.isColor) color else fail("올바른 색상을 입력해주세요.")
    }

    private fun Context.reply(message: String, notifyAdmins: Boolean = false) = reply(Component.literal(message), notifyAdmins)

    private fun Context.reply(message: Component, notifyAdmins: Boolean = false) = source.sendSuccess({ message }, notifyAdmins)

    private fun fail(message: String): Nothing = throw SimpleCommandExceptionType(Component.literal(message)).create()
}
