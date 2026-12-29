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
import mod.gottsch.forge.gmm.core.entity.monster.spider.Cocoon;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A wrapped bundle, stuck to the floor by a few strands. It rocks when it is about to hatch.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class CocoonModel<T extends Cocoon> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "cocoon"), "main");

    private final ModelPart root;

    public CocoonModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition c = root.addOrReplaceChild("c", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -12.0F, -3.0F, 6.0F, 12.0F, 6.0F)
                .texOffs(24, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(0, 18).addBox(-2.0F, -14.0F, -2.0F, 4.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.08F, 0.0F, 0.06F));
        c.addOrReplaceChild("s1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.78F, 0.0F));
        c.addOrReplaceChild("s2", CubeListBuilder.create()
                .texOffs(16, 18).addBox(-8.0F, 0.0F, 0.0F, 16.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.78F, 0.0F));
        c.addOrReplaceChild("s3", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-8.0F, 0.0F, 0.0F, 16.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, -0.78F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        ModelPart bundle = this.root.getChild("c");
        bundle.resetPose();
        if (entity.isStirring()) {
            bundle.zRot += Mth.sin(ageInTicks * 1.7F) * 0.12F;
            bundle.xRot += Mth.sin(ageInTicks * 1.1F + 1.0F) * 0.08F;
        }
    }
}
