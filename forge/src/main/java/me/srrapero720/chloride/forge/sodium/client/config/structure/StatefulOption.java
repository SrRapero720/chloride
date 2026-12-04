package me.srrapero720.chloride.forge.sodium.client.config.structure;

import me.srrapero720.chloride.forge.sodium.client.config.ConfigManager;
import me.srrapero720.chloride.forge.sodium.client.config.NativeOption;
import me.srrapero720.chloride.forge.sodium.client.config.value.DependentValue;

/** Option holding a value, kept by Embeddium. Its default is the built one, or the applied value when none is known. */
public class StatefulOption<V> extends Option {
    protected final NativeOption<V> state;
    private final DependentValue<V> fallback;

    StatefulOption(final NativeOption<V> state) {
        super(state);
        this.state = state;
        this.fallback = config -> {
            final V value = this.state.fallback();
            return value == null ? this.state.applied() : value;
        };
    }

    /** Sets the pending value, which is not applied until the session commits. */
    public void modifyValue(final V value) {
        this.state.value(value);
    }

    /** Returns the pending value. */
    public V getValidatedValue() {
        return this.state.value();
    }

    /** Returns the value last committed, which the option goes back to when pending changes are dropped. */
    public V getAppliedValue() {
        return this.state.applied();
    }

    /** Returns the default the option resets to, resolved on demand. */
    public DependentValue<V> getDefaultValue() {
        return this.fallback;
    }

    @Override
    public boolean hasChanged() {
        return this.state.changed();
    }

    @Override
    public void resetToDefault() {
        this.modifyValue(this.fallback.get(ConfigManager.CONFIG));
    }

    /** Returns true while the value control is drawn, a disabled option hides it. */
    public boolean showControl() {
        return this.isEnabled();
    }
}
