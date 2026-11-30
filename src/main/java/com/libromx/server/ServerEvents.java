package com.libromx.server;

import com.libromx.data.BookData;
import com.libromx.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = "libromx")
public class ServerEvents {
    @SubscribeEvent
    public static void onStarting(ServerStartingEvent e) {
        BookData.load(e.getServer());
        ProgressStore.load(e.getServer());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        BookData.save(e.getServer());
        ProgressStore.save(e.getServer());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        BookCommands.register(e.getDispatcher());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            QuestLogic.scanObtain(sp);
            Net.sync(sp, false);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide()) return;
        if (e.getSource().getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer)) {
            QuestLogic.onKill(sp, e.getEntity());
        }
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer)) {
            QuestLogic.onCraft(sp, e.getCrafting());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) QuestLogic.tick(server);
    }
}
