package com.arcanemagic.client;

import com.arcanemagic.net.Network;

public final class ClientHandlers {
    private ClientHandlers() {}

    public static void cast(Network.CastStart m) { ClientEffects.start(m); }
    public static void debris(Network.Debris m) { ClientEffects.debris(m); }

    public static void mana(Network.ManaSync m) {
        Hud.mana = m.mana(); Hud.max = m.max(); Hud.cooldowns = m.cooldowns();
        if (m.empty()) Hud.emptyFlash = 30;
    }
}
