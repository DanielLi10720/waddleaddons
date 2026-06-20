package com.waddle.waddleaddons.gui;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Surfaces the custom WaConfigScreen via ModMenu's config button.
 * Optional: the mod is fully usable through /wa without ModMenu installed.
 */
public class WaModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return WaConfigScreen::new;
    }
}
