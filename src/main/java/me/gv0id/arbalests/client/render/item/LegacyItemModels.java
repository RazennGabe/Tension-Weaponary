package me.gv0id.arbalests.client.render.item;

//? if <1.21.4 {
/*import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.property.bool.CopperDiscChargedProperty;
import me.gv0id.arbalests.client.property.bool.CopperDiscCosmicProperty;
import me.gv0id.arbalests.client.property.bool.CosmicBakedProperty;
import me.gv0id.arbalests.client.property.bool.DeadbeatCrossbowChargedProperty;
import me.gv0id.arbalests.client.property.bool.DeadbeatCrossbowChargingProperty;
import me.gv0id.arbalests.client.property.numeric.DeadbeatCrossbowPullProperty;
import me.gv0id.arbalests.client.property.select.CopperDiscProjectileVariationTypeProperty;
import me.gv0id.arbalests.client.property.select.CopperDiscSecondProjectileVariationTypeProperty;
import me.gv0id.arbalests.client.property.select.CopperDiscThirdProjectileVariationTypeProperty;
import me.gv0id.arbalests.client.property.select.CopperDiscVariationTypeProperty;
import me.gv0id.arbalests.client.property.select.DeadbeatCrossbowChargeTypeProperty;
import me.gv0id.arbalests.client.property.select.DeadbeatCrossbowSecondChargeTypeProperty;
import me.gv0id.arbalests.client.property.select.DeadbeatCrossbowThirdChargeTypeProperty;
import me.gv0id.arbalests.client.render.item.tint.MainChargePotionTintSource;
import me.gv0id.arbalests.client.render.item.tint.SecondChargePotionTintSource;
import me.gv0id.arbalests.client.render.item.tint.ThirdChargePotionTintSource;
import me.gv0id.arbalests.item.ModItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/// Minecraft 1.21.1 has no item model definitions (`assets/<ns>/items/*.json`, added in 1.21.4) and its override
/// system cannot stack the crossbow's independent layers. On 1.21.1 this reads the same generated definitions the
/// newer versions use, evaluates them for a stack and draws the chosen layer models, so all versions share one source.
public final class LegacyItemModels {
    private LegacyItemModels() {
    }

    /// Looks up a baked standalone model by model id (e.g. `arbalests:item/copper_disc`). Set by the loader.
    public static Function<ResourceLocation, @Nullable BakedModel> modelLookup = id -> null;

    private static volatile Map<Item, Node> definitions = Map.of();

    // The entity/level a stack is being drawn for; ItemRenderer#render itself does not receive them.
    private static @Nullable ItemStack lastStack;
    private static @Nullable LivingEntity lastEntity;
    private static @Nullable ClientLevel lastLevel;
    private static int lastSeed;

    private static List<Item> items() {
        return List.of(ModItems.DEADBEAT_CROSSBOW, ModItems.COPPER_DISC);
    }

    /// Reads this mod's item definitions; returns every model they use so the loader can load them as extra models.
    public static Set<ResourceLocation> reload(ResourceManager resources) {
        Map<Item, Node> parsed = new HashMap<>();
        Set<ResourceLocation> models = new HashSet<>();
        for (Item item : items()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            ResourceLocation file = id.withPath(path -> "items/" + path + ".json");
            resources.getResource(file).ifPresent(resource -> {
                try (Reader reader = resource.openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    parsed.put(item, parse(json.getAsJsonObject("model"), models));
                } catch (Exception e) {
                    Arbalests.LOGGER.error("Could not read item model definition {}", file, e);
                }
            });
        }
        definitions = parsed;
        return models;
    }

    public static void capture(ItemStack stack, @Nullable Level level, @Nullable LivingEntity entity, int seed) {
        lastStack = stack;
        lastEntity = entity;
        lastLevel = level instanceof ClientLevel clientLevel ? clientLevel : null;
        lastSeed = seed;
    }

    /// Draws the stack from its definition. Returns false when the item has none (vanilla rendering then runs).
    public static boolean render(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack poseStack,
                                 MultiBufferSource buffers, int light, int overlay) {
        Node definition = definitions.get(stack.getItem());
        if (definition == null) return false;

        boolean captured = stack == lastStack;
        Context ctx = new Context(stack, captured ? lastLevel : null, captured ? lastEntity : null, captured ? lastSeed : 0, context);
        List<Layer> layers = new ArrayList<>();
        definition.collect(ctx, -1, layers);
        if (layers.isEmpty()) return false;

        // Same rule as CompositeItemModelMixin: an enchanted Deadbeat Crossbow only glints on its body layer.
        boolean bodyOnlyGlint = stack.is(ModItems.DEADBEAT_CROSSBOW);
        RandomSource random = RandomSource.create();
        for (Layer layer : layers) {
            BakedModel model = modelLookup.apply(layer.model());
            if (model == null) continue;
            boolean glint = stack.hasFoil() && (!bodyOnlyGlint || layer.compositeIndex() == 1);
            poseStack.pushPose();
            model.getTransforms().getTransform(context).apply(leftHand, poseStack);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            VertexConsumer consumer =
                    //? if >=1.21.2 {
                    ItemRenderer.getFoilBuffer(buffers,
                    //?} else {
                    /^ItemRenderer.getFoilBufferDirect(buffers,
                    ^///?} 
                    //? if >=1.21.2 {
                    ItemBlockRenderTypes.getRenderType(stack)
                    //?} else {
                    /^ItemBlockRenderTypes.getRenderType(stack, true)
                    ^///?}
                    , true, glint);
            for (Direction direction : Direction.values()) {
                random.setSeed(42L);
                drawQuads(poseStack, consumer, model.getQuads(null, direction, random), layer.tints(), light, overlay);
            }
            random.setSeed(42L);
            drawQuads(poseStack, consumer, model.getQuads(null, null, random), layer.tints(), light, overlay);
            poseStack.popPose();
        }
        return true;
    }

    private static void drawQuads(PoseStack poseStack, VertexConsumer consumer, List<BakedQuad> quads, int[] tints, int light, int overlay) {
        PoseStack.Pose pose = poseStack.last();
        for (BakedQuad quad : quads) {
            int color = quad.isTinted() && quad.getTintIndex() < tints.length ? tints[quad.getTintIndex()] : -1;
            consumer.putBulkData(pose, quad, ARGB.red(color) / 255.0F, ARGB.green(color) / 255.0F,
                    ARGB.blue(color) / 255.0F, ARGB.alpha(color) / 255.0F, light, overlay);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Definition tree (the subset of 1.21.4's item model types this mod's definitions use)

    private record Context(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext display) {
    }

    private record Layer(ResourceLocation model, int[] tints, int compositeIndex) {
    }

    private interface Node {
        void collect(Context ctx, int compositeIndex, List<Layer> out);
    }

    private interface Tint {
        int color(Context ctx);
    }

    private static Node parse(JsonObject json, Set<ResourceLocation> models) {
        String type = json.get("type").getAsString();
        switch (type) {
            case "minecraft:model": {
                ResourceLocation model = ResourceLocation.parse(json.get("model").getAsString());
                models.add(model);
                List<Tint> tints = new ArrayList<>();
                if (json.has("tints")) {
                    for (JsonElement tint : json.getAsJsonArray("tints")) tints.add(parseTint(tint.getAsJsonObject()));
                }
                return (ctx, index, out) -> {
                    int[] colors = new int[tints.size()];
                    for (int i = 0; i < colors.length; i++) colors[i] = tints.get(i).color(ctx);
                    out.add(new Layer(model, colors, index));
                };
            }
            case "minecraft:composite": {
                List<Node> children = new ArrayList<>();
                for (JsonElement child : json.getAsJsonArray("models")) children.add(parse(child.getAsJsonObject(), models));
                return (ctx, index, out) -> {
                    for (int i = 0; i < children.size(); i++) children.get(i).collect(ctx, i, out);
                };
            }
            case "minecraft:select": {
                Function<Context, String> property = selectProperty(json.get("property").getAsString());
                Map<String, Node> cases = new HashMap<>();
                for (JsonElement element : json.getAsJsonArray("cases")) {
                    JsonObject entry = element.getAsJsonObject();
                    Node model = parse(entry.getAsJsonObject("model"), models);
                    JsonElement when = entry.get("when");
                    if (when.isJsonArray()) {
                        for (JsonElement value : when.getAsJsonArray()) cases.put(value.getAsString(), model);
                    } else {
                        cases.put(when.getAsString(), model);
                    }
                }
                Node fallback = json.has("fallback") ? parse(json.getAsJsonObject("fallback"), models) : null;
                return (ctx, index, out) -> {
                    Node chosen = cases.getOrDefault(property.apply(ctx), fallback);
                    if (chosen != null) chosen.collect(ctx, index, out);
                };
            }
            case "minecraft:condition": {
                ConditionProperty property = conditionProperty(json.get("property").getAsString());
                Node onTrue = parse(json.getAsJsonObject("on_true"), models);
                Node onFalse = parse(json.getAsJsonObject("on_false"), models);
                return (ctx, index, out) -> (property.test(ctx) ? onTrue : onFalse).collect(ctx, index, out);
            }
            case "minecraft:range_dispatch": {
                NumericProperty property = numericProperty(json.get("property").getAsString());
                float scale = json.has("scale") ? json.get("scale").getAsFloat() : 1.0F;
                JsonArray entries = json.getAsJsonArray("entries");
                float[] thresholds = new float[entries.size()];
                Node[] nodes = new Node[entries.size()];
                for (int i = 0; i < entries.size(); i++) {
                    JsonObject entry = entries.get(i).getAsJsonObject();
                    thresholds[i] = entry.get("threshold").getAsFloat();
                    nodes[i] = parse(entry.getAsJsonObject("model"), models);
                }
                Node fallback = json.has("fallback") ? parse(json.getAsJsonObject("fallback"), models) : null;
                return (ctx, index, out) -> {
                    float value = property.get(ctx) * scale;
                    Node chosen = fallback;
                    float best = Float.NEGATIVE_INFINITY;
                    for (int i = 0; i < thresholds.length; i++) {
                        if (thresholds[i] <= value && thresholds[i] >= best) {
                            best = thresholds[i];
                            chosen = nodes[i];
                        }
                    }
                    if (chosen != null) chosen.collect(ctx, index, out);
                };
            }
            case "minecraft:empty":
                return (ctx, index, out) -> {
                };
            default:
                throw new IllegalArgumentException("Unsupported item model type " + type);
        }
    }

    private interface ConditionProperty {
        boolean test(Context ctx);
    }

    private interface NumericProperty {
        float get(Context ctx);
    }

    private static Function<Context, String> selectProperty(String id) {
        return switch (id) {
            case "arbalests:deadbeat_crossbow/charge_type" -> select(new DeadbeatCrossbowChargeTypeProperty()::get);
            case "arbalests:deadbeat_crossbow/second_charge_type" -> select(new DeadbeatCrossbowSecondChargeTypeProperty()::get);
            case "arbalests:deadbeat_crossbow/third_charge_type" -> select(new DeadbeatCrossbowThirdChargeTypeProperty()::get);
            case "arbalests:copper_disc/music" -> select(new CopperDiscVariationTypeProperty()::get);
            case "arbalests:deadbeat_crossbow/copper_disc_music" -> select(new CopperDiscProjectileVariationTypeProperty()::get);
            case "arbalests:deadbeat_crossbow/copper_disc_second_music" -> select(new CopperDiscSecondProjectileVariationTypeProperty()::get);
            case "arbalests:deadbeat_crossbow/copper_disc_third_music" -> select(new CopperDiscThirdProjectileVariationTypeProperty()::get);
            default -> throw new IllegalArgumentException("Unknown select property " + id);
        };
    }

    private interface SelectGetter {
        StringRepresentable get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext display);
    }

    private static Function<Context, String> select(SelectGetter getter) {
        return ctx -> getter.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed(), ctx.display()).getSerializedName();
    }

    private static ConditionProperty conditionProperty(String id) {
        return switch (id) {
            case "arbalests:deadbeat_crossbow/charging" -> {
                DeadbeatCrossbowChargingProperty property = new DeadbeatCrossbowChargingProperty();
                yield ctx -> property.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed(), ctx.display());
            }
            case "arbalests:deadbeat_crossbow/charged" -> {
                DeadbeatCrossbowChargedProperty property = new DeadbeatCrossbowChargedProperty();
                yield ctx -> property.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed(), ctx.display());
            }
            case "arbalests:copper_disc/cosmic" -> {
                CopperDiscCosmicProperty property = new CopperDiscCosmicProperty();
                yield ctx -> property.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed(), ctx.display());
            }
            case "arbalests:cosmic_baked" -> ctx -> CosmicBakedProperty.baked();
            case "arbalests:copper_disc/revengeful" -> ctx -> me.gv0id.arbalests.entity.projectile.CosmicDiscs.isRevengeful(ctx.stack());
            case "arbalests:copper_disc/charged" -> {
                CopperDiscChargedProperty property = new CopperDiscChargedProperty();
                yield ctx -> property.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed(), ctx.display());
            }
            default -> throw new IllegalArgumentException("Unknown condition property " + id);
        };
    }

    private static NumericProperty numericProperty(String id) {
        if (id.equals("arbalests:deadbeat_crossbow/pull")) {
            DeadbeatCrossbowPullProperty property = new DeadbeatCrossbowPullProperty();
            return ctx -> property.get(ctx.stack(), ctx.level(), ctx.entity(), ctx.seed());
        }
        throw new IllegalArgumentException("Unknown numeric property " + id);
    }

    private static Tint parseTint(JsonObject json) {
        String type = json.get("type").getAsString();
        int fallback = json.has("default") ? json.get("default").getAsInt() : -1;
        return switch (type) {
            case "arbalests:main_charge_potion" -> {
                MainChargePotionTintSource source = new MainChargePotionTintSource(fallback);
                yield ctx -> source.calculate(ctx.stack(), ctx.level(), ctx.entity());
            }
            case "arbalests:second_charge_potion" -> {
                SecondChargePotionTintSource source = new SecondChargePotionTintSource(fallback);
                yield ctx -> source.calculate(ctx.stack(), ctx.level(), ctx.entity());
            }
            case "arbalests:third_charge_potion" -> {
                ThirdChargePotionTintSource source = new ThirdChargePotionTintSource(fallback);
                yield ctx -> source.calculate(ctx.stack(), ctx.level(), ctx.entity());
            }
            case "minecraft:constant" -> {
                int value = ARGB.opaque(json.get("value").getAsInt());
                yield ctx -> value;
            }
            default -> throw new IllegalArgumentException("Unknown tint source " + type);
        };
    }
}
*///?}
