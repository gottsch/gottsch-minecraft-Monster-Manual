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
package mod.gottsch.forge.gmm.core.client.model;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.Flameskull;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A skull with fire for hair. The fire streams back as it flies, flares as it gathers itself, and goes out when it falls.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class FlameskullModel<T extends Flameskull> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "flameskull"), "main");

    private final ModelPart root;
    private final ModelPart skull;
    private final ModelPart jaw;
    private final ModelPart flames;

    public FlameskullModel(ModelPart root) {
        // each side of a sheet of flame has its own picture, so the far side must not be drawn
        super(RenderType::entityCutout);
        this.root = root;
        this.skull = root.getChild("skull");
        this.jaw = this.skull.getChild("jaw");
        this.flames = this.skull.getChild("flames");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition skull = root.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -6.0F, -4.0F, 9.0F, 7.0F, 8.0F)
                .texOffs(16, 24).addBox(-3.0F, 1.0F, -4.25F, 6.0F, 2.0F, 5.0F)
                .texOffs(32, 32).addBox(-5.0F, -4.0F, -4.7F, 10.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        skull.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-3.6F, -1.2F, -3.4F, 1.0F, 2.0F, 4.0F)
                .texOffs(10, 32).addBox(2.6F, -1.2F, -3.4F, 1.0F, 2.0F, 4.0F)
                .texOffs(38, 24).addBox(-2.5F, 0.6F, -4.9F, 5.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 1.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition flames = skull.addOrReplaceChild("flames", CubeListBuilder.create(), PartPose.offset(0.0F, -5.0F, 0.0F));
        flames.addOrReplaceChild("flame_front", CubeListBuilder.create()
                .texOffs(20, 32).addBox(-3.0F, -5.0F, 0.0F, 6.0F, 5.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, -0.12F, 0.0F, 0.0F));
        flames.addOrReplaceChild("flame_middle", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-5.0F, -10.0F, 0.0F, 10.0F, 10.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.22F, 0.0F, 0.0F));
        flames.addOrReplaceChild("flame_back", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-5.0F, -9.0F, 0.0F, 10.0F, 9.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, -0.4F, 0.0F, 0.0F));
        flames.addOrReplaceChild("flame_nape", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-4.0F, -8.0F, 0.0F, 8.0F, 8.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 4.2F, -0.45F, 0.0F, 0.0F));
        flames.addOrReplaceChild("flame_right", CubeListBuilder.create()
                .texOffs(20, 15).addBox(-4.0F, -9.0F, 0.0F, 8.0F, 9.0F, 0.0F),
                PartPose.offsetAndRotation(-4.7F, 2.0F, 1.0F, 0.0F, -1.5708F, 0.0F));
        flames.addOrReplaceChild("flame_left", CubeListBuilder.create()
                .texOffs(36, 15).addBox(-4.0F, -9.0F, 0.0F, 8.0F, 9.0F, 0.0F),
                PartPose.offsetAndRotation(4.7F, 2.0F, 1.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - entity.tickCount;
        float fallen = entity.getFallenPose(partialTick);
        float flare = entity.getFlarePose(partialTick);
        float up = 1.0F - fallen;

        this.skull.yRot = netHeadYaw * Mth.DEG_TO_RAD * up;
        this.skull.xRot = headPitch * Mth.DEG_TO_RAD * up - flare * 0.25F;
        this.skull.zRot = fallen * 0.4F;
        this.skull.y += (Mth.sin(ageInTicks * 0.1F) - 1.5F) * up - fallen * 1.2F;
        if (flare > 0.0F) {
            this.skull.x += Mth.sin(ageInTicks * 3.1F) * 0.35F * flare;
            this.skull.zRot += Mth.sin(ageInTicks * 2.3F) * 0.06F * flare;
        }
        // chatters as it gathers itself or stirs, gapes to spit
        float chatter = Math.max(flare, entity.getStirPose(partialTick));
        this.jaw.xRot += Math.abs(Mth.sin(ageInTicks * 1.4F)) * 0.35F * chatter + entity.getSpitPose(partialTick) * 0.5F;

        this.flames.visible = fallen < 0.5F;
        float speed = entity.isDashing() ? 1.0F : Math.min(1.0F, limbSwingAmount);
        float height = 1.0F + flare * 0.5F;
        int i = 0;
        for (ModelPart tongue : this.flames.getAllParts().toList()) {
            if (tongue != this.flames) {
                float flicker = ageInTicks * 0.45F + i++ * 1.9F;
                tongue.yScale = height * (0.92F + 0.14F * Mth.sin(flicker) + 0.06F * Mth.sin(flicker * 2.7F));
                tongue.zRot += Mth.sin(flicker * 0.6F) * 0.05F;
                tongue.xRot -= Mth.abs(Mth.cos(tongue.yRot)) * speed * 0.7F;
            }
        }
    }
}
