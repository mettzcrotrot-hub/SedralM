package dev.manipulator.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SimpleOption.class)
public interface OptionAccessor {
    @Accessor("value") void manipulator$setValue(Object value);
}
