package com.maceauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.VaultBlock;
import net.minecraft.block.enums.VaultState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.lwjgl.glfw.GLFW;

public class MaceAutoClient implements ClientModInitializer {
    private static KeyBinding toggleKey, clutchKey, configKey;

    private enum Clutch { IDLE, PLACED }
    private Clutch clutch = Clutch.IDLE;
    private int clutchTimer = 0;
    private int prevSlot = 0;
    private float prevPitch = 0;

    private int cooldown = 0;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("maceauto", "main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.maceauto.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));
        clutchKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.maceauto.clutch", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.maceauto.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, cat));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void msg(MinecraftClient c, String s, boolean on) {
        if (c.player != null)
            c.player.sendMessage(Text.literal(s + ": " + (on ? "§aВКЛ" : "§cВЫКЛ")), true);
    }

    private void tick(MinecraftClient client) {
        Config cfg = Config.INSTANCE;

        while (toggleKey.wasPressed()) {
            cfg.enabled = !cfg.enabled;
            Config.save();
            msg(client, "Автооткрытие хранилища", cfg.enabled);
        }
        while (clutchKey.wasPressed()) {
            cfg.clutchEnabled = !cfg.clutchEnabled;
            Config.save();
            msg(client, "Auto water clutch", cfg.clutchEnabled);
        }
        while (configKey.wasPressed()) {
            client.setScreen(new ConfigScreen(client.currentScreen));
        }

        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null || client.interactionManager == null) return;
        if (client.currentScreen != null) return;

        if (cfg.clutchEnabled || clutch != Clutch.IDLE) clutch(client, p);
        if (cfg.enabled && clutch == Clutch.IDLE) vault(client, p);
    }

    // ---------- Автооткрытие зловещего хранилища ----------
    private void vault(MinecraftClient client, ClientPlayerEntity p) {
        Config cfg = Config.INSTANCE;
        if (cooldown > 0) { cooldown--; return; }

        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState st = client.world.getBlockState(hit.getBlockPos());
        if (!st.isOf(Blocks.VAULT)) return;
        if (!st.get(Properties.OMINOUS)) return;                       // только зловещее
        if (st.get(VaultBlock.VAULT_STATE) != VaultState.ACTIVE) return; // ждём, пока оно активно

        if (!p.getMainHandStack().isOf(Items.OMINOUS_TRIAL_KEY)) {
            if (!cfg.autoSwitchToKey) return;
            int slot = findHotbar(p, Items.OMINOUS_TRIAL_KEY);
            if (slot < 0) return;
            p.getInventory().setSelectedSlot(slot);
        }

        switch (cfg.clickMode) {
            case RIGHT_CLICK -> {
                ActionResult r = client.interactionManager.interactBlock(p, Hand.MAIN_HAND, hit);
                if (r.isAccepted()) p.swingHand(Hand.MAIN_HAND);
            }
            case LEFT_CLICK -> {
                client.interactionManager.attackBlock(hit.getBlockPos(), hit.getSide());
                p.swingHand(Hand.MAIN_HAND);
            }
        }
        cooldown = Math.max(0, cfg.delayTicks);
    }

    // ---------- Auto water clutch ----------
    private void clutch(MinecraftClient client, ClientPlayerEntity p) {
        Config cfg = Config.INSTANCE;

        if (clutch == Clutch.IDLE) {
            if (p.isOnGround() || p.isTouchingWater() || p.isInLava() || p.isGliding()
                    || p.getAbilities().flying || p.isClimbing()) return;
            if (p.fallDistance < cfg.minFallDistance) return;
            if (p.getVelocity().y > -0.4) return;

            Vec3d s = p.getEntityPos();
            Vec3d e = s.add(0, -2.7, 0); // в пределах досягаемости ведра (от глаз ~4.5)
            BlockHitResult down = client.world.raycast(new RaycastContext(
                    s, e, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            if (down.getType() != HitResult.Type.BLOCK) return;

            int slot = findHotbar(p, Items.WATER_BUCKET);
            if (slot < 0) return;

            prevSlot = p.getInventory().getSelectedSlot();
            prevPitch = p.getPitch();
            p.getInventory().setSelectedSlot(slot);
            p.setPitch(90f);
            client.interactionManager.interactItem(p, Hand.MAIN_HAND);
            p.swingHand(Hand.MAIN_HAND);
            clutch = Clutch.PLACED;
            clutchTimer = 0;
            return;
        }

        // PLACED: ждём приземления в воду, потом забираем воду обратно
        clutchTimer++;
        if (clutchTimer > 80) { finishClutch(p); return; }

        if (clutchTimer >= 2 && (p.isOnGround() || p.isTouchingWater())) {
            if (p.getMainHandStack().isOf(Items.BUCKET)) {
                p.setPitch(90f);
                client.interactionManager.interactItem(p, Hand.MAIN_HAND);
                p.swingHand(Hand.MAIN_HAND);
            }
            finishClutch(p);
        }
    }

    private void finishClutch(ClientPlayerEntity p) {
        p.getInventory().setSelectedSlot(prevSlot);
        p.setPitch(prevPitch);
        clutch = Clutch.IDLE;
        clutchTimer = 0;
    }

    private int findHotbar(ClientPlayerEntity p, Item item) {
        for (int i = 0; i < 9; i++)
            if (p.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }
}
