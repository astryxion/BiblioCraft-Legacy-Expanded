package at.minecraftschurli.mods.bibliocraft.client.ber;

import at.minecraftschurli.mods.bibliocraft.content.fancyarmorstand.FancyArmorStandBlock;
import at.minecraftschurli.mods.bibliocraft.content.fancyarmorstand.FancyArmorStandBlockEntity;
import at.minecraftschurli.mods.bibliocraft.content.fancyarmorstand.FancyArmorStandEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class FancyArmorStandBER implements BlockEntityRenderer<FancyArmorStandBlockEntity, FancyArmorStandBER.State> {
    private final EntityRenderDispatcher entityRenderDispatcher;

    public FancyArmorStandBER(BlockEntityRendererProvider.Context context) {
        this.entityRenderDispatcher = context.entityRenderer();
    }

    public AABB getRenderBoundingBox(FancyArmorStandBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).expandTowards(0, 1, 0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FancyArmorStandBlockEntity blockEntity, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        // TODO create render state manually to not require an entity
        FancyArmorStandEntity entity = blockEntity.getDisplayEntity();
        if (entity == null) {
            return;
        }
        // LivingEntityRenderer applies 180 - bodyRot. Placement stores the player's look
        // direction; +180 makes the armor face the player in every heading.
        // Keep old/current rotations identical so interpolation cannot spin equipped armor.
        float rotation = blockEntity.getBlockState().getValue(FancyArmorStandBlock.FACING).toYRot() + 180;
        state.rotation = rotation;
        entity.setYRot(rotation);
        entity.yRotO = rotation;
        entity.setYBodyRot(rotation);
        entity.yBodyRotO = rotation;
        entity.setYHeadRot(rotation);
        entity.yHeadRotO = rotation;
        if (entity.getId() == Entity.INVALID_ENTITY_ID || entity.getId() == 0) {
            entity.setId(-1 - blockEntity.getBlockPos().hashCode());
        }
        state.entity = entityRenderDispatcher.extractEntity(entity, 0);
        state.entity.lightCoords = LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.entity == null) {
            return;
        }
        stack.pushPose();
        stack.translate(0.5, 0.0625, 0.5);
        entityRenderDispatcher.submit(state.entity, camera, 0, 0, 0, stack, collector);
        stack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        @Nullable
        public EntityRenderState entity;
        public float rotation;
    }
}
