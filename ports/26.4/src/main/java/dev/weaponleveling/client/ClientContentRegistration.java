package dev.weaponleveling.client;

import dev.weaponleveling.WeaponLevelingMod;
import dev.weaponleveling.content.LegacyTransferScreen;
import dev.weaponleveling.content.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ClientContentRegistration {
    private ClientContentRegistration() {
    }

    public static void register(IEventBus modBus) {
        var menuScreens = DeferredRegister.createMenuScreens(WeaponLevelingMod.MOD_ID);
        menuScreens.registerScreen(ModContent.LEGACY_TRANSFER_MENU, LegacyTransferScreen::new);
        menuScreens.register(modBus);
    }
}
