/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.mixin;

import best.spectrum.client.SpectrumClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResourcesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPackSource.class)
abstract class ClientPackSourceMixin {
    @ModifyExpressionValue(method = "createVanillaPackSource", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/VanillaPackResourcesBuilder;pushJarResources()Lnet/minecraft/server/packs/VanillaPackResourcesBuilder;"))
    private static VanillaPackResourcesBuilder spectrum$addClientAssets(VanillaPackResourcesBuilder builder) {
        FabricLoader.getInstance().getModContainer(SpectrumClient.MOD_ID).orElseThrow().findPath("assets")
                .ifPresent(path -> builder.exposeNamespace(SpectrumClient.MOD_ID).pushAssetPath(PackType.CLIENT_RESOURCES, path));
        return builder;
    }
}
