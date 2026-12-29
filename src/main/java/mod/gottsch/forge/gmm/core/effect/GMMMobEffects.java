package mod.gottsch.forge.gmm.core.effect;

import mod.gottsch.forge.gmm.core.GMM;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import javax.annotation.Nullable;

/**
 * gmm-owned status effects. Like {@link mod.gottsch.forge.gmm.core.sound.GMMSounds} /
 * {@link mod.gottsch.forge.gmm.core.particle.GMMParticles}, this is registry <em>infrastructure</em> a
 * mob AI needs to be usable (a {@link MobEffect} must be registered before
 * {@code LivingEntity#addEffect} can apply it) rather than player-facing content -- nothing ever
 * grants it via a potion, item, or command; only GMM mob code applies it directly.
 *
 * @author Mark Gottschling on 7/9/2026
 */
public class GMMMobEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, GMM.MOD_ID);

    /**
     * Stacking, temporary max-health reduction -- the Wight's life-drain bite. Each amplifier level
     * scales the attribute modifier automatically (vanilla's built-in {@code MobEffect} attribute-
     * modifier scaling, the same mechanism {@code MobEffects.HEALTH_BOOST} uses); vanilla's own
     * {@code MobEffectInstance} duration/removal machinery re-clamps the target's health when the
     * effect expires, so no bespoke expiry tracking is needed (see {@code Wight#applyWither}).
     */
    public static final RegistryObject<MobEffect> WITHERED = EFFECTS.register("withered",
            // MobEffect's constructor is protected (package-private-ish); the empty {} anonymous
            // subclass body is what lets a caller outside net.minecraft.world.effect invoke it.
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x4B3B47) {}
                    .addAttributeModifier(Attributes.MAX_HEALTH, "f22b1e0a-6d1e-4e0a-9b1a-6b2c1a9d5e3a",
                            -2.0D, AttributeModifier.Operation.ADDITION));

    /**
     * A pure marker effect -- no attribute modifiers, no vanilla behavior -- applied by {@code Shrieker}
     * instead of vanilla {@code MobEffects.DARKNESS}. Vanilla Darkness has no partial-intensity control:
     * its client-side screen shader always ramps to full peak opacity while active, regardless of
     * amplifier. Using GMM's own marker effect instead lets {@code core.client.ShriekerDarknessOverlay}
     * draw a capped-opacity black overlay keyed off this effect's presence/remaining duration, without
     * vanilla's own Darkness renderer ever getting involved.
     */
    public static final RegistryObject<MobEffect> SHRIEKER_DARKNESS = EFFECTS.register("shrieker_darkness",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x1A0D24) {});

    /**
     * A brief, full movement root -- Beholderkin's Paralysis eye ray (see {@code ParalysisSpell}).
     * Unlike vanilla Slowness (a partial speed reduction that still reads as "Slowness" in the HUD),
     * this zeroes {@link Attributes#MOVEMENT_SPEED} outright via a {@code MULTIPLY_TOTAL -1.0}
     * modifier -- the standard "full stop" attribute trick, same mechanism as {@link #WITHERED}'s
     * health drain, just applied to a different attribute -- so a struck target genuinely can't walk
     * for the duration. Deliberately its own effect/name rather than vanilla Slowness dressed up:
     * a target-can't-move root is a materially different mechanic, fitting for the "generally
     * powerful beings" (Beholder/Gazer/DeathTyrant/Spectator) that cast it.
     */
    public static final RegistryObject<MobEffect> PARALYZED = EFFECTS.register("paralyzed",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B2FC9) {}
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "b7b0b1b2-9c3d-4e2a-8f1a-2d6e4c9a7b1f",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** Wading through a web spider's web (see {@code WebSnare}): each level takes a tenth off walking speed. */
    public static final RegistryObject<MobEffect> WEBBED = EFFECTS.register("webbed",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0xD8CF9A) {}
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "3e8d5a52-7c1f-4d5b-9a64-0f2b7c6e91d4",
                            -0.1D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /**
     * A pure marker effect: "a leech is on you, and you cannot heal." {@code Leech} renews it every
     * second for a little over that while attached, at amplifier = leeches on the victim minus one, so
     * the HUD shows how many there are. {@code LeechEvents} cancels every {@code LivingHealEvent} while
     * it is present. Because the leech renews it rather than the victim tracking a count, a leech lost
     * to a chunk unload or logout just lets it lapse.
     */
    public static final RegistryObject<MobEffect> LEECHED = EFFECTS.register("leeched",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x5A1414) {});

    /**
     * D&amp;D's Death Ward, a pure marker: it cancels one Finger of Death or one of the Bodak's
     * Death Gazes and is used up (see {@link #spendDeathWard}). It comes from {@code GMMPotions.DEATH_WARD}.
     */
    public static final RegistryObject<MobEffect> DEATH_WARD = EFFECTS.register("death_ward",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xF2DFA0) {});

    /**
     * For an attack of death magic, before it does anything: true if {@code victim} was warded, and is
     * no longer. The attack should then do nothing. Server side.
     */
    public static boolean spendDeathWard(LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel level) || !victim.removeEffect(DEATH_WARD.get())) {
            return false;
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, victim.getX(), victim.getY(0.6D), victim.getZ(), 30, 0.4D, 0.6D, 0.4D, 0.3D);
        level.playSound(null, victim.blockPosition(), SoundEvents.TOTEM_USE, victim.getSoundSource(), 0.7F, 1.4F);
        return true;
    }

    /**
     * Take {@code levels} more levels of {@link #WITHERED} off {@code target}'s maximum health, to
     * {@code maxLevels} at most, starting its {@code ticks} again.
     */
    public static void wither(LivingEntity target, int levels, int maxLevels, int ticks, @Nullable Entity source) {
        if (levels < 1 || maxLevels < 1) {
            return;
        }
        MobEffectInstance existing = target.getEffect(WITHERED.get());
        int amplifier = Math.min(maxLevels, (existing == null ? 0 : existing.getAmplifier() + 1) + levels) - 1;
        target.addEffect(new MobEffectInstance(WITHERED.get(), ticks, amplifier, false, true, false), source);
        if (target.getHealth() > target.getMaxHealth()) {
            target.setHealth(target.getMaxHealth());
        }
    }

    /** Alight with green fire, for half of what fire does. Set by {@link SkullfireEffect#ignite}. */
    public static final RegistryObject<MobEffect> SKULLFIRE = EFFECTS.register("skullfire", SkullfireEffect::new);

    /** The share of all healing that each level of {@link #MUMMY_ROT} takes away. */
    private static final float ROT_PER_LEVEL = 0.5F;

    /** A curse on healing of every kind: one level halves it and two stop it. {@code MummyRotEvents} does the taking. */
    public static final RegistryObject<MobEffect> MUMMY_ROT = EFFECTS.register("mummy_rot",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8E9A4E) {});

    /** Add {@code levels} of {@link #MUMMY_ROT} to {@code target}, to {@code maxLevels} at most, starting its {@code ticks} again. */
    public static void rot(LivingEntity target, int levels, int maxLevels, int ticks, @Nullable Entity source) {
        if (levels < 1 || maxLevels < 1) {
            return;
        }
        MobEffectInstance existing = target.getEffect(MUMMY_ROT.get());
        int had = existing == null ? 0 : existing.getAmplifier() + 1;
        // a lesser rot leaves a greater one as it is
        if (had <= maxLevels) {
            target.addEffect(new MobEffectInstance(MUMMY_ROT.get(), ticks, Math.min(maxLevels, had + levels) - 1), source);
        }
    }

    /** The share of any healing that {@code entity} still gets, 0 to 1. */
    public static float healingLeft(LivingEntity entity) {
        MobEffectInstance rot = entity.getEffect(MUMMY_ROT.get());
        return rot == null ? 1.0F : Math.max(0.0F, 1.0F - ROT_PER_LEVEL * (rot.getAmplifier() + 1));
    }

    /** Called from the GMM constructor to attach the registry to the mod event bus. */
    public static void register(IEventBus modEventBus) {
        EFFECTS.register(modEventBus);
    }
}
