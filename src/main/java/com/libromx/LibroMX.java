package com.libromx;

import com.libromx.net.Net;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(LibroMX.MODID)
public class LibroMX {
    public static final String MODID = "libromx";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LibroMX() {
        Net.init();
        // Opciones personales del jugador (toasts, sonidos). En un servidor dedicado simplemente no se usa.
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, com.libromx.client.ClientConfig.SPEC);
    }
}
