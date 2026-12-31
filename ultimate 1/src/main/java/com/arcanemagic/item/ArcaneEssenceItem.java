package com.arcanemagic.item;

import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.mana.ManaData;
import com.arcanemagic.mana.ManaService;
import com.arcanemagic.registry.ModContent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Aumenta a capacidade máxima de mana até o limite configurado. */
public class ArcaneEssenceItem extends Item {
    public ArcaneEssenceItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ManaData d = sp.getData(ModContent.MANA);
            int cap = ServerConfig.MAX_BONUS_MANA.get();
            if (d.bonus >= cap) {
                sp.displayClientMessage(Component.translatable("message.arcanemagic.max_mana"), true);
                return InteractionResultHolder.fail(stack);
            }
            d.bonus = Math.min(cap, d.bonus + ServerConfig.MANA_PER_ESSENCE.get());
            stack.consume(1, player);
            level.playSound(null, player.blockPosition(), ModContent.SOUND.get("celestial").get(), SoundSource.PLAYERS, 0.3f, 1.4f);
            ManaService.sync(sp, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
