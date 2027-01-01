package dev.projectnull.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.projectnull.ProjectNull;
import dev.projectnull.entity.DistortedEntity;
import dev.projectnull.entity.ModEntities;
import dev.projectnull.entity.ObserverEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only GeckoLib renderer registration. */
@EventBusSubscriber(modid = ProjectNull.MOD_ID, value = Dist.CLIENT)
public final class ModEntityRenderers {
    private ModEntityRenderers() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DISTORTED.get(), DistortedRenderer::new);
        event.registerEntityRenderer(ModEntities.OBSERVER.get(), ObserverRenderer::new);
    }

    private static final class DistortedRenderer extends GeoEntityRenderer<DistortedEntity, LivingEntityRenderState> {
        private DistortedRenderer(EntityRendererProvider.Context context) {
            super(context, ModEntities.DISTORTED.get());
            this.scaleWidth = 1.3F;
            this.scaleHeight = 1.3F;
        }
    }

    private static final class ObserverRenderer extends GeoEntityRenderer<ObserverEntity, LivingEntityRenderState> {
        private ObserverRenderer(EntityRendererProvider.Context context) {
            super(context, ModEntities.OBSERVER.get());
            this.scaleWidth = 1.3F;
            this.scaleHeight = 1.3F;
        }
    }
}
