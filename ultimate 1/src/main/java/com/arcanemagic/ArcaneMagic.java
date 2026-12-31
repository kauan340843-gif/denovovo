package com.arcanemagic;

import com.arcanemagic.config.ClientConfig;
import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.mana.ManaService;
import com.arcanemagic.net.Network;
import com.arcanemagic.registry.ModContent;
import com.arcanemagic.spell.CastManager;
import com.arcanemagic.world.DestructionManager;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ArcaneMagic.MODID)
public final class ArcaneMagic {
    public static final String MODID = "arcanemagic";

    public ArcaneMagic(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        modBus.addListener(Network::register);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(ManaService::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ManaService::onLogin);
        NeoForge.EVENT_BUS.addListener(ManaService::onRespawn);
        NeoForge.EVENT_BUS.addListener(ManaService::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(CastManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(DestructionManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(CastManager::onServerStopping);
        NeoForge.EVENT_BUS.addListener(DestructionManager::onServerStopping);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
