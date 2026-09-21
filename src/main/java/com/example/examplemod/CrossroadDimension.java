package com.example.examplemod;

import org.slf4j.Logger;

import com.example.examplemod.command.CrossroadsCommands;
import com.example.examplemod.network.TravelNetwork;
import com.example.examplemod.item.WispJarData;
import com.example.examplemod.item.WispJarItem;
import com.example.examplemod.guild.ContractDeskBlock;
import com.example.examplemod.guild.GuildDefinitions;
import com.example.examplemod.guild.GuildEvents;
import com.example.examplemod.guild.QuartermasterEntity;
import com.example.examplemod.guild.GuildOutpostGenerator;
import com.example.examplemod.cannon.CannonEntity;
import com.example.examplemod.cannon.CannonItem;
import com.example.examplemod.harvester.HarvesterPhantomEntity;
import com.example.examplemod.harvester.HarvesterPhantomEvents;
import com.example.examplemod.portal.CrossroadCrystalBlockEntity;
import com.example.examplemod.portal.CrossroadsCrystalBlock;
import com.example.examplemod.portal.RealmCrystalManager;
import com.example.examplemod.realm.PocketRealmManager;
import com.example.examplemod.tanuki.TanukiEntity;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(CrossroadDimension.MODID)
public class CrossroadDimension {
        // Define mod id in a common place for everything to reference
        public static final String MODID = "crossroaddimension";
        // Directly reference a slf4j logger
        public static final Logger LOGGER = LogUtils.getLogger();
        // Create a Deferred Register to hold Blocks which will all be registered under the "CrossroadDimension" namespace
        public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
        // Create a Deferred Register to hold Items which will all be registered under the "CrossroadDimension" namespace
        public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
        public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
                DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);
        public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);
        public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
        public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
        public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
        // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "CrossroadDimension" namespace
        public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

        // Creates a new Block with the id "CrossroadDimension:example_block", combining the namespace and path
        public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", p -> p.mapColor(MapColor.STONE));
        // Creates a new BlockItem with the id "CrossroadDimension:example_block", combining the namespace and path
        public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);
        public static final DeferredBlock<Block> CROSSROADS_CRYSTAL = BLOCKS.registerBlock(
                "crossroads_gate",
                CrossroadsCrystalBlock::new,
                properties -> properties.mapColor(MapColor.COLOR_PURPLE).noCollision().lightLevel(state -> 10).strength(-1.0F, 3600000.0F)
        );
        public static final DeferredItem<BlockItem> CROSSROADS_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem("crossroads_gate", CROSSROADS_CRYSTAL);
        public static final DeferredBlock<Block> CONTRACT_DESK = BLOCKS.registerBlock("contract_desk", ContractDeskBlock::new,
                properties -> properties.mapColor(MapColor.WOOD).strength(2.5F).noOcclusion());
        public static final DeferredItem<BlockItem> CONTRACT_DESK_ITEM = ITEMS.registerSimpleBlockItem("contract_desk", CONTRACT_DESK);
        public static final ResourceKey<EntityType<?>> QUARTERMASTER_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(MODID, "quartermaster"));
        public static final DeferredHolder<EntityType<?>, EntityType<QuartermasterEntity>> QUARTERMASTER = ENTITY_TYPES.register("quartermaster",
                () -> EntityType.Builder.of(QuartermasterEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10).build(QUARTERMASTER_KEY));
        public static final ResourceKey<EntityType<?>> CANNON_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(MODID, "cannon"));
        public static final DeferredHolder<EntityType<?>, EntityType<CannonEntity>> CANNON = ENTITY_TYPES.register("cannon",
                () -> EntityType.Builder.of(CannonEntity::new, MobCategory.MISC).sized(1.25F, 1F).clientTrackingRange(10).build(CANNON_KEY));
        public static final ResourceKey<EntityType<?>> HARVESTER_PHANTOM_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(MODID, "harvester_phantom"));
        public static final DeferredHolder<EntityType<?>, EntityType<HarvesterPhantomEntity>> HARVESTER_PHANTOM = ENTITY_TYPES.register(
                "harvester_phantom",
                () -> EntityType.Builder.of(HarvesterPhantomEntity::new, MobCategory.MONSTER)
                        .sized(0.9F, 0.5F)
                        .eyeHeight(0.175F)
                        .passengerAttachments(0.3375F)
                        .ridingOffset(-0.125F)
                        .clientTrackingRange(8)
                        .notInPeaceful()
                        .build(HARVESTER_PHANTOM_KEY));
        public static final ResourceKey<EntityType<?>> TANUKI_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(MODID, "tanuki"));
        public static final DeferredHolder<EntityType<?>, EntityType<TanukiEntity>> TANUKI = ENTITY_TYPES.register(
                "tanuki",
                () -> EntityType.Builder.of(TanukiEntity::new, MobCategory.CREATURE)
                        .sized(0.65F, 1.35F)
                        .eyeHeight(0.95F)
                        .clientTrackingRange(8)
                        .build(TANUKI_KEY));
        public static final DeferredItem<SpawnEggItem> TANUKI_SPAWN_EGG = ITEMS.registerItem(
                "tanuki_spawn_egg",
                SpawnEggItem::new,
                properties -> properties.spawnEgg(TANUKI.get()));
        public static final DeferredItem<SpawnEggItem> VILLAGER_TANUKI_SPAWN_EGG = ITEMS.registerItem(
                "villager_tanuki_spawn_egg",
                SpawnEggItem::new,
                properties -> properties.spawnEgg(TANUKI.get())
                        .component(DataComponents.ENTITY_DATA, TypedEntityData.of(TANUKI.get(), tanukiFormTag("VILLAGER", true))));
        public static final DeferredItem<com.example.examplemod.settlement.ResidencyTokenItem> RESIDENCY_TOKEN = ITEMS.registerItem(
                "residency_token", properties -> new com.example.examplemod.settlement.ResidencyTokenItem(properties.stacksTo(1)));
        public static final DeferredItem<CannonItem> CANNON_ITEM = ITEMS.registerItem("cannon",
                properties -> new CannonItem(CANNON.get(), properties.stacksTo(1)));
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrossroadCrystalBlockEntity>> CROSSROADS_CRYSTAL_BLOCK_ENTITY =
                BLOCK_ENTITY_TYPES.register("crossroads_gate", () -> new BlockEntityType<>(CrossroadCrystalBlockEntity::new, CROSSROADS_CRYSTAL.get()));

        // Creates a new food item with the id "CrossroadDimension:example_id", nutrition 1 and saturation 2
        public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", p -> p.food(new FoodProperties.Builder()
                .alwaysEdible().nutrition(1).saturationModifier(2f).build()));
        public static final DeferredHolder<DataComponentType<?>, DataComponentType<WispJarData>> WISP_JAR_DATA =
                DATA_COMPONENT_TYPES.register("wisp_jar_data", () -> DataComponentType.<WispJarData>builder()
                        .persistent(WispJarData.CODEC)
                        .networkSynchronized(WispJarData.STREAM_CODEC)
                        .build());
        public static final DeferredItem<WispJarItem> WISP_JAR = ITEMS.registerItem(
                "wisp_jar",
                WispJarItem::new,
                properties -> properties.durability(100)
                        .component(WISP_JAR_DATA.get(), WispJarData.EMPTY));
        public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WISP_BREADCRUMB_PARTICLE =
                PARTICLE_TYPES.register("wisp_breadcrumb", () -> new SimpleParticleType(false));
        public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_IDLE_LOOP = registerSound("crystal_idle_loop");
        public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_REFORM = registerSound("crystal_reform");
        public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_SLAM = registerSound("crystal_slam");
        public static final DeferredHolder<SoundEvent, SoundEvent> WISP_ATTUNEMENT = registerSound("wisp_attunement");
        public static final DeferredHolder<SoundEvent, SoundEvent> TANUKI_POOF = registerSound("entity.tanuki.poof");

          // Creates a creative tab with the id "CrossroadDimension:example_tab" for the example item, that is placed after the combat tab
        public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.CrossroadDimension")) //The language key for the title of your CreativeModeTab
                .withTabsBefore(CreativeModeTabs.COMBAT)
                .icon(() -> EXAMPLE_ITEM.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                        output.accept(EXAMPLE_ITEM.get()); // Add the example item to the tab. For your own tabs, this method is preferred over the event
                        output.accept(WISP_JAR.get());
                        output.accept(CANNON_ITEM.get());
                        output.accept(TANUKI_SPAWN_EGG.get());
                        output.accept(VILLAGER_TANUKI_SPAWN_EGG.get());
                }).build());

        // The constructor for the mod class is the first code that is run when your mod is loaded.
        // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
        public CrossroadDimension(IEventBus modEventBus, ModContainer modContainer) {
                modEventBus.addListener(TravelNetwork::register);

                // Register the Deferred Register to the mod event bus so blocks get registered
                BLOCKS.register(modEventBus);
                // Register the Deferred Register to the mod event bus so items get registered
                DATA_COMPONENT_TYPES.register(modEventBus);
                ITEMS.register(modEventBus);
                PARTICLE_TYPES.register(modEventBus);
                SOUND_EVENTS.register(modEventBus);
                BLOCK_ENTITY_TYPES.register(modEventBus);
                ENTITY_TYPES.register(modEventBus);
                // Register the Deferred Register to the mod event bus so tabs get registered
                CREATIVE_MODE_TABS.register(modEventBus);

                // Register ourselves for server and other game events we are interested in.
                // Note that this is necessary if and only if we want *this* class (CrossroadDimension) to respond directly to events.
                // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
                NeoForge.EVENT_BUS.register(this);
                NeoForge.EVENT_BUS.register(new GuildEvents());
                NeoForge.EVENT_BUS.register(new GuildOutpostGenerator());
                NeoForge.EVENT_BUS.register(new CrossroadsCommands());
                NeoForge.EVENT_BUS.register(new com.example.examplemod.encounter.EncounterEvents());
                NeoForge.EVENT_BUS.register(new com.example.examplemod.settlement.ResidentHomeEvents());
                net.minecraft.world.level.timers.TimerCallbacks.SERVER_CALLBACKS.register(
                        Identifier.fromNamespaceAndPath(MODID,"resident_move_in"), com.example.examplemod.settlement.MoveInCallback.CODEC);
                net.minecraft.world.level.timers.TimerCallbacks.SERVER_CALLBACKS.register(
                        Identifier.fromNamespaceAndPath(MODID,"partner_upgrade"), com.example.examplemod.settlement.PartnerUpgradeCallback.CODEC);
                NeoForge.EVENT_BUS.register(new HarvesterPhantomEvents());

                // Register the item to a creative tab
                modEventBus.addListener(this::addCreative);
                modEventBus.addListener(this::registerEntityAttributes);

                // Register our mod's ModConfigSpec so that FML can create and load the config file for us
                modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        }

        private void registerEntityAttributes(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
                event.put(QUARTERMASTER.get(), net.minecraft.world.entity.Mob.createMobAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 20.0)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.5)
                        .build());
                event.put(HARVESTER_PHANTOM.get(), Monster.createMonsterAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 30.0)
                        .build());
                event.put(TANUKI.get(), net.minecraft.world.entity.Mob.createMobAttributes()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 12.0)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.28)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 24.0)
                        .build());
        }

        // Add the example block item to the building blocks tab
        private void addCreative(BuildCreativeModeTabContentsEvent event) {
                if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                event.accept(EXAMPLE_BLOCK_ITEM);
                event.accept(CROSSROADS_CRYSTAL_ITEM);
                event.accept(CONTRACT_DESK_ITEM);
                }
                if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                event.accept(TANUKI_SPAWN_EGG);
                event.accept(VILLAGER_TANUKI_SPAWN_EGG);
                }
        }

        @SubscribeEvent
        public void onServerStarted(ServerStartedEvent event) {
                new PocketRealmManager().initialize(event.getServer());
                new RealmCrystalManager().initialize(event.getServer());
                GuildDefinitions.load();
        }

        @SubscribeEvent
        public void onEntityMount(EntityMountEvent event) {
                if (!event.getLevel().isClientSide() && event.isDismounting()
                        && event.getEntityBeingMounted() instanceof CannonEntity cannon
                        && !cannon.canPassengerDismount()) event.setCanceled(true);
        }

        private static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
                return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(
                        Identifier.fromNamespaceAndPath(MODID, name)));
        }

        private static CompoundTag tanukiFormTag(String form, boolean magical) {
                CompoundTag tag = new CompoundTag();
                tag.putString("TanukiForm", form);
                tag.putBoolean("MagicalTanuki", magical);
                return tag;
        }
}
