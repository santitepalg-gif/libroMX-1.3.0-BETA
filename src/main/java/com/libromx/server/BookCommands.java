package com.libromx.server;

import com.libromx.data.BookData;
import com.libromx.data.Entry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /libromx ... (nivel de operador 2). Todo tambien se puede hacer desde la interfaz del libro. */
public final class BookCommands {
    private BookCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("libromx").requires(src -> src.hasPermission(2))
            .then(Commands.literal("aviso")
                .then(Commands.argument("texto", StringArgumentType.greedyString()).executes(c -> {
                    Entry e = new Entry();
                    e.title = StringArgumentType.getString(c, "texto");
                    return Actions.add(c.getSource().getServer(), BookData.NOTICES, e) ? 1 : 0;
                })))
            .then(Commands.literal("craft")
                .then(Commands.argument("item", ResourceLocationArgument.id()).executes(c -> {
                    String err = Actions.addCraft(c.getSource().getServer(), ResourceLocationArgument.getId(c, "item").toString());
                    if (err != null) {
                        c.getSource().sendFailure(Component.literal(err));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("Receta agregada al libro."), true);
                    return 1;
                })))
            // Cambios de dificultad: SOLO TEXTO. No cambian la dificultad real.
            .then(Commands.literal("dificultad")
                .then(Commands.literal("nueva")
                    .then(Commands.argument("base", StringArgumentType.word())
                        .then(Commands.argument("titulo", StringArgumentType.greedyString()).executes(c -> {
                            Entry e = new Entry();
                            e.base = StringArgumentType.getString(c, "base");
                            e.title = StringArgumentType.getString(c, "titulo");
                            return Actions.add(c.getSource().getServer(), BookData.DIFFICULTY, e) ? 1 : 0;
                        }))))
                .then(Commands.literal("aplicar")
                    .then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(c ->
                        Actions.applyDifficulty(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "n") - 1) ? 1 : 0))))
            .then(Commands.literal("quitar")
                .then(Commands.argument("libro", StringArgumentType.word())
                    .then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(c -> {
                        String b = StringArgumentType.getString(c, "libro");
                        int n = IntegerArgumentType.getInteger(c, "n") - 1;
                        switch (b) {
                            case "crafteos":
                                return Actions.remove(c.getSource().getServer(), BookData.CRAFTS, n) ? 1 : 0;
                            case "avisos":
                                return Actions.remove(c.getSource().getServer(), BookData.NOTICES, n) ? 1 : 0;
                            case "dificultades":
                                return Actions.remove(c.getSource().getServer(), BookData.DIFFICULTY, n) ? 1 : 0;
                            default:
                                c.getSource().sendFailure(Component.literal("Libro: crafteos, avisos o dificultades."));
                                return 0;
                        }
                    }))))
            .then(Commands.literal("mision")
                .then(Commands.literal("reiniciar")
                    .then(Commands.argument("jugadores", EntityArgument.players()).executes(c -> {
                        int n = 0;
                        for (ServerPlayer p : EntityArgument.getPlayers(c, "jugadores")) {
                            QuestLogic.reset(p);
                            n++;
                        }
                        final int count = n;
                        c.getSource().sendSuccess(() -> Component.literal("Progreso de misiones reiniciado para " + count + " jugador(es)."), true);
                        return n;
                    })))
                .then(Commands.literal("completar")
                    .then(Commands.argument("jugador", EntityArgument.player())
                        .then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "jugador");
                            boolean ok = QuestLogic.forceComplete(p, StringArgumentType.getString(c, "id"));
                            if (!ok) c.getSource().sendFailure(Component.literal("No existe esa misión (usa el id que aparece en libromx.json)."));
                            return ok ? 1 : 0;
                        }))))));
    }
}
