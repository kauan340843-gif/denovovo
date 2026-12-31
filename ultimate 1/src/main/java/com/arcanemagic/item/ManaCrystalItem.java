package com.arcanemagic.item;

import com.arcanemagic.mana.ManaData;
import com.arcanemagic.mana.ManaService;
import com.arcanemagic.registry.ModContent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ManaCrystalItem extends Item {
    public ManaCrystalItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ManaData d = sp.getData(ModContent.MANA);
            if (d.mana >= ManaService.max(d)) return InteractionResultHolder.fail(stack);
            d.mana = Math.min(ManaService.max(d), d.mana + 50);
            stack.consume(1, player);
            level.playSound(null, player.blockPosition(), ModContent.SOUND.get("crystal").get(), SoundSource.PLAYERS, 1f, 1.2f);
            ManaService.sync(sp, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
