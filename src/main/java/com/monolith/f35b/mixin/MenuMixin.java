package com.monolith.f35b.mixin;

import com.monolith.f35b.client.menu.Menu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Our first screen and our pause menu instead of the game's; config/monolith_menu.json turns them off. */
@Mixin(Minecraft.class)
public abstract class MenuMixin {
    @Shadow public ClientLevel level;
    @Shadow private boolean clientLevelTeardownInProgress;

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen monolith$menu(Screen s) { return Menu.swap(s, level == null && !clientLevelTeardownInProgress); }
}
