package com.uncanny;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = UncannyMod.MODID, value = Dist.CLIENT)
public class ClientGlitchEvents {
    private static final Random random = new Random();
    private static final ResourceLocation SCREAMER_TEXTURE = new ResourceLocation("minecraft", "textures/entity/enderman/enderman.png");

    @SubscribeEvent
    public static void onInputUpdate(MovementInputUpdateEvent event) {
        if (UncannyMod.isGlobalGlitchActive || (UncannyEvents.isControlsInverted)) {
            event.getInput().forwardImpulse *= -1;
            event.getInput().leftImpulse *= -1;
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();

        // 1. СКРИМЕР
        if (UncannyEvents.screamerTimer > 0) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            
            event.getGuiGraphics().fill(0, 0, width, height, 0xFF000000); // Черный фон

            RenderSystem.setShaderTexture(0, SCREAMER_TEXTURE);
            PoseStack pose = event.getGuiGraphics().pose();
            pose.pushPose();
            
            float scale = 1.5f + (random.nextFloat() * 0.5f); // Пульсация
            pose.translate(width / 2.0, height / 2.0, 0);
            pose.scale(scale * 30.0f, scale * 30.0f, 1.0f);
            
            // Рисуем лицо (u=8, v=8)
            event.getGuiGraphics().blit(SCREAMER_TEXTURE, -8, -8, 8, 8, 8, 8, 64, 32);
            pose.popPose();
            
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }

        // 2. БИТЫЕ ПИКСЕЛИ
        if (UncannyMod.isGlobalGlitchActive && random.nextInt(10) == 0) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            event.getGuiGraphics().fill(x, y, x + 50, y + 10, 0xFF000000);
        }
    }

    // 3. ГЛЮК МОБОВ (TEXTURE MIXING)
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        boolean isInventoryPlayer = (event.getEntity() == Minecraft.getInstance().player && Minecraft.getInstance().screen instanceof InventoryScreen);
        
        // Смешивание текстур / моделей (Дрожание)
        if (UncannyMod.isGlobalGlitchActive || isInventoryPlayer) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            
            // Дрожание позиции (эффект поломанной матрицы)
            float offsetX = (random.nextFloat() - 0.5f) * 0.1f;
            float offsetY = (random.nextFloat() - 0.5f) * 0.1f;
            pose.translate(offsetX, offsetY, 0);

            // Искажение размера
            if (random.nextInt(5) == 0) {
                 pose.scale(1.1f, 0.9f, 1.0f); // Сплющивание
            }
        }
    }
    
    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
         if (UncannyMod.isGlobalGlitchActive) {
             event.getPoseStack().popPose();
         }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (UncannyMod.isGlobalGlitchActive) {
            if (event.getScreen().getTitle().getString().equals("Game Menu")) {
                event.getListenersList().forEach(listener -> {
                    if (listener instanceof net.minecraft.client.gui.components.Button btn) {
                        String text = btn.getMessage().getString();
                        if (text.contains("Disconnect") || text.contains("Save")) {
                            btn.setMessage(Component.literal("§kERROR")); 
                        }
                    }
                });
            }
        }
    }
}