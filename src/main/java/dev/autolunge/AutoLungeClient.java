package dev.autolunge;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public final class AutoLungeClient implements ClientModInitializer {
    private static KeyBinding lungeKey;
    private static KeyBinding boostKey;
    private static int lungeCooldown = 0;
    private static int boostTicks = 0;

    // Easy-to-edit defaults. Values are intentionally conservative.
    private static final double LUNGE_HORIZONTAL = 1.35;
    private static final double LUNGE_VERTICAL = 0.18;
    private static final int LUNGE_COOLDOWN_TICKS = 14;
    private static final double BOOST_MULTIPLIER = 1.35;
    private static final int BOOST_DURATION_TICKS = 50;

    @Override
    public void onInitializeClient() {
        lungeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.auto_lunge.lunge",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            KeyBinding.Category.MOVEMENT
        ));
        boostKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.auto_lunge.boost",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            KeyBinding.Category.MOVEMENT
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;

            if (lungeCooldown > 0) lungeCooldown--;
            if (boostTicks > 0) boostTicks--;

            while (lungeKey.wasPressed()) {
                if (lungeCooldown == 0 && !client.player.isFallFlying()) {
                    Vec3d look = client.player.getRotationVec(1.0F);
                    Vec3d horizontal = new Vec3d(look.x, 0.0, look.z);
                    if (horizontal.lengthSquared() > 1.0E-6) {
                        horizontal = horizontal.normalize();
                        Vec3d current = client.player.getVelocity();
                        client.player.setVelocity(
                            current.x + horizontal.x * LUNGE_HORIZONTAL,
                            Math.max(current.y, LUNGE_VERTICAL),
                            current.z + horizontal.z * LUNGE_HORIZONTAL
                        );
                        client.player.velocityModified = true;
                        lungeCooldown = LUNGE_COOLDOWN_TICKS;
                    }
                }
            }

            while (boostKey.wasPressed()) {
                boostTicks = BOOST_DURATION_TICKS;
            }

            if (boostTicks > 0 && client.player.isOnGround()) {
                // Small forward acceleration while the player is actively moving.
                Vec3d look = client.player.getRotationVec(1.0F);
                Vec3d forward = new Vec3d(look.x, 0.0, look.z);
                if (forward.lengthSquared() > 1.0E-6 &&
                    (client.options.forwardKey.isPressed() ||
                     client.options.backKey.isPressed() ||
                     client.options.leftKey.isPressed() ||
                     client.options.rightKey.isPressed())) {
                    forward = forward.normalize();
                    Vec3d velocity = client.player.getVelocity();
                    client.player.setVelocity(
                        velocity.x + forward.x * (BOOST_MULTIPLIER - 1.0) * 0.025,
                        velocity.y,
                        velocity.z + forward.z * (BOOST_MULTIPLIER - 1.0) * 0.025
                    );
                }
            }
        });
    }
}
