package com.arcanemagic.net;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.client.ClientHandlers;
import com.arcanemagic.core.Spell;
import com.arcanemagic.item.StaffItem;
import com.arcanemagic.registry.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Network {
    private Network() {}

    public record CastStart(int castId, int spell, int casterId, Vec3 origin, Vec3 target, long seed, List<Vec3> points) implements CustomPacketPayload {
        public static final Type<CastStart> TYPE = new Type<>(ArcaneMagic.id("cast_start"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CastStart> CODEC = StreamCodec.of((b, m) -> {
            b.writeVarInt(m.castId); b.writeVarInt(m.spell); b.writeVarInt(m.casterId);
            vec(b, m.origin); vec(b, m.target); b.writeLong(m.seed);
            b.writeVarInt(m.points.size()); m.points.forEach(v -> vec(b, v));
        }, b -> {
            int id = b.readVarInt(), spell = b.readVarInt(), caster = b.readVarInt();
            Vec3 origin = vec(b), target = vec(b);
            long seed = b.readLong();
            int n = Math.min(b.readVarInt(), 16);
            List<Vec3> points = new ArrayList<>(n);
            for (int i = 0; i < n; i++) points.add(vec(b));
            return new CastStart(id, spell, caster, origin, target, seed, points);
        });
        @Override public Type<CastStart> type() { return TYPE; }
    }

    public record ManaSync(float mana, int max, int[] cooldowns, boolean empty) implements CustomPacketPayload {
        public static final Type<ManaSync> TYPE = new Type<>(ArcaneMagic.id("mana"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ManaSync> CODEC = StreamCodec.of((b, m) -> {
            b.writeFloat(m.mana); b.writeVarInt(m.max); b.writeVarIntArray(m.cooldowns); b.writeBoolean(m.empty);
        }, b -> new ManaSync(b.readFloat(), b.readVarInt(), b.readVarIntArray(32), b.readBoolean()));
        @Override public Type<ManaSync> type() { return TYPE; }
    }

    public record Debris(BlockPos center, List<BlockPos> positions, List<Integer> states) implements CustomPacketPayload {
        public static final Type<Debris> TYPE = new Type<>(ArcaneMagic.id("debris"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Debris> CODEC = StreamCodec.of((b, m) -> {
            b.writeBlockPos(m.center); b.writeVarInt(m.positions.size());
            for (int i = 0; i < m.positions.size(); i++) { b.writeBlockPos(m.positions.get(i)); b.writeVarInt(m.states.get(i)); }
        }, b -> {
            BlockPos center = b.readBlockPos();
            int n = Math.min(b.readVarInt(), 64);
            List<BlockPos> p = new ArrayList<>(n);
            List<Integer> s = new ArrayList<>(n);
            for (int i = 0; i < n; i++) { p.add(b.readBlockPos()); s.add(b.readVarInt()); }
            return new Debris(center, p, s);
        });
        @Override public Type<Debris> type() { return TYPE; }
    }

    public record SelectSpell(int spell) implements CustomPacketPayload {
        public static final Type<SelectSpell> TYPE = new Type<>(ArcaneMagic.id("select"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectSpell> CODEC =
                StreamCodec.of((b, m) -> b.writeVarInt(m.spell), b -> new SelectSpell(b.readVarInt()));
        @Override public Type<SelectSpell> type() { return TYPE; }
    }

    private static void vec(RegistryFriendlyByteBuf b, Vec3 v) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    private static Vec3 vec(RegistryFriendlyByteBuf b) { return new Vec3(b.readDouble(), b.readDouble(), b.readDouble()); }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToClient(CastStart.TYPE, CastStart.CODEC, (m, ctx) -> ClientHandlers.cast(m));
        r.playToClient(ManaSync.TYPE, ManaSync.CODEC, (m, ctx) -> ClientHandlers.mana(m));
        r.playToClient(Debris.TYPE, Debris.CODEC, (m, ctx) -> ClientHandlers.debris(m));
        r.playToServer(SelectSpell.TYPE, SelectSpell.CODEC, (m, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer p) || m.spell < 0 || m.spell >= Spell.values().length) return;
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = p.getItemInHand(hand);
                if (stack.getItem() instanceof StaffItem staff) {
                    Spell spell = Spell.values()[m.spell];
                    if (staff.type.spells.contains(spell) && !p.isUsingItem()) stack.set(ModContent.SELECTED_SPELL.get(), spell.id);
                    return;
                }
            }
        });
    }

    public static void sendNear(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 512, payload);
    }
}
