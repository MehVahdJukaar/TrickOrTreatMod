package net.mehvahdjukaar.hauntedharvest.reg;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.mehvahdjukaar.hauntedharvest.HauntedHarvest;
import net.mehvahdjukaar.hauntedharvest.blocks.PumpkinType;
import net.mehvahdjukaar.hauntedharvest.client.CarvedPumpkinSpecialRenderer;
import net.mehvahdjukaar.hauntedharvest.client.HalloweenMaskLayer;
import net.mehvahdjukaar.hauntedharvest.client.CarvedPumpkinTileRenderer;
import net.mehvahdjukaar.hauntedharvest.client.SeasonConfigOverlay;
import net.mehvahdjukaar.hauntedharvest.client.SplatteredEggRenderer;
import net.mehvahdjukaar.hauntedharvest.client.model.CarvedPumpkinBlockModel;
import net.mehvahdjukaar.hauntedharvest.client.model.HalloweenMaskModel;
import net.mehvahdjukaar.hauntedharvest.client.screens.CarvingTooltipComponent;
import net.mehvahdjukaar.hauntedharvest.client.screens.PumpkinShowcaseWidget;
import net.mehvahdjukaar.hauntedharvest.entity.ICustomPumpkinHolder;
import net.mehvahdjukaar.hauntedharvest.integration.CompatHandler;
import net.mehvahdjukaar.hauntedharvest.integration.PolytoneCompat;
import net.mehvahdjukaar.hauntedharvest.items.components.PumpkinCarvingData;
import net.mehvahdjukaar.moonlight.api.client.ExtraEntityRenderDataKey;
import net.mehvahdjukaar.moonlight.api.misc.EventCalled;
import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.particle.HeartParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.SnowGolemRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public class ClientRegistry {

    public static final ModelLayerLocation VILLAGER_MASK = loc("villager_mask");

    public static final SpriteId PUMPKIN_HIGHLIGHT = blockSprite(HauntedHarvest.res("block/pumpkin_highlight"));
    public static final SpriteId PUMPKIN = blockSprite(Identifier.parse("block/pumpkin_side"));
    public static final SpriteId CARVING_OUTLINE = blockSprite(HauntedHarvest.res("block/carving_grid"));

    public static final Identifier OUTLINE_SPRITE = HauntedHarvest.res("outline");

    private static final Map<PumpkinType, SpriteId[]> PUMPKIN_SPRITES = new Object2ObjectOpenHashMap<>();

    public static final RenderPipeline BLUR_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(HauntedHarvest.res("pipeline/blur"))
            .withVertexShader("core/position_tex")
            .withFragmentShader(HauntedHarvest.res("core/blur"))
            .withSampler("Sampler0")
            .withCull(false)
            .withDepthStencilState(Optional.empty())
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .build();

    public static final Function<Identifier, RenderType> BLUR = Util.memoize(texture ->
            RenderType.create("hauntedharvest_blur", RenderSetup.builder(BLUR_PIPELINE)
                    .withTexture("Sampler0", texture)
                    .createRenderSetup()));

    public static final ExtraEntityRenderDataKey<ItemStackRenderState> CUSTOM_PUMPKIN = ExtraEntityRenderDataKey.create(HauntedHarvest.res("custom_pumpkin"));


    public static SpriteId blockSprite(Identifier texture) {
        return new SpriteId(TextureAtlas.LOCATION_BLOCKS, texture);
    }

    public static TextureAtlasSprite sprite(SpriteId id) {
        return Minecraft.getInstance().getAtlasManager().get(id);
    }

    public static SpriteId getSprite(PumpkinType type, int ordinal) {
        var m = PUMPKIN_SPRITES.get(type);
        if (m != null) return m[ordinal];
        else {
            throw new NullPointerException();
        }
    }

    private static ModelLayerLocation loc(String name) {
        return new ModelLayerLocation(HauntedHarvest.res(name), name);
    }

    public static void init() {
        ClientHelper.addEntityRenderersRegistration(ClientRegistry::registerEntityRenderers);
        ClientHelper.addParticleRegistration(ClientRegistry::registerParticles);
        ClientHelper.addBlockModelRegistration(ClientRegistry::registerBlockModels);
        ClientHelper.addSpecialModelRegistration(ClientRegistry::registerSpecialModels);
        ClientHelper.addBlockEntityRenderersRegistration(ClientRegistry::registerBlockEntityRenderers);
        ClientHelper.addTooltipComponentRegistration(ClientRegistry::registerTooltipComponent);
        ClientHelper.addModelLayerRegistration(ClientRegistry::registerModelLayers);
        ClientHelper.addEntityRenderDataRegistration(ClientRegistry::registerEntityRenderData);
        ClientHelper.addClientSetup(ClientRegistry::setup);
        ClientHelper.addRenderPipelineRegistration(e -> e.register(BLUR_PIPELINE));
        SeasonConfigOverlay.register();
        PumpkinShowcaseWidget.register();
        if (CompatHandler.POLYTONE_INSTALLED) PolytoneCompat.setupClient();
    }


    public static void setup() {
        for (var t : PumpkinType.REGISTRY) {
            SpriteId shade = blockSprite(HauntedHarvest.res("block/" + t.getTextureKey() + "_shade"));
            SpriteId background = blockSprite(HauntedHarvest.res("block/" + t.getTextureKey() + "_background"));
            PUMPKIN_SPRITES.put(t, new SpriteId[]{PUMPKIN, shade, background, PUMPKIN_HIGHLIGHT});
        }
    }

    @EventCalled
    private static void registerModelLayers(ClientHelper.ModelLayerEvent event) {
        event.register(VILLAGER_MASK, HalloweenMaskModel::createMesh);
    }

    @EventCalled
    private static void registerParticles(ClientHelper.ParticleEvent event) {
        event.register(ModRegistry.SPOOKED_PARTICLE.get(), HeartParticle.AngryVillagerProvider::new);
    }

    @EventCalled
    private static void registerEntityRenderers(ClientHelper.EntityRendererEvent event) {
        event.register(ModRegistry.SPLATTERED_EGG_ENTITY.get(), SplatteredEggRenderer::new);
    }

    @EventCalled
    private static void registerEntityRenderData(ClientHelper.EntityRenderDataEvent event) {
        event.register(Villager.class, VillagerRenderState.class, HalloweenMaskLayer.MASK_TEXTURE, HalloweenMaskLayer::getMaskTexture);
        event.register(Villager.class, VillagerRenderState.class, HalloweenMaskLayer.CONVERTING, HalloweenMaskLayer::isConverting);
        event.register(SnowGolem.class, SnowGolemRenderState.class, CUSTOM_PUMPKIN, ClientRegistry::extractCustomPumpkin);
    }

    @Nullable
    private static ItemStackRenderState extractCustomPumpkin(SnowGolem golem, SnowGolemRenderState state, float partialTicks) {
        if (golem instanceof ICustomPumpkinHolder cp) {
            ItemStack stack = cp.hauntedharvest$getCustomPumpkin();
            if (!stack.isEmpty()) {
                ItemStackRenderState pumpkin = new ItemStackRenderState();
                Minecraft.getInstance().getItemModelResolver().updateForLiving(pumpkin, stack, ItemDisplayContext.HEAD, golem);
                return pumpkin;
            }
        }
        return null;
    }


    @EventCalled
    private static void registerTooltipComponent(ClientHelper.TooltipComponentEvent event) {
        event.register(PumpkinCarvingData.class, CarvingTooltipComponent::new);
    }

    @EventCalled
    private static void registerBlockEntityRenderers(ClientHelper.BlockEntityRendererEvent event) {
        event.register(ModRegistry.MOD_CARVED_PUMPKIN_TILE.get(), CarvedPumpkinTileRenderer::new);
    }

    @EventCalled
    private static void registerBlockModels(ClientHelper.BlockModelEvent event) {
        event.register(HauntedHarvest.res("carved_pumpkin"), CarvedPumpkinBlockModel.Unbaked.CODEC);
    }

    @EventCalled
    private static void registerSpecialModels(ClientHelper.SpecialModelEvent event) {
        event.register(HauntedHarvest.res("pumpkin_carving"), CarvedPumpkinSpecialRenderer.Unbaked.CODEC);
    }
}
