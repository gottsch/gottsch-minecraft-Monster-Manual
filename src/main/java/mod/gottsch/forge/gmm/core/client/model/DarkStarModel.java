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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.forge.gmm.core.GMM;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * A Dark Star: a round black heart, a square hoop to go about it, and a see-through disc of whatever is
 * falling in.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class DarkStarModel extends EntityModel<Entity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "dark_star"), "main");

    private final ModelPart heart;
    private final ModelPart ring;
    private final ModelPart disc;

    public DarkStarModel(ModelPart root) {
        this.heart = root.getChild("heart");
        this.ring = root.getChild("ring");
        this.disc = root.getChild("disc");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 32).addBox(-5.0F, -3.0F, -3.0F, 10.0F, 6.0F, 6.0F)
                .texOffs(64, 32).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(88, 32).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 10.0F), PartPose.ZERO);
        root.addOrReplaceChild("ring", CubeListBuilder.create()
                .texOffs(0, 49).addBox(-8.0F, -0.5F, -8.0F, 16.0F, 1.0F, 1.0F)
                .texOffs(0, 49).addBox(-8.0F, -0.5F, 7.0F, 16.0F, 1.0F, 1.0F)
                .texOffs(34, 49).addBox(-8.0F, -0.5F, -7.0F, 1.0F, 1.0F, 14.0F)
                .texOffs(34, 49).addBox(7.0F, -0.5F, -7.0F, 1.0F, 1.0F, 14.0F), PartPose.ZERO);
        root.addOrReplaceChild("disc", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-16.0F, 0.0F, -16.0F, 32.0F, 0.0F, 32.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    public ModelPart heart() {
        return this.heart;
    }

    public ModelPart ring() {
        return this.ring;
    }

    public ModelPart disc() {
        return this.disc;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        this.heart.render(poseStack, buffer, light, overlay, r, g, b, a);
        this.ring.render(poseStack, buffer, light, overlay, r, g, b, a);
        this.disc.render(poseStack, buffer, light, overlay, r, g, b, a);
    }
}
