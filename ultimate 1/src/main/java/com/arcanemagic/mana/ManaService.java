package com.arcanemagic.mana;

import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.core.Spell;
import com.arcanemagic.net.Network;
import com.arcanemagic.registry.ModContent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ManaService {
    private ManaService() {}

    public static int max(ManaData d) {
        return ServerConfig.BASE_MANA.get() + d.bonus;
    }

    /** Verifica recarga e mana; avisa o jogador se não puder. */
    public static boolean canCast(ServerPlayer p, Spell s) {
        if (p.isCreative()) return true;
        ManaData d = p.getData(ModContent.MANA);
        long left = d.cooldowns.getOrDefault(s.id, 0L) - p.level().getGameTime();
        if (left > 0 && left <= s.cooldown) {
            p.displayClientMessage(Component.translatable("message.arcanemagic.cooldown", (left + 19) / 20), true);
            return false;
        }
        if (d.mana < s.mana) {
            p.displayClientMessage(Component.translatable("message.arcanemagic.no_mana", s.mana), true);
            p.level().playSound(null, p.blockPosition(), ModContent.SOUND.get("no_mana").get(), SoundSource.PLAYERS, 1f, 1f);
            sync(p, true);
            return false;
        }
        return true;
    }

    public static void consume(ServerPlayer p, Spell s) {
        if (p.isCreative()) return;
        ManaData d = p.getData(ModContent.MANA);
        d.mana -= s.mana;
        d.cooldowns.put(s.id, p.level().getGameTime() + s.cooldown);
        sync(p, false);
    }

    public static void sync(ServerPlayer p, boolean empty) {
        ManaData d = p.getData(ModContent.MANA);
        long now = p.level().getGameTime();
        int[] cd = new int[Spell.values().length];
        for (Spell s : Spell.values()) {
            long left = d.cooldowns.getOrDefault(s.id, 0L) - now;
            cd[s.ordinal()] = left > 0 && left <= s.cooldown ? (int) left : 0;
        }
        PacketDistributor.sendToPlayer(p, new Network.ManaSync(d.mana, max(d), cd, empty));
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        ManaData d = p.getData(ModContent.MANA);
        d.mana = Math.min(max(d), d.mana + (float) (ServerConfig.MANA_REGEN.get() / 2.0));
        sync(p, false);
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p, false); }
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p, false); }
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p, false); }
}
