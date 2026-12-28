/*
 * This file is part of gottsch's Monster Manual.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * gottsch's Monster Manual is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * gottsch's Monster Manual is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with gottsch's Monster Manual.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.gmm.core.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * D&amp;D's Pack Tactics: a mob hits harder while a friend of its own is beside the target.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public final class PackTactics {
    private static final UUID MODIFIER_ID = UUID.fromString("3c9f6a52-1d7e-4b8a-a6f4-8e2b5d1c7a90");

    private PackTactics() {}

    /** A living friend of {@code attacker}, not itself, is within {@code range} blocks of the target. */
    public static boolean isFlanked(Mob attacker, LivingEntity target, double range, Predicate<Entity> friend) {
        return !attacker.level().getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(range),
                mob -> mob != attacker && mob.isAlive() && friend.test(mob)).isEmpty();
    }

    /**
     * Run {@code attack} with the attacker's damage multiplied. The bonus rides on the attribute for
     * exactly this one hit, so vanilla's damage maths (enchantments, knockback, difficulty) all see
     * the boosted number.
     */
    public static boolean strike(Mob attacker, double multiplier, BooleanSupplier attack) {
        AttributeInstance damage = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage == null || multiplier == 1.0D) {
            return attack.getAsBoolean();
        }
        damage.removeModifier(MODIFIER_ID);
        damage.addTransientModifier(new AttributeModifier(MODIFIER_ID, "Pack tactics",
                multiplier - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        try {
            return attack.getAsBoolean();
        } finally {
            damage.removeModifier(MODIFIER_ID);
        }
    }
}
