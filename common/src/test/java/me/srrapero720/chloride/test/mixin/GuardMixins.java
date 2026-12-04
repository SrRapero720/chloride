package me.srrapero720.chloride.test.mixin;

import me.srrapero720.chloride.test.Harness;
import me.srrapero720.chloride.test.Probes;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

// WHILE THE TESTS RUN THE GAME IGNORES THE DESK: REAL KEYS, CLICKS AND DROPPED FILES CANNOT CHANGE A RESULT, AND THE GAME
// CANNOT TAKE THE CURSOR OR OPEN FOLDERS AND BROWSERS. THE TESTS CALL THE SCREENS DIRECTLY, WHICH NEVER PASSES THROUGH HERE
public class GuardMixins {

    @Mixin(KeyboardHandler.class)
    public static class KeyboardMixin {

        @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
        private void inject$dropKey(final long window, final int action, final KeyEvent event, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
        private void inject$dropChar(final long window, final CharacterEvent event, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        // TEXT AN INPUT METHOD IS STILL COMPOSING
        @Inject(method = "preeditCallback", at = @At("HEAD"), cancellable = true)
        private void inject$dropPreedit(final long window, final PreeditEvent event, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }
    }

    @Mixin(MouseHandler.class)
    public static class MouseMixin {

        @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
        private void inject$dropPress(final long window, final MouseButtonInfo button, final int action, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
        private void inject$dropScroll(final long window, final double x, final double y, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
        private void inject$dropMove(final long window, final double x, final double y, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        @Inject(method = "onDrop", at = @At("HEAD"), cancellable = true)
        private void inject$dropFiles(final long window, final List<Path> paths, final int failed, final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }

        @Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true)
        private void inject$keepCursor(final CallbackInfo ci) {
            if (Harness.deaf()) ci.cancel();
        }
    }

    @Mixin(Util.OS.class)
    public static class DesktopMixin {

        // EVERY WAY OF OPENING A FILE, A FOLDER OR A LINK ENDS IN THIS METHOD
        @Inject(method = "openUri(Ljava/net/URI;)V", at = @At("HEAD"), cancellable = true)
        private void inject$keepDesktop(final URI uri, final CallbackInfo ci) {
            if (!Harness.deaf()) return;
            Probes.opened = uri.toString();
            ci.cancel();
        }
    }
}
