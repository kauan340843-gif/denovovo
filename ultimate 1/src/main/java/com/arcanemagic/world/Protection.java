package com.arcanemagic.world;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class Protection {
    public static final TagKey<Block> INDESTRUCTIBLE = TagKey.create(Registries.BLOCK, ArcaneMagic.id("indestructible"));

    private Protection() {}

    public static boolean canDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        if (state.getDestroySpeed(level, pos) < 0 || state.is(INDESTRUCTIBLE)) return false;
        if (ServerConfig.PROTECT_BLOCK_ENTITIES.get() && state.hasBlockEntity()) return false;
        if (ServerConfig.BLACKLIST.get().contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())) return false;
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return false; // modo aventura, proteção de spawn, borda
        if (!state.canEntityDestroy(level, pos, player)) return false;
        // Mods de proteção de terreno cancelam este evento; cancelado = bloco intocado.
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos.immutable(), state, player);
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }
}
