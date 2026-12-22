stonecutter active "1.21.4-fabric"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    properties {
        tags(version, loader)
    }

    // Enables `//? if fabric {` / `//? if neoforge {` blocks
    constants {
        match(loader, "fabric", "neoforge")
    }

    replacements {
        // 1.21.1 (pre-1.21.2) API names. Stonecutter reverses these when switching back, so each right-hand side
        // must never appear in the sources on its own.
        string(current.parsed < "1.21.2") {
            replace("import net.minecraft.util.ARGB;", "import me.gv0id.arbalests.util.ARGB;")
            replace("BuiltInRegistries.BLOCK.get(BlockTags.", "BuiltInRegistries.BLOCK.getTag(BlockTags.")
            replace("EntitySpawnReason", "MobSpawnType")
            replace("Vec3.STREAM_CODEC", "me.gv0id.arbalests.util.Compat.VEC3_STREAM_CODEC")
            replace("ExtraCodecs.RGB_COLOR_CODEC", "me.gv0id.arbalests.util.Compat.RGB_COLOR_CODEC")
            replace("ExtraCodecs.NON_NEGATIVE_FLOAT", "me.gv0id.arbalests.util.Compat.NON_NEGATIVE_FLOAT")
            replace("this.spawnAtLocation(serverWorld, this.getPickupItem(), 0.1F)", "this.spawnAtLocation(this.getPickupItem(), 0.1F)")
            replace("this.setInGround(false)", "this.inGround = false")
            replace(".getMinY()", ".getMinBuildHeight()")
            replace(".getMaxY()", ".getMaxBuildHeight()")
            replace("blockHitResult.getDirection().getUnitVec3i()", "blockHitResult.getDirection().getNormal()")
            replace(".isInvulnerableToBase(", ".isInvulnerableTo(")
            replace(".damageSources().enderPearl()", ".damageSources().fall()")
            replace("doPostAttackEffectsWithItemSourceOnBreak(serverWorld, entity, damageSource, this.getWeaponItem(), item -> this.kill(serverWorld))",
                    "doPostAttackEffectsWithItemSource(serverWorld, entity, damageSource, this.getWeaponItem())")
            // Rendering: 1.21.1 shims with the 1.21.2+ render-state API (client/render/legacy)
            replace("net.minecraft.client.renderer.entity.state.EntityRenderState", "me.gv0id.arbalests.client.render.legacy.EntityRenderState")
            replace("net.minecraft.client.renderer.entity.state.EndCrystalRenderState", "me.gv0id.arbalests.client.render.legacy.EndCrystalRenderState")
            replace("import net.minecraft.client.renderer.entity.EntityRenderer;", "import me.gv0id.arbalests.client.render.legacy.EntityRenderer;")
            replace("import net.minecraft.client.model.EntityModel;", "import me.gv0id.arbalests.client.render.legacy.EntityModel;")
            replace("musicDiscEntity.getYRot(f)", "musicDiscEntity.getViewYRot(f)")
            replace("musicDiscEntity.getXRot(f)", "musicDiscEntity.getViewXRot(f)")
            // Projectiles only bounce off the world border from 1.21.2 on
            replace("this.shouldBounceOnWorldBorder() && hitResult instanceof BlockHitResult blockHitResult && blockHitResult.isWorldBorderHit()", "me.gv0id.arbalests.util.Compat.WORLD_BORDER_BOUNCE_UNSUPPORTED")
        }
        // Item model definitions (ItemStackRenderState, ItemModelResolver) are from 1.21.4: shims before that
        string(current.parsed < "1.21.4") {
            replace("import net.minecraft.client.renderer.item.ItemStackRenderState;", "import me.gv0id.arbalests.client.render.legacy.ItemStackRenderState;")
            replace("import net.minecraft.client.renderer.item.ItemModelResolver;", "import me.gv0id.arbalests.client.render.legacy.ItemModelResolver;")
            replace("context.getItemModelResolver()", "new ItemModelResolver()")
        }
        // 26.x: Fabric API took Mojang's names, and vanilla moved a few things
        string(current.parsed >= "26.2") {
            replace("method = \"renderArmWithItem\"", "method = \"submitArmWithItem\"")
            replace("new ParticleRenderType(\"ARBALESTS\")", "new ParticleRenderType(\"ARBALESTS\", \"ARB\")")
            replace(".getMainCamera()", ".mainCamera()")
            replace("applyInstantenousEffect", "applyInstantaneousEffect")
            replace("isInstantenous", "isInstantaneous")
            for (sep in listOf(".", "/")) {
                replace("net.minecraft.advancements.CriteriaTriggers".replace(".", sep), "net.minecraft.advancements.triggers.CriteriaTriggers".replace(".", sep))
            }
            // Vanilla entity types moved to EntityTypes
            for (type in listOf("BREEZE_WIND_CHARGE", "CHICKEN", "ENDERMAN", "ENDERMITE", "END_CRYSTAL", "GLOW_ITEM_FRAME", "SNOWBALL", "WIND_CHARGE")) {
                for (before in listOf("(", "== ")) {
                    for (after in listOf(")", ",", ";", " ")) {
                        replace("${before}EntityType.$type$after", "${before}net.minecraft.world.entity.EntityTypes.$type$after")
                    }
                }
            }
        }
        string(current.parsed >= "26.1") {
            replace("FabricDataOutput", "FabricPackOutput")
            replace("import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;", "import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;")
            replace("FabricTagProvider.ItemTagProvider", "FabricTagsProvider.ItemTagsProvider")
            replace("FabricTagProvider.EntityTypeTagProvider", "FabricTagsProvider.EntityTypeTagsProvider")
            replace("extends FabricTagProvider<", "extends FabricTagsProvider<")
            replace("BlockTagProvider blockTagProvider", "BlockTagsProvider blockTagProvider")
            replace("ParticleFactoryRegistry", "ParticleProviderRegistry")
            replace("FabricBrewingRecipeRegistryBuilder", "FabricPotionBrewingBuilder")
            replace("import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;", "import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;")
            replace("ItemGroupEvents.modifyEntriesEvent(", "CreativeModeTabEvents.modifyOutputEvent(")
            replace("entries.addAfter(anchor, stack)", "entries.insertAfter(anchor, stack)")
            replace("getLightColor(", "getLightCoords(")
            replace("textureMap.put(textureKeys[i], layers[i])", "textureMap.put(textureKeys[i], new net.minecraft.client.resources.model.sprite.Material(layers[i]))")
            for (sep in listOf(".", "/")) {
                fun move(from: String, to: String) = replace(from.replace(".", sep), to.replace(".", sep))
                for (state in listOf("CameraRenderState", "ParticlesRenderState", "ParticleGroupRenderState", "QuadParticleRenderState")) {
                    move("net.minecraft.client.renderer.state.$state", "net.minecraft.client.renderer.state.level.$state")
                }
            }
        }
        string(current.parsed >= "26.3" && current.parsed < "26.4") {
            // 26.3 alone keeps RenderPipeline in a renderpearl package
            replace("com.mojang.blaze3d.pipeline.RenderPipeline", "com.mojang.renderpearl.api.pipeline.RenderPipeline")
        }
        string(current.parsed >= "26.4") {
            replace("Mth.clamp(", "Math.clamp(")
            // Pipelines are built from parameters, per transparency stage; the translucent particle one is what TRANSLUCENT_PARTICLE was
            replace("RenderSetup.builder(RenderPipelines.TRANSLUCENT_PARTICLE)", "RenderSetup.builder(stage -> RenderPipelines.particle(new RenderPipelines.ParticleParameters(net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant.TRANSLUCENT, stage)))")
            replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.renderer.pipeline.RenderPipelines")
            // The snowball particle type is gone: snowballs use an item particle
            replace("ParticleTypes.ITEM_SNOWBALL : Compat", "Compat.itemParticle(new ItemStack(net.minecraft.world.item.Items.SNOWBALL)) : Compat")
        }
        string(current.parsed >= "26.3") {
            // PoseStack#mulPose(Quaternionf) became rotate
            replace("matrices.mulPose(", "matrices.rotate(")
            replace("matrixStack.mulPose(", "matrixStack.rotate(")
            // Deflections take a power; vanilla hits and attacks use 1
            replace("@Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack) {", "@Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack, net.minecraft.world.phys.Vec3 power) {")
            replace("super.deflect(deflection, deflector, owner, fromAttack)", "super.deflect(deflection, deflector, owner, fromAttack, power)")
            replace("deflection.deflect(this, deflector, this.random);", "deflection.deflect(this, deflector, this.random, power);")
            // Hitting a projectile with a projectile moved out of onHit
            replace("method  = \"onHit\"", "method  = \"onRedirectProjectile\"")
            replace("EntityReference;Z)Z\"", "EntityReference;ZD)Z\"")
            replace("boolean fromAttack, Operation<Boolean> original){", "boolean fromAttack, double power, Operation<Boolean> original){")
            replace("(Projectile)(Object)this, owner, fromAttack);", "(Projectile)(Object)this, owner, fromAttack, power);")
            replace("projectile.deflect(deflection, deflector, EntityReference.of(owner), fromAttack)", "projectile.deflect(deflection, deflector, EntityReference.of(owner), fromAttack, 1.0)")
            // The crumbling overlay argument is gone and the sprite became a UvMapping
            replace("OverlayTexture.NO_OVERLAY, null, color, null, 0)", "OverlayTexture.NO_OVERLAY, null, color, 0)")
            replace("renderType, light, OverlayTexture.NO_OVERLAY, 0, null)", "renderType, light, OverlayTexture.NO_OVERLAY, 0)")
            replace("import net.minecraft.client.renderer.ItemInHandRenderer;", "import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;")
            replace("@Mixin(ItemInHandRenderer.class)", "@Mixin(FirstPersonHandsAndItemsRenderer.class)")
        }
        string(current.parsed >= "1.21.6") {
            // Fabric datagen
            replace("getOrCreateTagBuilder(", "valueLookupBuilder(")
        }
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // Classes that moved packages in 1.21.11 (also covers mixin descriptor strings)
            for (sep in listOf(".", "/")) {
                fun move(from: String, to: String) = replace(from.replace(".", sep), to.replace(".", sep))
                move("net.minecraft.Util;", "net.minecraft.util.Util;")
                move("net.minecraft.client.model.WindChargeModel", "net.minecraft.client.model.object.projectile.WindChargeModel")
                move("net.minecraft.world.entity.animal.Chicken", "net.minecraft.world.entity.animal.chicken.Chicken")
                move("net.minecraft.world.entity.projectile.AbstractArrow", "net.minecraft.world.entity.projectile.arrow.AbstractArrow")
                move("net.minecraft.world.entity.projectile.AbstractHurtingProjectile", "net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile")
                move("net.minecraft.world.entity.projectile.Fireball", "net.minecraft.world.entity.projectile.hurtingprojectile.Fireball")
                move("net.minecraft.world.entity.projectile.Snowball", "net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball")
                move("net.minecraft.world.entity.projectile.ThrownEgg", "net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg")
                move("net.minecraft.world.entity.projectile.ThrowableItemProjectile", "net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile")
                move("net.minecraft.world.entity.projectile.ThrownEnderpearl", "net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl")
                move("net.minecraft.world.entity.projectile.windcharge.", "net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.")
                move("net.minecraft.client.renderer.RenderType;", "net.minecraft.client.renderer.rendertype.RenderType;")
                move("net.minecraft.world.level.GameRules", "net.minecraft.world.level.gamerules.GameRules")
            }
        }
    }
}
