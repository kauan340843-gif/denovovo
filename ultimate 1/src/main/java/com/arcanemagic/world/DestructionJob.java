package com.arcanemagic.world;

import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.core.AreaPlan;
import com.arcanemagic.net.Network;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Destruição real em etapas: cada tick respeita um orçamento de blocos removidos e examinados. */
public final class DestructionJob {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    final ResourceKey<Level> dimension;
    final ChunkPos chunk;
    private final UUID caster;
    private final BlockPos center;
    private final List<AreaPlan.Column> columns;
    private int column, y, floor, removed;
    private boolean columnStarted;

    DestructionJob(ServerLevel level, ServerPlayer caster, BlockPos center, List<AreaPlan.Column> columns) {
        this.dimension = level.dimension();
        this.chunk = new ChunkPos(center);
        this.caster = caster.getUUID();
        this.center = center;
        this.columns = columns;
    }

    /** @return true quando terminou ou deve ser abortado. */
    boolean tick(ServerLevel level) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(caster);
        // Sem o conjurador não há como consultar proteções: abortar é o comportamento seguro.
        if (player == null || !ServerConfig.DESTRUCTION.get()) return true;
        int removeBudget = ServerConfig.BLOCKS_PER_TICK.get();
        int scanBudget = removeBudget * 6;
        long deadline = System.nanoTime() + 8_000_000L;
        List<BlockPos> debrisPos = new ArrayList<>();
        List<Integer> debrisState = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        while (column < columns.size() && removeBudget > 0 && scanBudget > 0 && System.nanoTime() < deadline) {
            AreaPlan.Column c = columns.get(column);
            if (!level.hasChunk(c.x() >> 4, c.z() >> 4)) { column++; columnStarted = false; continue; }
            if (!columnStarted) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, c.x(), c.z()) - 1;
                y = Math.min(top, level.getMaxBuildHeight() - 1);
                // A cratera desce a partir do nível do impacto; árvores e torres acima dele caem junto.
                floor = c.fullDepth() ? level.getMinBuildHeight()
                        : Math.max(level.getMinBuildHeight(), center.getY() - c.depth() + 1);
                columnStarted = true;
            }
            if (y < floor) { column++; columnStarted = false; continue; }
            pos.set(c.x(), y--, c.z());
            scanBudget--;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !Protection.canDestroy(level, player, pos, state)) continue;
            if (debrisPos.size() < 40 && level.random.nextInt(20) == 0 && state.getFluidState().isEmpty()) {
                debrisPos.add(pos.immutable());
                debrisState.add(Block.getId(state));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 4, .5, .5, .5, .1);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            removeBudget--;
            if (++removed >= ServerConfig.MAX_BLOCKS.get()) return true;
        }
        if (!debrisPos.isEmpty()) Network.sendNear(level, center.getCenter(), new Network.Debris(center, debrisPos, debrisState));
        return column >= columns.size();
    }
}
