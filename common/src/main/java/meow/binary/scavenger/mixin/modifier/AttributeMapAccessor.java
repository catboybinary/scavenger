package meow.binary.scavenger.mixin.modifier;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(AttributeMap.class)
public interface AttributeMapAccessor {
    @Accessor("attributes")
    Map<Holder<Attribute>, AttributeInstance> scavenger$getAttributes();

    @Invoker("onAttributeModified")
    void scavenger$onAttributeModified(AttributeInstance instance);
}
