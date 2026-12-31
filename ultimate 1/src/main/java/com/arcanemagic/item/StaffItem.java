package com.arcanemagic.item;

import com.arcanemagic.client.ClientScreens;
import com.arcanemagic.core.Spell;
import com.arcanemagic.core.StaffType;
import com.arcanemagic.mana.ManaService;
import com.arcanemagic.registry.ModContent;
import com.arcanemagic.spell.CastManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Segure o botão direito para carregar; a magia dispara quando a carga termina. Soltar antes cancela. */
public class StaffItem extends Item {
    public final StaffType type;

    public StaffItem(StaffType type, Properties props) {
        super(props);
        this.type = type;
    }

    public Spell selected(ItemStack stack) {
        return type.resolve(stack.getOrDefault(ModContent.SELECTED_SPELL.get(), ""));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && type.spells.size() > 1) {
            if (level.isClientSide) ClientScreens.openWheel();
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        Spell spell = selected(stack);
        // O cliente também checa, para não animar uma carga que o servidor vai recusar.
        if (level.isClientSide && !player.isCreative() && !ClientScreens.looksReady(spell)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer sp) {
            if (!ManaService.canCast(sp, spell)) return InteractionResultHolder.fail(stack);
            level.playSound(null, player.blockPosition(), ModContent.SOUND.get("charge").get(), SoundSource.PLAYERS, 1f, 1f);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        Spell spell = selected(stack);
        int elapsed = getUseDuration(stack, entity) - remaining;
        if (elapsed >= spell.chargeTicks && entity instanceof ServerPlayer player) {
            player.stopUsingItem();
            if (ManaService.canCast(player, spell)) CastManager.cast(player, spell);
        }
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        Spell s = selected(stack);
        tooltip.add(Component.translatable("tooltip.arcanemagic.spell",
                Component.translatable("spell.arcanemagic." + s.id), s.mana).withStyle(ChatFormatting.GRAY));
    }
}
