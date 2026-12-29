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
import mod.gottsch.forge.gmm.core.entity.monster.mage.Phylactery;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A reliquary on four feet, with a skull for a handle. The lid jumps while its lich is coming back.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class PhylacteryModel<T extends Phylactery> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "phylactery"), "main");

    private final ModelPart root;
    private final ModelPart base;
    private final ModelPart lid;

    public PhylacteryModel(ModelPart root) {
        this.root = root;
        this.base = root.getChild("base");
        this.lid = this.base.getChild("box").getChild("lid");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition base = root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-4.0F, -2.0F, -3.0F, 8.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        base.addOrReplaceChild("foot_0", CubeListBuilder.create()
                .texOffs(58, 11).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)),
                PartPose.offset(-3.5F, -1.5F, -2.5F));
        base.addOrReplaceChild("foot_1", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)),
                PartPose.offset(3.5F, -1.5F, -2.5F));
        base.addOrReplaceChild("foot_2", CubeListBuilder.create()
                .texOffs(4, 18).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)),
                PartPose.offset(-3.5F, -1.5F, 2.5F));
        base.addOrReplaceChild("foot_3", CubeListBuilder.create()
                .texOffs(8, 18).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)),
                PartPose.offset(3.5F, -1.5F, 2.5F));
        PartDefinition box = base.addOrReplaceChild("box", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -6.0F, -2.5F, 7.0F, 6.0F, 5.0F),
                PartPose.offset(0.0F, -2.0F, 0.0F));
        PartDefinition lid = box.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(0, 11).addBox(-4.0F, -1.0F, -5.5F, 8.0F, 1.0F, 6.0F)
                .texOffs(28, 11).addBox(-2.5F, -2.5F, -4.5F, 5.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, -6.0F, 2.5F));
        lid.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(46, 11).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, -2.5F, -2.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        if (entity.isStirring()) {
            this.base.zRot += Mth.sin(ageInTicks * 1.9F) * 0.05F;
            this.lid.xRot -= Math.abs(Mth.sin(ageInTicks * 0.9F)) * 0.3F;
        }
    }
}
