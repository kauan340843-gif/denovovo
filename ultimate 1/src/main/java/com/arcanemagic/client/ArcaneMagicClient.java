package com.arcanemagic.client;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.registry.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ArcaneMagic.MODID, dist = Dist.CLIENT)
public final class ArcaneMagicClient {
    public ArcaneMagicClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterClientExtensionsEvent e) -> ModContent.STAVES.values()
                .forEach(staff -> e.registerItem(new StaffClientExtensions(), staff.get())));
        modBus.addListener((ModelEvent.RegisterAdditional e) -> ModContent.STAVES.keySet()
                .forEach(t -> e.register(StaffRenderer.bodyModel(t))));
        modBus.addListener((RegisterParticleProvidersEvent e) -> {
            e.registerSpriteSet(ModContent.SPARK.get(), sprites -> new ArcaneParticle.Provider(sprites, false));
            e.registerSpriteSet(ModContent.RUNE.get(), sprites -> new ArcaneParticle.Provider(sprites, true));
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(ArcaneMagic.id("hud"), Hud::render));
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(ClientScreens.WHEEL_KEY));

        // Na pose de arremesso o braço fica erguido; o modelo "casting" mantém o cajado apontado para cima.
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> ModContent.STAVES.values().forEach(staff ->
                ItemProperties.register(staff.get(), ArcaneMagic.id("casting"), (stack, level, entity, seed) ->
                        entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f))));

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ClientEffects.tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> ClientEffects.render(e));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> ClientEffects.shake(e));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> ClientEffects.fog(e));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ClientEffects.clear());
    }
}
