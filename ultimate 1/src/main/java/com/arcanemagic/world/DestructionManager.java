package com.arcanemagic.world;

import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.core.AreaPlan;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class DestructionManager {
    private static final List<DestructionJob> JOBS = new ArrayList<>();

    private DestructionManager() {}

    public static void start(ServerLevel level, ServerPlayer caster, BlockPos center, boolean wholeChunk, int radius, int depth) {
        if (!ServerConfig.DESTRUCTION.get() || (ServerConfig.REQUIRE_OP.get() && !caster.hasPermissions(2))) return;
        ChunkPos chunk = new ChunkPos(center);
        boolean duplicate = JOBS.stream().anyMatch(j -> j.dimension == level.dimension() && j.chunk.equals(chunk));
        if (duplicate || JOBS.size() >= ServerConfig.MAX_JOBS.get()) {
            caster.displayClientMessage(Component.translatable("message.arcanemagic.destruction_busy"), true);
            return;
        }
        JOBS.add(new DestructionJob(level, caster, center,
                AreaPlan.build(center.getX(), center.getZ(), wholeChunk, ServerConfig.CHUNK_DEPTH.get(), radius, depth)));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        for (Iterator<DestructionJob> it = JOBS.iterator(); it.hasNext(); ) {
            DestructionJob job = it.next();
            ServerLevel level = event.getServer().getLevel(job.dimension);
            if (level == null || job.tick(level)) it.remove();
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) { JOBS.clear(); }
}
