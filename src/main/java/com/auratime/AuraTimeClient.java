package com.auratime;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Random;
import java.util.UUID;

/**
 * Aura Time - client-side Kill Aura, ESP, item menu, gamemode switcher, speed, mine speed,
 * auto aim (with auto bow), health boost, and fullbright.
 *  R = toggle aura on/off
 *  P = open config menu
 *  H = toggle ESP (glow outline on mobs and players, visible through walls)
 *  I = open the "Items, weapons, and more" menu
 *  G = open the gamemode switcher (singleplayer)
 *  V = toggle speed
 *  B = toggle mine speed
 *  N = toggle auto aim (aims at mob heads; with a bow in hand it also draws and shoots)
 *  J = toggle health boost (extra hearts + regen, singleplayer)
 *  K = refill health and hunger (singleplayer)
 *  U = toggle fullbright
 */
public class AuraTimeClient implements ClientModInitializer {
    public static final String MOD_ID = "aura_time";

    private static final int KEY_R = 82;
    private static final int KEY_P = 80;
    private static final int KEY_H = 72;
    private static final int KEY_I = 73;
    private static final int KEY_G = 71;
    private static final int KEY_V = 86;
    private static final int KEY_B = 66;
    private static final int KEY_N = 78;
    private static final int KEY_J = 74;
    private static final int KEY_K = 75;
    private static final int KEY_U = 85;
    private static final boolean HIT_PLAYERS = false; // keep false so the aura only hits mobs

    private static final double BASE_WALK_SPEED = 0.1;
    private static final float BASE_FLY_SPEED = 0.05f;
    private static final double AIM_RANGE = 24.0;
    private static final double BOW_RANGE = 64.0;
    private static final double BASE_MAX_HEALTH = 20.0;

    private static boolean enabled = false;
    public static boolean espEnabled = false;
    private static boolean speedEnabled = false;
    private static boolean speedApplied = false;
    private static boolean mineEnabled = false;
    private static double mineApplied = -1;
    private static LocalPlayer mineLastPlayer = null;
    private static boolean aimEnabled = false;
    private static LivingEntity aimTarget = null;
    private static float aimYawError = 0f;
    private static float aimPitchError = 0f;
    private static int aimErrorAge = 0;
    private static boolean bowDrawing = false;
    private static boolean healthEnabled = false;
    private static double healthApplied = -1;
    private static LocalPlayer healthLastPlayer = null;
    private static double healthBudget = 0;
    private static double foodBudget = 0;
    private static boolean fullbrightEnabled = false;
    private static boolean fullbrightApplied = false;
    private static final Random RANDOM = new Random();
    private static double attackBudget = 0;
    private static boolean preloaded = false;
    private static KeyMapping toggleKey;
    private static KeyMapping configKey;
    private static KeyMapping espKey;
    private static KeyMapping itemKey;
    private static KeyMapping gamemodeKey;
    private static KeyMapping speedKey;
    private static KeyMapping mineKey;
    private static KeyMapping aimKey;
    private static KeyMapping healthKey;
    private static KeyMapping refillKey;
    private static KeyMapping fullbrightKey;

    @Override
    public void onInitializeClient() {
        AuraConfig.load();

        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        toggleKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.toggle", KEY_R, category));
        configKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.config", KEY_P, category));
        espKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.esp", KEY_H, category));
        itemKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.items", KEY_I, category));
        gamemodeKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.gamemode", KEY_G, category));
        speedKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.speed", KEY_V, category));
        mineKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.mine", KEY_B, category));
        aimKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.aim", KEY_N, category));
        healthKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.health", KEY_J, category));
        refillKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.refill", KEY_K, category));
        fullbrightKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.fullbright", KEY_U, category));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) {
            bowDrawing = false;
            return;
        }

        if (!preloaded) {
            preloaded = true;
            ItemMenuScreen.preload();
        }

        while (configKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new AuraConfigScreen());
            }
        }

        while (itemKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new ItemMenuScreen());
            }
        }

        while (gamemodeKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new GameModeScreen());
            }
        }

        while (toggleKey.consumeClick()) {
            enabled = !enabled;
            attackBudget = 0;
            player.sendSystemMessage(
                    Component.literal("Aura Time: " + (enabled ? "ON" : "OFF")));
        }

        while (espKey.consumeClick()) {
            espEnabled = !espEnabled;
            player.sendSystemMessage(
                    Component.literal("ESP: " + (espEnabled ? "ON" : "OFF")));
        }

        while (speedKey.consumeClick()) {
            speedEnabled = !speedEnabled;
            player.sendSystemMessage(Component.literal(
                    "Speed: " + (speedEnabled ? "ON (x" + AuraConfig.speedMultiplier + ")" : "OFF")));
        }

        while (mineKey.consumeClick()) {
            mineEnabled = !mineEnabled;
            player.sendSystemMessage(Component.literal(
                    "Mine speed: " + (mineEnabled ? "ON (x" + AuraConfig.mineSpeed + ")" : "OFF")));
        }

        while (aimKey.consumeClick()) {
            aimEnabled = !aimEnabled;
            aimTarget = null;
            player.sendSystemMessage(Component.literal(
                    "Auto aim: " + (aimEnabled ? "ON (" + AuraConfig.aimAccuracy + "%)" : "OFF")));
        }

        while (healthKey.consumeClick()) {
            healthEnabled = !healthEnabled;
            healthBudget = 0;
            foodBudget = 0;
            player.sendSystemMessage(Component.literal("Health boost: " + (healthEnabled
                    ? "ON (" + (10 + AuraConfig.extraHearts) + " hearts)" : "OFF")));
        }

        while (refillKey.consumeClick()) {
            refill(mc, player);
        }

        while (fullbrightKey.consumeClick()) {
            fullbrightEnabled = !fullbrightEnabled;
            player.sendSystemMessage(Component.literal(
                    "Fullbright: " + (fullbrightEnabled ? "ON" : "OFF")));
        }

        applySpeed(player);
        applyMineSpeed(mc, player);
        applyAim(mc, player);
        applyHealth(mc, player);
        applyFullbright(player);

        if (!enabled || !player.isAlive() || player.isSpectator()) return;

        // The game ticks 20 times per second, so build up "attack budget" each tick.
        attackBudget += AuraConfig.hitsPerSecond / 20.0;
        double range = AuraConfig.range;

        while (attackBudget >= 1.0) {
            LivingEntity target = mc.level.getEntitiesOfClass(
                            LivingEntity.class,
                            player.getBoundingBox().inflate(range),
                            e -> e != player && e.isAlive() && !e.isInvulnerable()
                                    && (HIT_PLAYERS || !(e instanceof Player))
                                    && player.distanceTo(e) <= range)
                    .stream()
                    .min(Comparator.comparingDouble(player::distanceTo))
                    .orElse(null);

            if (target == null) {
                attackBudget = Math.min(attackBudget, 1.0); // don't stockpile hits with nothing to hit
                break;
            }
            mc.gameMode.attack(player, target);
            attackBudget -= 1.0;
        }
    }

    /**
     * Fullbright: gives the client a night vision effect and keeps topping it up so it never
     * starts to flicker. Removed again when toggled off.
     */
    private static void applyFullbright(LocalPlayer player) {
        if (fullbrightEnabled) {
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current == null || current.getDuration() < 600) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
            }
            fullbrightApplied = true;
        } else if (fullbrightApplied) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            fullbrightApplied = false;
        }
    }

    /**
     * Health boost: sets max health (extra hearts) and applies heart / food regeneration.
     * Runs on the built-in server (singleplayer only). Resets max health to normal when you
     * join a world with it off, in case a previous session saved a boosted value.
     */
    private static void applyHealth(Minecraft mc, LocalPlayer player) {
        if (player != healthLastPlayer) {
            healthLastPlayer = player;
            healthApplied = -1; // force a re-apply for the new world
            healthBudget = 0;
            foodBudget = 0;
        }

        var server = mc.getSingleplayerServer();
        if (server == null) return;

        final double targetMax = healthEnabled
                ? BASE_MAX_HEALTH + 2.0 * AuraConfig.extraHearts
                : BASE_MAX_HEALTH;
        final boolean maxChanged = targetMax != healthApplied;
        healthApplied = targetMax;

        float healAmount = 0f;
        int foodAdd = 0;
        if (healthEnabled && player.isAlive()) {
            healthBudget += AuraConfig.healthRegen / 20.0;
            foodBudget += AuraConfig.foodRegen / 20.0;
            if (healthBudget >= 0.5) {
                healAmount = (float) healthBudget;
                healthBudget = 0;
            }
            foodAdd = (int) foodBudget;
            foodBudget -= foodAdd;
        }

        if (!maxChanged && healAmount <= 0f && foodAdd <= 0) return;

        final float heal = healAmount;
        final int food = foodAdd;
        final UUID id = player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;

            if (maxChanged) {
                AttributeInstance a = sp.getAttribute(Attributes.MAX_HEALTH);
                if (a != null) {
                    a.setBaseValue(targetMax);
                }
                if (sp.getHealth() > sp.getMaxHealth()) {
                    sp.setHealth(sp.getMaxHealth());
                }
            }
            if (heal > 0f && sp.isAlive() && sp.getHealth() < sp.getMaxHealth()) {
                sp.heal(heal);
            }
            if (food > 0) {
                var fd = sp.getFoodData();
                fd.setFoodLevel(Math.min(20, fd.getFoodLevel() + food));
            }
        });
    }

    /** Fills health to the current maximum and hunger to the "Refill food to" amount. */
    private static void refill(Minecraft mc, LocalPlayer player) {
        var server = mc.getSingleplayerServer();
        if (server == null) {
            player.sendSystemMessage(Component.literal(
                    "Refill only works in singleplayer worlds."));
            return;
        }
        final UUID id = player.getUUID();
        final int level = AuraConfig.refillFood;
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null || !sp.isAlive()) return;
            sp.setHealth(sp.getMaxHealth());
            var fd = sp.getFoodData();
            fd.setFoodLevel(level);
            fd.setSaturation((float) level);
        });
        player.sendSystemMessage(Component.literal("Health and hunger refilled."));
    }

    /**
     * Turns the player's view toward the head of the mob closest to the crosshair.
     * With a bow in the main hand it also compensates for arrow drop, leads moving targets,
     * draws the bow, and releases at full power once aimed.
     */
    private static void applyAim(Minecraft mc, LocalPlayer player) {
        if (!aimEnabled || !player.isAlive() || player.isSpectator() || mc.gui.screen() != null) {
            aimTarget = null;
            stopBow(mc);
            return;
        }

        boolean bow = player.getMainHandItem().is(Items.BOW);
        double reach = bow ? BOW_RANGE : AIM_RANGE;

        Vec3 eye = player.getEyePosition();
        LivingEntity best = null;
        double bestDiff = Double.MAX_VALUE;

        for (LivingEntity e : mc.level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(reach),
                e -> e != player && e.isAlive() && !(e instanceof Player))) {
            if (player.distanceTo(e) > reach) continue;
            float[] ang = anglesTo(eye, e.getEyePosition()); // eye position = head height
            double diff = Math.abs(Mth.wrapDegrees(ang[0] - player.getYRot()))
                    + Math.abs(ang[1] - player.getXRot());
            if (diff < bestDiff) {
                bestDiff = diff;
                best = e;
            }
        }

        if (best == null) {
            aimTarget = null;
            stopBow(mc);
            return;
        }

        float[] ang;
        if (bow) {
            ang = bowAngles(eye, best);
            if (ang == null) { // out of range for an arrow
                aimTarget = null;
                stopBow(mc);
                return;
            }
        } else {
            ang = anglesTo(eye, best.getEyePosition());
            stopBow(mc);
        }

        double acc = AuraConfig.aimAccuracy / 100.0;

        // Re-roll the aiming error when the target changes and about every 1.5 seconds.
        aimErrorAge++;
        if (best != aimTarget || aimErrorAge > 30) {
            aimTarget = best;
            aimErrorAge = 0;
            double maxErr = (1.0 - acc) * 10.0; // degrees
            aimYawError = (float) ((RANDOM.nextDouble() * 2 - 1) * maxErr);
            aimPitchError = (float) ((RANDOM.nextDouble() * 2 - 1) * maxErr);
        }

        float curYaw = player.getYRot();
        float curPitch = player.getXRot();

        float targetYaw = ang[0] + aimYawError;
        float targetPitch = Mth.clamp(ang[1] + aimPitchError, -90f, 90f);

        // Higher accuracy turns faster; 100% snaps straight onto the head.
        float step = (float) (0.15 + 0.85 * acc);
        float newYaw = curYaw + Mth.wrapDegrees(targetYaw - curYaw) * step;
        float newPitch = curPitch + (targetPitch - curPitch) * step;

        player.setYRot(newYaw);
        player.setXRot(Mth.clamp(newPitch, -90f, 90f));

        if (bow) {
            double tolerance = (1.0 - acc) * 10.0 + 2.0;
            boolean aimed = Math.abs(Mth.wrapDegrees(ang[0] - curYaw)) <= tolerance
                    && Math.abs(ang[1] - curPitch) <= tolerance;
            shootBow(mc, player, aimed);
        }
    }

    /** Draws the bow, then releases at full power once the view is on target. Repeats forever. */
    private static void shootBow(Minecraft mc, LocalPlayer player, boolean aimed) {
        if (!player.isUsingItem()) {
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND); // start drawing
            if (player.isUsingItem()) {
                bowDrawing = true;
                mc.options.keyUse.setDown(true); // stops the game from releasing right away
            }
        } else if (bowDrawing) {
            mc.options.keyUse.setDown(true);
            if (player.getTicksUsingItem() >= 20 && aimed) {
                mc.options.keyUse.setDown(false);
                mc.gameMode.releaseUsingItem(player); // fire
                bowDrawing = false;
            }
        }
    }

    /** Lets go of the use key if this mod was the one holding it. */
    private static void stopBow(Minecraft mc) {
        if (bowDrawing) {
            mc.options.keyUse.setDown(false);
            bowDrawing = false;
        }
    }

    /**
     * Works out the {yaw, pitch} needed for a full-power arrow to hit the target's head,
     * accounting for arrow gravity and drag, and for the target's horizontal movement.
     * Returns null if the target is out of range.
     */
    private static float[] bowAngles(Vec3 eye, LivingEntity target) {
        Vec3 head = target.getEyePosition();
        Vec3 vel = target.getDeltaMovement();
        Vec3 point = head;
        double[] shot = null;

        for (int i = 0; i < 3; i++) {
            double dx = point.x - eye.x;
            double dz = point.z - eye.z;
            double dy = point.y - eye.y + 0.1; // arrows leave slightly below eye level
            shot = solveShot(Math.sqrt(dx * dx + dz * dz), dy);
            if (shot == null) return null;
            double t = shot[1];
            point = new Vec3(head.x + vel.x * t, head.y, head.z + vel.z * t);
        }

        float yaw = anglesTo(eye, point)[0];
        float pitch = (float) -shot[0]; // game pitch is negative when looking up
        return new float[]{yaw, pitch};
    }

    /**
     * Simulates a full-power arrow (3 blocks/tick, gravity 0.05, drag 0.99) and finds the lowest
     * launch angle that reaches the given horizontal distance at the given height.
     * Returns {angle in degrees (up is positive), flight time in ticks} or null.
     */
    private static double[] solveShot(double flat, double dy) {
        double prevErr = Double.NaN;
        for (double a = -60.0; a <= 60.0; a += 0.25) {
            double rad = Math.toRadians(a);
            double vx = Math.cos(rad) * 3.0;
            double vy = Math.sin(rad) * 3.0;
            double x = 0, y = 0;
            boolean reached = false;
            double yAt = 0, tAt = 0;

            for (int t = 1; t <= 300; t++) {
                double nx = x + vx;
                double ny = y + vy;
                if (nx >= flat) {
                    double f = (flat - x) / (nx - x);
                    yAt = y + (ny - y) * f;
                    tAt = (t - 1) + f;
                    reached = true;
                    break;
                }
                x = nx;
                y = ny;
                vx *= 0.99;
                vy *= 0.99;
                vy -= 0.05;
                if (vx < 0.01) break;
            }
            if (!reached) continue;

            double err = yAt - dy;
            if (Double.isNaN(prevErr)) {
                if (err >= 0) return new double[]{a, tAt};
            } else if (prevErr < 0 && err >= 0) {
                return new double[]{a, tAt};
            }
            prevErr = err;
        }
        return null;
    }

    /** Returns {yaw, pitch} in degrees that look from one point to another. */
    private static float[] anglesTo(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
        return new float[]{yaw, pitch};
    }

    /** Scales walking speed (survival) and flying speed (creative). Re-applied every tick. */
    private static void applySpeed(LocalPlayer player) {
        AttributeInstance walk = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedEnabled) {
            double mult = AuraConfig.speedMultiplier;
            if (walk != null) {
                walk.setBaseValue(BASE_WALK_SPEED * mult);
            }
            player.getAbilities().setFlyingSpeed((float) (BASE_FLY_SPEED * mult));
            speedApplied = true;
        } else if (speedApplied) {
            if (walk != null) {
                walk.setBaseValue(BASE_WALK_SPEED);
            }
            player.getAbilities().setFlyingSpeed(BASE_FLY_SPEED);
            speedApplied = false;
        }
    }

    /**
     * Scales block-breaking speed. The built-in server decides how fast blocks actually break,
     * so the value is set on the server-side player too (singleplayer only).
     * Also resets to 1x when you join a world, in case a previous session saved a boosted value.
     */
    private static void applyMineSpeed(Minecraft mc, LocalPlayer player) {
        if (player != mineLastPlayer) {
            mineLastPlayer = player;
            mineApplied = -1; // force a re-apply for the new world
        }

        final double target = mineEnabled ? AuraConfig.mineSpeed : 1.0;
        if (target == mineApplied) return;
        mineApplied = target;

        AttributeInstance mine = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (mine != null) {
            mine.setBaseValue(target);
        }

        var server = mc.getSingleplayerServer();
        if (server != null) {
            final UUID id = player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp == null) return;
                AttributeInstance a = sp.getAttribute(Attributes.BLOCK_BREAK_SPEED);
                if (a != null) {
                    a.setBaseValue(target);
                }
            });
        }
    }
}
