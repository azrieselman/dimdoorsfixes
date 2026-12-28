package com.rpgprefabhouses.placement;

import net.minecraft.network.chat.Component;

/** Compile-only signature. See build.gradle. */
public final class ValidationResult {
    public ValidationResult problem(Component c) {
        throw new AssertionError();
    }

    public Drape drape() {
        throw new AssertionError();
    }

    public boolean valid() {
        throw new AssertionError();
    }
}
