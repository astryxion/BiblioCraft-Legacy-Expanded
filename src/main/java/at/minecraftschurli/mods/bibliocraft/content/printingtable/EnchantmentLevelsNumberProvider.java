package at.minecraftschurli.mods.bibliocraft.content.printingtable;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;

import java.util.Map;
import java.util.Optional;

public record EnchantmentLevelsNumberProvider(DataComponentType<?> dataComponent, Holder<ContextFloatProvider> normalCost, Optional<Holder<ContextFloatProvider>> treasureCost, Map<Holder<Enchantment>, Either<Holder<ContextFloatProvider>, LevelBasedValue>> overrides) implements ContextFloatProvider {
    public static final MapCodec<EnchantmentLevelsNumberProvider> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            DataComponentType.CODEC.fieldOf("data_component").forGetter(EnchantmentLevelsNumberProvider::dataComponent),
            ContextFloatProviders.CODEC.fieldOf("normal_cost").forGetter(EnchantmentLevelsNumberProvider::normalCost),
            ContextFloatProviders.CODEC.optionalFieldOf("treasure_cost").forGetter(EnchantmentLevelsNumberProvider::treasureCost),
            Codec.unboundedMap(Enchantment.CODEC, Codec.either(ContextFloatProviders.CODEC, LevelBasedValue.CODEC)).optionalFieldOf("overrides", Map.of()).forGetter(EnchantmentLevelsNumberProvider::overrides)
    ).apply(inst, EnchantmentLevelsNumberProvider::new));

    public EnchantmentLevelsNumberProvider(DataComponentType<?> dataComponent, Holder<ContextFloatProvider> normalCost, Holder<ContextFloatProvider> treasureCost) {
        this(dataComponent, normalCost, Optional.of(treasureCost), Map.of());
    }

    @Override
    public float getFloatUnsafe(LootContext context) {
        ItemInstance stack = context.getOptional(LootContextParams.TOOL);
        if (stack == null || stack.get(dataComponent) == null) return 0;
        if (!(stack.get(dataComponent) instanceof ItemEnchantments enchantments)) return 0;
        float cost = 0;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            if (overrides.containsKey(enchantment)) {
                cost += Either.unwrap(overrides.get(enchantment).mapBoth(e -> e.value().getFloat(context) * level, e -> e.calculate(level)));
            } else if (treasureCost.isPresent() && enchantment.is(EnchantmentTags.TREASURE)) {
                cost += treasureCost.get().value().getFloat(context) * level;
            } else {
                cost += normalCost.value().getFloat(context) * level;
            }
        }
        return cost;
    }

    public int getInt(LootContext lootContext) {
        float value = getFloat(lootContext);
        return value <= 0 ? 0 : value <= 1 ? 1 : (int) value;
    }

    @Override
    public MapCodec<? extends ContextFloatProvider> codec() {
        return CODEC;
    }

    @Override
    public void validate(ValidationContext context) {
        Validatable.validateHolder(context, "normal_cost", normalCost);
        Validatable.validateHolder(context, "treasure_cost", treasureCost);
        overrides.forEach((enchantment, override) -> override.ifLeft(holder -> Validatable.validateHolder(context, holder)));
    }
}
