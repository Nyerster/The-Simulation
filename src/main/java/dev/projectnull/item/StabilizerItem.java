package dev.projectnull.item;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.util.GeckoLibUtil;
import dev.projectnull.data.ModDataComponents;
import dev.projectnull.data.ModSounds;
import dev.projectnull.sanity.SanityManager;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Thirty-charge animated stabilizer item. */
public final class StabilizerItem extends Item implements GeoItem {
    public static final int MAX_USES = 30;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.pills.idle");
    private static final RawAnimation USE = RawAnimation.begin().thenPlay("animation.pills.use");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public StabilizerItem(Properties properties) {
        super(properties);
        GeoItem.registerSyncedAnimatable(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>( "main", state -> state.setAndContinue(IDLE))
                .triggerableAnim("use", USE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<StabilizerItem> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (this.renderer == null) this.renderer = new GeoItemRenderer<>(StabilizerItem.this);
                return this.renderer;
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                TooltipDisplay display, Consumer<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        int usesLeft = stack.getOrDefault(ModDataComponents.STABILIZER_USES.get(), MAX_USES);
        tooltipComponents.accept(Component.translatable("item.project_null.stabilizer.uses", usesLeft));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        int usesLeft = stack.getOrDefault(ModDataComponents.STABILIZER_USES.get(), MAX_USES);
        if (usesLeft <= 0) {
            stack.shrink(1);
            return InteractionResult.FAIL;
        }
        // Effects are scheduled by the server for the end of the 3.4-second use animation.
        // Brief nausea plus the custom HUD static creates the requested post-use glitch.
        serverPlayer.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false, false));
        // Tablet feedback is private to the player who used the item.
        serverPlayer.connection.send(new ClientboundSoundPacket(Holder.direct(ModSounds.STABILIZER_USE.get()),
                SoundSource.AMBIENT, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                0.8F, 1.0F, serverPlayer.getRandom().nextLong()));
        serverPlayer.swing(hand, true);
        this.triggerAnim(serverPlayer, GeoItem.getOrAssignId(stack, (ServerLevel) level), "main", "use");
        SanityManager.scheduleStabilizerActivation(serverPlayer);

        if (usesLeft == 1) stack.shrink(1);
        else stack.set(ModDataComponents.STABILIZER_USES.get(), usesLeft - 1);

        serverPlayer.getCooldowns().addCooldown(stack, 20 * 30);
        return InteractionResult.SUCCESS;
    }
}
