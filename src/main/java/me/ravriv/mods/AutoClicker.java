package me.ravriv.mods;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

public class AutoClicker {
    private static final long ENTITY_GRACE = TimeUnit.MILLISECONDS.toNanos(350);

    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClickState left = new ClickState(0, mc.gameSettings.keyBindAttack);
    private final ClickState right = new ClickState(1, mc.gameSettings.keyBindUseItem);
    private boolean registered;
    private WorldClient inputWorld;
    private long mineAfter;

    public void enable() {
        if (!registered) {
            MinecraftForge.EVENT_BUS.register(this);
            registered = true;
        }
    }

    public void disable() {
        if (registered) {
            MinecraftForge.EVENT_BUS.unregister(this);
            registered = false;
            clearInput(inputWorld == mc.theWorld && inGame());
        }
    }

    private boolean inGame() {
        return mc.theWorld != null && mc.thePlayer != null && mc.currentScreen == null && mc.inGameHasFocus;
    }

    private void clearInput(boolean restorePhysical) {
        left.release(restorePhysical);
        right.release(restorePhysical);
        inputWorld = null;
    }

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        int index = Mouse.getEventButton();
        if (index != 0 && index != 1) return;
        ClickState button = index == 0 ? left : right;
        if (!Mouse.getEventButtonState()) {
            button.mouseReleased(inputWorld == mc.theWorld && inGame());
            return;
        }
        if (!(index == 0 ? acMain.leftToggled : acMain.rightToggled) || !inGame()) return;

        long now = System.nanoTime();
        if (inputWorld != mc.theWorld) {
            clearInput(false);
            inputWorld = mc.theWorld;
            mineAfter = now;
        }
        button.press(now, acMain.mouseHold);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || inputWorld == null) return;
        if (mc.theWorld != inputWorld || !inGame()) {
            clearInput(false);
            return;
        }

        boolean leftDown = left.beginTick(acMain.leftToggled);
        boolean rightDown = right.beginTick(acMain.rightToggled);
        if (!leftDown && !rightDown) return;

        long now = System.nanoTime();
        boolean weaponFilter = leftDown && acMain.checkWeapons;
        boolean blockFilter = rightDown && acMain.checkBlocks;
        ItemStack stack = weaponFilter || blockFilter ? mc.thePlayer.getHeldItem() : null;
        Item item = stack == null ? null : stack.getItem();

        if (leftDown) {
            if (weaponFilter && !(item instanceof ItemSword || item instanceof ItemAxe)) {
                left.restore(true);
            } else {
                updateLeft(now);
            }
        }
        if (rightDown) {
            if (mc.thePlayer.isUsingItem() || (blockFilter && !(item instanceof ItemBlock))) {
                right.restore(true);
            } else if (right.qualified(now)) {
                right.repeat(now, acMain.rmin, acMain.rmax);
            }
        }
    }

    private void updateLeft(long now) {
        MovingObjectType target = mc.objectMouseOver == null ? null : mc.objectMouseOver.typeOfHit;
        if (target == MovingObjectType.ENTITY) mineAfter = now + ENTITY_GRACE;
        if (!left.qualified(now)) return;

        if (target == MovingObjectType.BLOCK && now - mineAfter >= 0) {
            left.setPressed(true);
        } else {
            left.repeat(now, acMain.lmin, acMain.lmax);
        }
    }

    private static final class ClickState {
        private final int mouseButton;
        private final KeyBinding key;
        private boolean down;
        private boolean controlsKey;
        private boolean repeatQueued;
        private long holdDeadline;
        private long nextRepeat;

        ClickState(int mouseButton, KeyBinding key) {
            this.mouseButton = mouseButton;
            this.key = key;
        }

        void press(long now, int holdMillis) {
            if (down) return;
            down = true;
            holdDeadline = now + TimeUnit.MILLISECONDS.toNanos(holdMillis);
            nextRepeat = holdDeadline;
        }

        boolean beginTick(boolean enabled) {
            repeatQueued = false;
            if (down && (!enabled || !Mouse.isButtonDown(mouseButton))) release(true);
            return down;
        }

        boolean qualified(long now) {
            return now - holdDeadline >= 0;
        }

        void repeat(long now, int minCps, int maxCps) {
            boolean due = now - nextRepeat >= 0;
            setPressed(due);
            if (due) {
                KeyBinding.onTick(key.getKeyCode());
                repeatQueued = true;
                double cps = ThreadLocalRandom.current().nextDouble(minCps, maxCps);
                nextRepeat = now + (long) (1_000_000_000.0 / cps);
            }
        }

        void setPressed(boolean pressed) {
            controlsKey = true;
            if (key.isKeyDown() != pressed) KeyBinding.setKeyBindState(key.getKeyCode(), pressed);
        }

        void restore(boolean restorePhysical) {
            if (!controlsKey) return;
            boolean pressed = restorePhysical && GameSettings.isKeyDown(key);
            if (key.isKeyDown() != pressed) KeyBinding.setKeyBindState(key.getKeyCode(), pressed);
            controlsKey = false;
        }

        void release(boolean restorePhysical) {
            down = false;
            repeatQueued = false;
            restore(restorePhysical);
        }

        void mouseReleased(boolean restorePhysical) {
            if (repeatQueued) key.isPressed();
            release(restorePhysical);
        }
    }
}
