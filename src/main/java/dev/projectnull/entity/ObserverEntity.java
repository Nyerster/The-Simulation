package dev.projectnull.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.projectnull.data.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Passive, invulnerable watcher that observes nearby players without attacking. */
public final class ObserverEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.observer.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.observer.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.observer.run");
    private static final RawAnimation LOOK_AT_PLAYER = RawAnimation.begin().thenPlay("animation.observer.look_at_player");
    private static final RawAnimation DISAPPEAR = RawAnimation.begin().thenPlay("animation.observer.disappear");
    private static final RawAnimation APPEAR = RawAnimation.begin().thenPlay("animation.observer.appear");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int disappearCountdown = -1;
    private UUID watchedPlayer;

    public void setWatchedPlayer(UUID playerId) { this.watchedPlayer = playerId; }

    public ObserverEntity(EntityType<? extends ObserverEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.65D, 12.0F));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.55D));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;

        if (watchedPlayer != null) {
            ServerPlayer watched = ((ServerLevel) level()).getServer().getPlayerList().getPlayer(watchedPlayer);
            if (watched == null || !watched.isAlive() || watched.level() != level()) {
                vanish();
                return;
            }
            Vec3 toObserver = position().subtract(watched.getEyePosition()).normalize();
            if (watched.getViewVector(1.0F).dot(toObserver) > 0.82D) {
                vanish();
                return;
            }
            boolean approachedByOther = level().players().stream()
                    .filter(player -> player != watched && player.isAlive())
                    .anyMatch(player -> player.distanceToSqr(this) <= 9.0D);
            if (approachedByOther) {
                vanish();
                return;
            }
        }

        if (disappearCountdown >= 0) {
            if (--disappearCountdown == 0) discard();
            return;
        }

        if (tickCount % 20 != 0) return;
        if (getDeltaMovement().horizontalDistanceSqr() > 0.01D && getRandom().nextInt(3) == 0) {
            level().playSound(null, blockPosition(), ModSounds.OBSERVER_FOOTSTEPS.get(), SoundSource.AMBIENT, 0.35F, 0.85F);
        }

        Player nearby = level().getNearestPlayer(this, 32.0D);
        if (nearby != null) getLookControl().setLookAt(nearby, 30.0F, 30.0F);
        if (nearby != null && getRandom().nextInt(8) == 0) {
            triggerAnim("movement", "look_at_player");
            level().playSound(null, blockPosition(), ModSounds.OBSERVER_WATCH.get(), SoundSource.AMBIENT, 0.55F, 0.95F);
        } else if (nearby == null && tickCount > 100) {
            triggerAnim("movement", "disappear");
            level().playSound(null, blockPosition(), ModSounds.OBSERVER_DISAPPEAR.get(), SoundSource.AMBIENT, 0.7F, 1.0F);
            disappearCountdown = 30;
        }
    }

    private void vanish() {
        if (disappearCountdown >= 0) return;
        triggerAnim("movement", "disappear");
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    getX(), getY() + 1.0D, getZ(), 18, 0.35D, 0.55D, 0.35D, 0.025D);
            serverLevel.playSound(null, blockPosition(), ModSounds.OBSERVER_DISAPPEAR.get(),
                    SoundSource.AMBIENT, 0.75F, 1.0F);
        }
        disappearCountdown = 8;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ObserverEntity>("movement", state -> {
            if (!state.isMoving()) return state.setAndContinue(IDLE);
            return state.setAndContinue(((ObserverEntity) state.animatable()).getDeltaMovement().horizontalDistanceSqr() > 0.035D ? RUN : WALK);
        }).triggerableAnim("look_at_player", LOOK_AT_PLAYER)
                .triggerableAnim("disappear", DISAPPEAR)
                .triggerableAnim("appear", APPEAR));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
