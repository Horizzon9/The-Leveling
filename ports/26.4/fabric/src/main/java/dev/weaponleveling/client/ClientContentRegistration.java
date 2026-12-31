package dev.weaponleveling.client;

import dev.weaponleveling.content.LegacyTransferMenu;
import dev.weaponleveling.content.LegacyTransferScreen;
import dev.weaponleveling.content.ModContent;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Menu -> ekran eslemesi. NeoForge'un `RegisterMenuScreensEvent`'i yerine vanilla
 * `MENU_SCREEN` kayit defterine istemci baslatmada yazilir.
 */
public final class ClientContentRegistration {
    private ClientContentRegistration() {
    }

    public static void registerMenuScreens() {
        MenuScreens.ScreenConstructor<LegacyTransferMenu, LegacyTransferScreen> screen = LegacyTransferScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                BuiltInRegistries.MENU.getKey(ModContent.LEGACY_TRANSFER_MENU.get()), screen);
    }
}
