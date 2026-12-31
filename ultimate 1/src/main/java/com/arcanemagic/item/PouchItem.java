package com.arcanemagic.item;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.mana.ManaData;
import com.arcanemagic.registry.ModContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Inventário pessoal de 27 espaços para itens do mod; o que for de fora é devolvido ao fechar. */
public class PouchItem extends Item {
    public PouchItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            Pouch pouch = new Pouch(sp.getData(ModContent.MANA));
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, pouch),
                    Component.translatable("item.arcanemagic.bolsa_arcana")));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private static final class Pouch extends SimpleContainer {
        private final ManaData data;
        private boolean loading = true;

        Pouch(ManaData data) {
            super(27);
            this.data = data;
            for (int i = 0; i < Math.min(27, data.pouch.size()); i++) setItem(i, data.pouch.get(i).copy());
            loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading) return;
            data.pouch.clear();
            for (int i = 0; i < getContainerSize(); i++) data.pouch.add(getItem(i).copy());
        }

        @Override
        public void stopOpen(Player player) {
            for (int i = 0; i < getContainerSize(); i++) {
                ItemStack s = getItem(i);
                if (!s.isEmpty() && !BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(ArcaneMagic.MODID)) {
                    player.getInventory().placeItemBackInInventory(removeItemNoUpdate(i));
                }
            }
            setChanged();
        }
    }
}
