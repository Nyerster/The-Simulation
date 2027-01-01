package dev.projectnull.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.projectnull.data.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Non-attacking simulation anomaly. */
public final class DistortedEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.distorted.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.distorted.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.distorted.run");
    private static final RawAnimation GLITCH = RawAnimation.begin().thenPlay("animation.distorted.glitch");
    private static final RawAnimation LOOK_AROUND = RawAnimation.begin().thenPlay("animation.distorted.look_around");
    private static final RawAnimation TELEPORT = RawAnimation.begin().thenPlay("animation.distorted.teleport");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public DistortedEntity(EntityType<? extends DistortedEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        // The melee goal supplies reliable pursuit; doHurtTarget is overridden to prevent damage.
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, net.minecraft.world.damagesource.DamageSource source) {
        return true;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DistortedEntity>("movement", state -> {
            if (!state.isMoving()) return state.setAndContinue(IDLE);
            return state.setAndContinue(((DistortedEntity) state.animatable()).getDeltaMovement().horizontalDistanceSqr() > 0.045D ? RUN : WALK);
        }).triggerableAnim("glitch", GLITCH)
                .triggerableAnim("look_around", LOOK_AROUND)
                .triggerableAnim("teleport", TELEPORT));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;

        if (tickCount % 100 == 0 && getRandom().nextInt(5) == 0) {
            triggerAnim("movement", "look_around");
            level().playSound(null, blockPosition(), ModSounds.DISTORTED_GLITCH.get(), SoundSource.AMBIENT, 0.65F, 0.9F);
        }

        if (tickCount % 20 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.02D
                && getRandom().nextInt(3) == 0) {
            level().playSound(null, blockPosition(), ModSounds.DISTORTED_MOVE.get(), SoundSource.AMBIENT, 0.45F, 0.9F);
        }

        Player target = level().getNearestPlayer(this, 24.0D);
        if (tickCount % 100 == 0 && target != null
                && distanceToSqr(target) > 18.0D * 18.0D && getRandom().nextInt(12) == 0) {
            ServerLevel serverLevel = (ServerLevel) level();
            double angle = getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = 9.0D + getRandom().nextDouble() * 4.0D;
            BlockPos around = BlockPos.containing(target.getX() + Math.cos(angle) * distance,
                    target.getY(), target.getZ() + Math.sin(angle) * distance);
            BlockPos destination = serverLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around);
            if (serverLevel.getBlockState(destination).isAir()
                    && serverLevel.getBlockState(destination.below()).blocksMotion()) {
                level().playSound(null, blockPosition(), ModSounds.DISTORTED_TELEPORT.get(),
                        SoundSource.AMBIENT, 0.8F, 0.85F);
                teleportTo(destination.getX() + 0.5D, destination.getY(), destination.getZ() + 0.5D);
                triggerAnim("movement", "teleport");
                level().playSound(null, blockPosition(), ModSounds.DISTORTED_GLITCH.get(),
                        SoundSource.AMBIENT, 0.65F, 0.95F);
            }
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
