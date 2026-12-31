package com.arcanemagic.registry;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.core.StaffType;
import com.arcanemagic.item.ArcaneEssenceItem;
import com.arcanemagic.item.ManaCrystalItem;
import com.arcanemagic.item.PouchItem;
import com.arcanemagic.item.SpellbookItem;
import com.arcanemagic.item.StaffItem;
import com.arcanemagic.mana.ManaData;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ArcaneMagic.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ArcaneMagic.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ArcaneMagic.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ArcaneMagic.MODID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ArcaneMagic.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcaneMagic.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SELECTED_SPELL =
            COMPONENTS.registerComponentType("selected_spell", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<AttachmentType<ManaData>> MANA =
            ATTACHMENTS.register("mana", () -> AttachmentType.builder(() -> new ManaData()).serialize(ManaData.CODEC).copyOnDeath().build());

    public static final Map<StaffType, DeferredItem<StaffItem>> STAVES = new EnumMap<>(StaffType.class);
    static {
        for (StaffType type : StaffType.values()) {
            STAVES.put(type, ITEMS.register(type.id, () -> new StaffItem(type,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC))));
        }
    }
    public static final DeferredItem<Item> MANA_CRYSTAL = ITEMS.register("cristal_de_mana", () -> new ManaCrystalItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> ARCANE_ESSENCE = ITEMS.register("essencia_arcana", () -> new ArcaneEssenceItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> SPELLBOOK = ITEMS.register("livro_de_feiticos", () -> new SpellbookItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> POUCH = ITEMS.register("bolsa_arcana", () -> new PouchItem(new Item.Properties().stacksTo(1)));

    public static final Map<String, Supplier<SoundEvent>> SOUND = new LinkedHashMap<>();
    static {
        for (String s : new String[]{"charge", "cast", "crystal", "explosion", "impact", "crack", "celestial", "no_mana", "thunder", "heal"}) {
            boolean far = s.equals("explosion") || s.equals("impact") || s.equals("celestial");
            SOUND.put(s, SOUNDS.register(s, () -> far ? SoundEvent.createFixedRangeEvent(ArcaneMagic.id(s), 128f)
                    : SoundEvent.createVariableRangeEvent(ArcaneMagic.id(s))));
        }
    }

    public static final Supplier<SimpleParticleType> SPARK = PARTICLES.register("spark", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> RUNE = PARTICLES.register("rune", () -> new SimpleParticleType(true));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.arcanemagic"))
                .icon(() -> new ItemStack(STAVES.get(StaffType.ARCANO).get()))
                .displayItems((params, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
                .build());
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus); COMPONENTS.register(bus); ATTACHMENTS.register(bus);
        SOUNDS.register(bus); PARTICLES.register(bus); TABS.register(bus);
    }
}
