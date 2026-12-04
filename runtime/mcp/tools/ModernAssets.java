import java.awt.Graphics2D;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Give Minecraft 1.8.9 the look of 26.3. Copies every texture of a 26.3 client.jar that has a 1.8.9
 * counterpart, under its 1.8.9 name, and builds the atlases 1.8.9 draws its GUI from (widgets.png,
 * icons.png, the container backgrounds, ...) out of the separate 26.3 sprites. A texture with no 26.3
 * counterpart, or whose model changed since 1.8.9, is left out, so the game keeps the 1.8.9 one.
 *
 * Run from the MCP root, again whenever client.jar changes:
 *     java runtime\mcp\tools\ModernAssets.java client.jar jars\versions\1.8.9\1.8.9.jar src\minecraft\assets\minecraft
 * It deletes <output>\textures first: everything in it comes from this tool.
 */
public class ModernAssets
{
    private static final String TEXTURE_ROOT = "assets/minecraft/textures";
    /** 26.3 water textures are gray and tinted at run time; 1.8.9 expects them blue, so they get the default water color. */
    private static final int WATER_COLOR = 0x3F76E4;
    /** The panel gray of every container background, painted over the 26.3 slots 1.8.9 has no use for. */
    private static final int PANEL_COLOR = 0xFFC6C6C6;
    /** The 1.8.9 GUI atlases are 256 x 256. */
    private static final int ATLAS_SIZE = 256;

    /**
     * 1.8.9 texture = its 26.3 counterpart, paths under textures/ without ".png". A 1.8.9 block or item
     * that is not listed keeps its name (blocks/x = block/x, items/x = item/x, wheat_stage_0 =
     * wheat_stage0); anything else is only copied when listed. Mobs are listed only when the 26.3 texture has the 1.8.9 layout (compared
     * side by side); villagers, pigmen, cows, pigs, horses, bats, rabbits, ghasts, the dragon, boats,
     * minecarts, arrows, chests, beds, signs and banners changed and keep the 1.8.9 textures.
     */
    private static final String TEXTURE_TABLE = """
        blocks/anvil_base = block/anvil
        blocks/anvil_top_damaged_0 = block/anvil_top
        blocks/anvil_top_damaged_1 = block/chipped_anvil_top
        blocks/anvil_top_damaged_2 = block/damaged_anvil_top
        blocks/brick = block/bricks
        blocks/cobblestone_mossy = block/mossy_cobblestone
        blocks/command_block = block/command_block_side
        blocks/comparator_off = block/comparator
        blocks/deadbush = block/dead_bush
        blocks/dirt_podzol_side = block/podzol_side
        blocks/dirt_podzol_top = block/podzol_top
        blocks/dispenser_front_horizontal = block/dispenser_front
        blocks/door_acacia_lower = block/acacia_door_bottom
        blocks/door_acacia_upper = block/acacia_door_top
        blocks/door_birch_lower = block/birch_door_bottom
        blocks/door_birch_upper = block/birch_door_top
        blocks/door_dark_oak_lower = block/dark_oak_door_bottom
        blocks/door_dark_oak_upper = block/dark_oak_door_top
        blocks/door_iron_lower = block/iron_door_bottom
        blocks/door_iron_upper = block/iron_door_top
        blocks/door_jungle_lower = block/jungle_door_bottom
        blocks/door_jungle_upper = block/jungle_door_top
        blocks/door_spruce_lower = block/spruce_door_bottom
        blocks/door_spruce_upper = block/spruce_door_top
        blocks/door_wood_lower = block/oak_door_bottom
        blocks/door_wood_upper = block/oak_door_top
        blocks/double_plant_fern_bottom = block/large_fern_bottom
        blocks/double_plant_fern_top = block/large_fern_top
        blocks/double_plant_grass_bottom = block/tall_grass_bottom
        blocks/double_plant_grass_top = block/tall_grass_top
        blocks/double_plant_paeonia_bottom = block/peony_bottom
        blocks/double_plant_paeonia_top = block/peony_top
        blocks/double_plant_rose_bottom = block/rose_bush_bottom
        blocks/double_plant_rose_top = block/rose_bush_top
        blocks/double_plant_sunflower_back = block/sunflower_back
        blocks/double_plant_sunflower_bottom = block/sunflower_bottom
        blocks/double_plant_sunflower_front = block/sunflower_front
        blocks/double_plant_sunflower_top = block/sunflower_top
        blocks/double_plant_syringa_bottom = block/lilac_bottom
        blocks/double_plant_syringa_top = block/lilac_top
        blocks/dropper_front_horizontal = block/dropper_front
        blocks/endframe_eye = block/end_portal_frame_eye
        blocks/endframe_side = block/end_portal_frame_side
        blocks/endframe_top = block/end_portal_frame_top
        blocks/farmland_dry = block/farmland
        blocks/farmland_wet = block/farmland_moist
        blocks/fire_layer_0 = block/fire_0
        blocks/fire_layer_1 = block/fire_1
        blocks/flower_allium = block/allium
        blocks/flower_blue_orchid = block/blue_orchid
        blocks/flower_dandelion = block/dandelion
        blocks/flower_houstonia = block/azure_bluet
        blocks/flower_oxeye_daisy = block/oxeye_daisy
        blocks/flower_rose = block/poppy
        blocks/flower_tulip_orange = block/orange_tulip
        blocks/flower_tulip_pink = block/pink_tulip
        blocks/flower_tulip_red = block/red_tulip
        blocks/flower_tulip_white = block/white_tulip
        blocks/furnace_front_off = block/furnace_front
        blocks/glass_black = block/black_stained_glass
        blocks/glass_blue = block/blue_stained_glass
        blocks/glass_brown = block/brown_stained_glass
        blocks/glass_cyan = block/cyan_stained_glass
        blocks/glass_gray = block/gray_stained_glass
        blocks/glass_green = block/green_stained_glass
        blocks/glass_light_blue = block/light_blue_stained_glass
        blocks/glass_lime = block/lime_stained_glass
        blocks/glass_magenta = block/magenta_stained_glass
        blocks/glass_orange = block/orange_stained_glass
        blocks/glass_pink = block/pink_stained_glass
        blocks/glass_purple = block/purple_stained_glass
        blocks/glass_red = block/red_stained_glass
        blocks/glass_silver = block/light_gray_stained_glass
        blocks/glass_white = block/white_stained_glass
        blocks/glass_yellow = block/yellow_stained_glass
        blocks/glass_pane_top_black = block/black_stained_glass_pane_top
        blocks/glass_pane_top_blue = block/blue_stained_glass_pane_top
        blocks/glass_pane_top_brown = block/brown_stained_glass_pane_top
        blocks/glass_pane_top_cyan = block/cyan_stained_glass_pane_top
        blocks/glass_pane_top_gray = block/gray_stained_glass_pane_top
        blocks/glass_pane_top_green = block/green_stained_glass_pane_top
        blocks/glass_pane_top_light_blue = block/light_blue_stained_glass_pane_top
        blocks/glass_pane_top_lime = block/lime_stained_glass_pane_top
        blocks/glass_pane_top_magenta = block/magenta_stained_glass_pane_top
        blocks/glass_pane_top_orange = block/orange_stained_glass_pane_top
        blocks/glass_pane_top_pink = block/pink_stained_glass_pane_top
        blocks/glass_pane_top_purple = block/purple_stained_glass_pane_top
        blocks/glass_pane_top_red = block/red_stained_glass_pane_top
        blocks/glass_pane_top_silver = block/light_gray_stained_glass_pane_top
        blocks/glass_pane_top_white = block/white_stained_glass_pane_top
        blocks/glass_pane_top_yellow = block/yellow_stained_glass_pane_top
        blocks/grass_side = block/grass_block_side
        blocks/grass_side_overlay = block/grass_block_side_overlay
        blocks/grass_side_snowed = block/grass_block_snow
        blocks/grass_top = block/grass_block_top
        blocks/hardened_clay = block/terracotta
        blocks/hardened_clay_stained_black = block/black_terracotta
        blocks/hardened_clay_stained_blue = block/blue_terracotta
        blocks/hardened_clay_stained_brown = block/brown_terracotta
        blocks/hardened_clay_stained_cyan = block/cyan_terracotta
        blocks/hardened_clay_stained_gray = block/gray_terracotta
        blocks/hardened_clay_stained_green = block/green_terracotta
        blocks/hardened_clay_stained_light_blue = block/light_blue_terracotta
        blocks/hardened_clay_stained_lime = block/lime_terracotta
        blocks/hardened_clay_stained_magenta = block/magenta_terracotta
        blocks/hardened_clay_stained_orange = block/orange_terracotta
        blocks/hardened_clay_stained_pink = block/pink_terracotta
        blocks/hardened_clay_stained_purple = block/purple_terracotta
        blocks/hardened_clay_stained_red = block/red_terracotta
        blocks/hardened_clay_stained_silver = block/light_gray_terracotta
        blocks/hardened_clay_stained_white = block/white_terracotta
        blocks/hardened_clay_stained_yellow = block/yellow_terracotta
        blocks/ice_packed = block/packed_ice
        blocks/itemframe_background = block/item_frame
        blocks/leaves_acacia = block/acacia_leaves
        blocks/leaves_big_oak = block/dark_oak_leaves
        blocks/leaves_birch = block/birch_leaves
        blocks/leaves_jungle = block/jungle_leaves
        blocks/leaves_oak = block/oak_leaves
        blocks/leaves_spruce = block/spruce_leaves
        blocks/log_acacia = block/acacia_log
        blocks/log_acacia_top = block/acacia_log_top
        blocks/log_big_oak = block/dark_oak_log
        blocks/log_big_oak_top = block/dark_oak_log_top
        blocks/log_birch = block/birch_log
        blocks/log_birch_top = block/birch_log_top
        blocks/log_jungle = block/jungle_log
        blocks/log_jungle_top = block/jungle_log_top
        blocks/log_oak = block/oak_log
        blocks/log_oak_top = block/oak_log_top
        blocks/log_spruce = block/spruce_log
        blocks/log_spruce_top = block/spruce_log_top
        blocks/melon_stem_connected = block/attached_melon_stem
        blocks/melon_stem_disconnected = block/melon_stem
        blocks/mob_spawner = block/spawner
        blocks/mushroom_block_skin_brown = block/brown_mushroom_block
        blocks/mushroom_block_skin_red = block/red_mushroom_block
        blocks/mushroom_block_skin_stem = block/mushroom_stem
        blocks/mushroom_brown = block/brown_mushroom
        blocks/mushroom_red = block/red_mushroom
        blocks/nether_brick = block/nether_bricks
        blocks/noteblock = block/note_block
        blocks/piston_top_normal = block/piston_top
        blocks/planks_acacia = block/acacia_planks
        blocks/planks_big_oak = block/dark_oak_planks
        blocks/planks_birch = block/birch_planks
        blocks/planks_jungle = block/jungle_planks
        blocks/planks_oak = block/oak_planks
        blocks/planks_spruce = block/spruce_planks
        blocks/portal = block/nether_portal
        blocks/prismarine_dark = block/dark_prismarine
        blocks/prismarine_rough = block/prismarine
        blocks/pumpkin_face_off = block/carved_pumpkin
        blocks/pumpkin_face_on = block/jack_o_lantern
        blocks/pumpkin_stem_connected = block/attached_pumpkin_stem
        blocks/pumpkin_stem_disconnected = block/pumpkin_stem
        blocks/quartz_block_chiseled = block/chiseled_quartz_block
        blocks/quartz_block_chiseled_top = block/chiseled_quartz_block_top
        blocks/quartz_block_lines = block/quartz_pillar_side
        blocks/quartz_block_lines_top = block/quartz_pillar_top
        blocks/quartz_ore = block/nether_quartz_ore
        blocks/rail_activator = block/activator_rail
        blocks/rail_activator_powered = block/activator_rail_on
        blocks/rail_detector = block/detector_rail
        blocks/rail_detector_powered = block/detector_rail_on
        blocks/rail_golden = block/powered_rail
        blocks/rail_golden_powered = block/powered_rail_on
        blocks/rail_normal = block/rail
        blocks/rail_normal_turned = block/rail_corner
        blocks/red_sandstone_carved = block/chiseled_red_sandstone
        blocks/red_sandstone_normal = block/red_sandstone
        blocks/red_sandstone_smooth = block/cut_red_sandstone
        blocks/redstone_lamp_off = block/redstone_lamp
        blocks/redstone_torch_on = block/redstone_torch
        blocks/reeds = block/sugar_cane
        blocks/repeater_off = block/repeater
        blocks/sandstone_carved = block/chiseled_sandstone
        blocks/sandstone_normal = block/sandstone
        blocks/sandstone_smooth = block/cut_sandstone
        blocks/sapling_acacia = block/acacia_sapling
        blocks/sapling_birch = block/birch_sapling
        blocks/sapling_jungle = block/jungle_sapling
        blocks/sapling_oak = block/oak_sapling
        blocks/sapling_roofed_oak = block/dark_oak_sapling
        blocks/sapling_spruce = block/spruce_sapling
        blocks/slime = block/slime_block
        blocks/sponge_wet = block/wet_sponge
        blocks/stone_andesite = block/andesite
        blocks/stone_andesite_smooth = block/polished_andesite
        blocks/stone_diorite = block/diorite
        blocks/stone_diorite_smooth = block/polished_diorite
        blocks/stone_granite = block/granite
        blocks/stone_granite_smooth = block/polished_granite
        blocks/stone_slab_side = block/smooth_stone_slab_side
        blocks/stone_slab_top = block/smooth_stone
        blocks/stonebrick = block/stone_bricks
        blocks/stonebrick_carved = block/chiseled_stone_bricks
        blocks/stonebrick_cracked = block/cracked_stone_bricks
        blocks/stonebrick_mossy = block/mossy_stone_bricks
        blocks/tallgrass = block/short_grass
        blocks/torch_on = block/torch
        blocks/trapdoor = block/oak_trapdoor
        blocks/trip_wire = block/tripwire
        blocks/trip_wire_source = block/tripwire_hook
        blocks/waterlily = block/lily_pad
        blocks/web = block/cobweb
        blocks/wool_colored_black = block/black_wool
        blocks/wool_colored_blue = block/blue_wool
        blocks/wool_colored_brown = block/brown_wool
        blocks/wool_colored_cyan = block/cyan_wool
        blocks/wool_colored_gray = block/gray_wool
        blocks/wool_colored_green = block/green_wool
        blocks/wool_colored_light_blue = block/light_blue_wool
        blocks/wool_colored_lime = block/lime_wool
        blocks/wool_colored_magenta = block/magenta_wool
        blocks/wool_colored_orange = block/orange_wool
        blocks/wool_colored_pink = block/pink_wool
        blocks/wool_colored_purple = block/purple_wool
        blocks/wool_colored_red = block/red_wool
        blocks/wool_colored_silver = block/light_gray_wool
        blocks/wool_colored_white = block/white_wool
        blocks/wool_colored_yellow = block/yellow_wool
        items/apple_golden = item/golden_apple
        items/beef_cooked = item/cooked_beef
        items/beef_raw = item/beef
        items/boat = item/oak_boat
        items/book_enchanted = item/enchanted_book
        items/book_normal = item/book
        items/book_writable = item/writable_book
        items/book_written = item/written_book
        items/bow_standby = item/bow
        items/bucket_empty = item/bucket
        items/bucket_lava = item/lava_bucket
        items/bucket_milk = item/milk_bucket
        items/bucket_water = item/water_bucket
        items/carrot_golden = item/golden_carrot
        items/chicken_cooked = item/cooked_chicken
        items/chicken_raw = item/chicken
        items/door_acacia = item/acacia_door
        items/door_birch = item/birch_door
        items/door_dark_oak = item/dark_oak_door
        items/door_iron = item/iron_door
        items/door_jungle = item/jungle_door
        items/door_spruce = item/spruce_door
        items/door_wood = item/oak_door
        items/dye_powder_black = item/ink_sac
        items/dye_powder_blue = item/lapis_lazuli
        items/dye_powder_brown = item/cocoa_beans
        items/dye_powder_cyan = item/cyan_dye
        items/dye_powder_gray = item/gray_dye
        items/dye_powder_green = item/green_dye
        items/dye_powder_light_blue = item/light_blue_dye
        items/dye_powder_lime = item/lime_dye
        items/dye_powder_magenta = item/magenta_dye
        items/dye_powder_orange = item/orange_dye
        items/dye_powder_pink = item/pink_dye
        items/dye_powder_purple = item/purple_dye
        items/dye_powder_red = item/red_dye
        items/dye_powder_silver = item/light_gray_dye
        items/dye_powder_white = item/bone_meal
        items/dye_powder_yellow = item/yellow_dye
        items/empty_armor_slot_boots = gui/sprites/container/slot/boots
        items/empty_armor_slot_chestplate = gui/sprites/container/slot/chestplate
        items/empty_armor_slot_helmet = gui/sprites/container/slot/helmet
        items/empty_armor_slot_leggings = gui/sprites/container/slot/leggings
        items/fireball = item/fire_charge
        items/fireworks = item/firework_rocket
        items/fireworks_charge = item/firework_star
        items/fireworks_charge_overlay = item/firework_star_overlay
        items/fish_clownfish_raw = item/tropical_fish
        items/fish_cod_cooked = item/cooked_cod
        items/fish_cod_raw = item/cod
        items/fish_pufferfish_raw = item/pufferfish
        items/fish_salmon_cooked = item/cooked_salmon
        items/fish_salmon_raw = item/salmon
        items/fishing_rod_uncast = item/fishing_rod
        items/gold_axe = item/golden_axe
        items/gold_boots = item/golden_boots
        items/gold_chestplate = item/golden_chestplate
        items/gold_helmet = item/golden_helmet
        items/gold_hoe = item/golden_hoe
        items/gold_horse_armor = item/golden_horse_armor
        items/gold_leggings = item/golden_leggings
        items/gold_pickaxe = item/golden_pickaxe
        items/gold_shovel = item/golden_shovel
        items/gold_sword = item/golden_sword
        items/map_empty = item/map
        items/map_filled = item/filled_map
        items/melon = item/melon_slice
        items/melon_speckled = item/glistering_melon_slice
        items/minecart_chest = item/chest_minecart
        items/minecart_command_block = item/command_block_minecart
        items/minecart_furnace = item/furnace_minecart
        items/minecart_hopper = item/hopper_minecart
        items/minecart_normal = item/minecart
        items/minecart_tnt = item/tnt_minecart
        items/mutton_cooked = item/cooked_mutton
        items/mutton_raw = item/mutton
        items/netherbrick = item/nether_brick
        items/porkchop_cooked = item/cooked_porkchop
        items/porkchop_raw = item/porkchop
        items/potato_baked = item/baked_potato
        items/potato_poisonous = item/poisonous_potato
        items/potion_bottle_drinkable = item/potion
        items/potion_bottle_empty = item/glass_bottle
        items/potion_bottle_splash = item/splash_potion
        items/rabbit_cooked = item/cooked_rabbit
        items/rabbit_raw = item/rabbit
        items/record_11 = item/music_disc_11
        items/record_13 = item/music_disc_13
        items/record_blocks = item/music_disc_blocks
        items/record_cat = item/music_disc_cat
        items/record_chirp = item/music_disc_chirp
        items/record_far = item/music_disc_far
        items/record_mall = item/music_disc_mall
        items/record_mellohi = item/music_disc_mellohi
        items/record_stal = item/music_disc_stal
        items/record_strad = item/music_disc_strad
        items/record_wait = item/music_disc_wait
        items/record_ward = item/music_disc_ward
        items/redstone_dust = item/redstone
        items/reeds = item/sugar_cane
        items/seeds_melon = item/melon_seeds
        items/seeds_pumpkin = item/pumpkin_seeds
        items/seeds_wheat = item/wheat_seeds
        items/sign = item/oak_sign
        items/slimeball = item/slime_ball
        items/spider_eye_fermented = item/fermented_spider_eye
        items/wood_axe = item/wooden_axe
        items/wood_hoe = item/wooden_hoe
        items/wood_pickaxe = item/wooden_pickaxe
        items/wood_shovel = item/wooden_shovel
        items/wood_sword = item/wooden_sword
        items/wooden_armorstand = item/armor_stand
        colormap/foliage = colormap/foliage
        colormap/grass = colormap/grass
        environment/clouds = environment/clouds
        environment/end_sky = environment/end_sky
        environment/rain = environment/rain
        environment/snow = environment/snow
        environment/sun = environment/celestial/sun
        misc/enchanted_item_glint = misc/enchanted_glint_item
        misc/forcefield = misc/forcefield
        misc/pumpkinblur = misc/pumpkinblur
        misc/shadow = misc/shadow
        misc/underwater = misc/underwater
        misc/unknown_pack = misc/unknown_pack
        misc/unknown_server = misc/unknown_server
        misc/vignette = misc/vignette
        map/map_background = map/map_background
        models/armor/chainmail_layer_1 = entity/equipment/humanoid/chainmail
        models/armor/chainmail_layer_2 = entity/equipment/humanoid_leggings/chainmail
        models/armor/diamond_layer_1 = entity/equipment/humanoid/diamond
        models/armor/diamond_layer_2 = entity/equipment/humanoid_leggings/diamond
        models/armor/gold_layer_1 = entity/equipment/humanoid/gold
        models/armor/gold_layer_2 = entity/equipment/humanoid_leggings/gold
        models/armor/iron_layer_1 = entity/equipment/humanoid/iron
        models/armor/iron_layer_2 = entity/equipment/humanoid_leggings/iron
        models/armor/leather_layer_1 = entity/equipment/humanoid/leather
        models/armor/leather_layer_1_overlay = entity/equipment/humanoid/leather_overlay
        models/armor/leather_layer_2 = entity/equipment/humanoid_leggings/leather
        models/armor/leather_layer_2_overlay = entity/equipment/humanoid_leggings/leather_overlay
        entity/alex = entity/player/slim/alex
        entity/beacon_beam = entity/beacon/beacon_beam
        entity/blaze = entity/blaze/blaze
        entity/cat/ocelot = entity/cat/ocelot
        entity/chicken = entity/chicken/chicken_temperate
        entity/creeper/creeper = entity/creeper/creeper
        entity/creeper/creeper_armor = entity/creeper/creeper_armor
        entity/enchanting_table_book = entity/enchantment/enchanting_table_book
        entity/end_portal = entity/end_portal/end_portal
        entity/endercrystal/endercrystal = entity/end_crystal/end_crystal
        entity/endercrystal/endercrystal_beam = entity/end_crystal/end_crystal_beam
        entity/enderman/enderman = entity/enderman/enderman
        entity/enderman/enderman_eyes = entity/enderman/enderman_eyes
        entity/endermite = entity/endermite/endermite
        entity/experience_orb = entity/experience/experience_orb
        entity/guardian = entity/guardian/guardian
        entity/guardian_beam = entity/guardian/guardian_beam
        entity/guardian_elder = entity/guardian/guardian_elder
        entity/iron_golem = entity/iron_golem/iron_golem
        entity/lead_knot = entity/lead_knot/lead_knot
        entity/sheep/sheep = entity/sheep/sheep
        entity/sheep/sheep_fur = entity/sheep/sheep_wool
        entity/silverfish = entity/silverfish/silverfish
        entity/skeleton/skeleton = entity/skeleton/skeleton
        entity/skeleton/wither_skeleton = entity/skeleton/wither_skeleton
        entity/slime/slime = entity/slime/slime
        entity/snowman = entity/snow_golem/snow_golem
        entity/spider/cave_spider = entity/spider/cave_spider
        entity/spider/spider = entity/spider/spider
        entity/spider_eyes = entity/spider/spider_eyes
        entity/squid = entity/squid/squid
        entity/steve = entity/player/wide/steve
        entity/witch = entity/witch/witch
        entity/wither/wither = entity/wither/wither
        entity/wither/wither_armor = entity/wither/wither_armor
        entity/wither/wither_invulnerable = entity/wither/wither_invulnerable
        entity/wolf/wolf = entity/wolf/wolf
        entity/wolf/wolf_angry = entity/wolf/wolf_angry
        entity/wolf/wolf_collar = entity/wolf/wolf_collar
        entity/wolf/wolf_tame = entity/wolf/wolf_tame
        entity/zombie/zombie = entity/zombie/zombie
        gui/container/crafting_table = gui/container/crafting_table
        gui/container/dispenser = gui/container/dispenser
        gui/container/generic_54 = gui/container/generic_54
        gui/container/hopper = gui/container/hopper
        gui/title/minecraft = gui/title/minecraft
        """;

    /** 26.3 textures 1.8.9 never had, copied under their own names for the ported menu code to draw. */
    private static final String[] NEW_TEXTURES = {
        "gui/title/edition",
        "gui/title/minceraft",
        "gui/title/mojangstudios",
        "gui/menu_background",
        "gui/menu_list_background",
        "gui/inworld_menu_background",
        "gui/inworld_menu_list_background",
        "gui/header_separator",
        "gui/footer_separator",
        "gui/inworld_header_separator",
        "gui/inworld_footer_separator",
        "gui/sprites/widget/scroller",
        "gui/sprites/widget/scroller_background",
        "gui/sprites/world_list/join",
        "gui/sprites/world_list/join_highlighted",
    };

    /** 26.3 moon phases in the order of moon_phases.png, four to a row. */
    private static final String[] MOON_PHASES = {
        "full_moon", "waning_gibbous", "third_quarter", "waning_crescent",
        "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous",
    };

    /** 26.3 effect icon of each 1.8.9 icon index (column + 8 * row of inventory.png, from y = 198). */
    private static final String[] EFFECT_ICONS = {
        "speed", "slowness", "haste", "mining_fatigue", "strength", "weakness", "poison", "regeneration",
        "invisibility", "hunger", "jump_boost", "nausea", "night_vision", "blindness", "resistance", "fire_resistance",
        "water_breathing", "wither", "health_boost",
    };

    private final Path modernRoot;
    private final Path oldRoot;
    private final Path outputRoot;
    private int writtenCount;

    private ModernAssets(Path modernRoot, Path oldRoot, Path outputRoot)
    {
        this.modernRoot = modernRoot;
        this.oldRoot = oldRoot;
        this.outputRoot = outputRoot;
    }

    public static void main(String[] arguments) throws IOException
    {
        if (arguments.length != 3)
        {
            System.err.println("Usage: java ModernAssets.java <26.3 client.jar> <1.8.9 jar> <output assets/minecraft folder>");
            System.exit(2);
        }

        try (FileSystem modernJar = FileSystems.newFileSystem(Path.of(arguments[0]));
             FileSystem oldJar = FileSystems.newFileSystem(Path.of(arguments[1])))
        {
            ModernAssets assets = new ModernAssets(modernJar.getPath(TEXTURE_ROOT), oldJar.getPath(TEXTURE_ROOT), Path.of(arguments[2], "textures"));
            assets.deleteOutput();
            assets.buildAnimatedItems();
            assets.buildMoonPhases();
            assets.buildWidgets();
            assets.buildIcons();
            assets.buildContainers();
            assets.buildListIcons();
            List<String> keptTextures = assets.copyTextures();
            System.out.println("Wrote " + assets.writtenCount + " textures to " + assets.outputRoot);
            System.out.println("Kept the 1.8.9 texture (no 26.3 counterpart) for " + keptTextures.size() + ": " + String.join(" ", keptTextures));
        }
    }

    /**
     * Delete the output textures folder, so textures dropped from the tables do not linger.
     *
     * Raises:
     *     IOException: A file could not be deleted.
     */
    private void deleteOutput() throws IOException
    {
        if (!Files.exists(outputRoot))
        {
            return;
        }

        try (Stream<Path> paths = Files.walk(outputRoot))
        {
            for (Path eachPath : paths.sorted(Comparator.reverseOrder()).toList())
            {
                Files.delete(eachPath);
            }
        }
    }

    /**
     * Stitch the 26.3 clock and compass frames into the strips 1.8.9 animates by hand; 1.8.9 picks
     * the frames in the same order (matched frame by frame), and keeps its own .mcmeta for them.
     *
     * Raises:
     *     IOException: A frame is missing or cannot be read.
     */
    private void buildAnimatedItems() throws IOException
    {
        for (String eachItem : new String[] {"clock", "compass"})
        {
            int frameCount = eachItem.equals("clock") ? 64 : 32;
            BufferedImage strip = new BufferedImage(16, 16 * frameCount, BufferedImage.TYPE_INT_ARGB);

            for (int index = 0; index < frameCount; index++)
            {
                place(strip, "item/%s_%02d".formatted(eachItem, index), 0, 16 * index);
            }

            write("items/" + eachItem, strip);
        }
    }

    /**
     * Put the eight 26.3 moon phases into the 4 x 2 grid of 1.8.9's moon_phases.png.
     *
     * Raises:
     *     IOException: A phase is missing or cannot be read.
     */
    private void buildMoonPhases() throws IOException
    {
        BufferedImage firstPhase = readModern("environment/celestial/moon/" + MOON_PHASES[0]);
        int size = firstPhase.getWidth();
        BufferedImage moonPhases = new BufferedImage(4 * size, 2 * size, BufferedImage.TYPE_INT_ARGB);

        for (int index = 0; index < MOON_PHASES.length; index++)
        {
            place(moonPhases, "environment/celestial/moon/" + MOON_PHASES[index], index % 4 * size, index / 4 * size);
        }

        write("environment/moon_phases", moonPhases);
    }

    /**
     * Build widgets.png: the hotbar, the buttons in the rows GuiButton picks by state, the language
     * and lock buttons, and two additions the ported code draws: the slider handle at (200, 46) and
     * (208, 46) when hovered, and the slider track at (0, 206).
     *
     * Raises:
     *     IOException: A sprite is missing or cannot be read.
     */
    private void buildWidgets() throws IOException
    {
        BufferedImage widgets = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        place(widgets, "gui/sprites/hud/hotbar", 0, 0);
        place(widgets, "gui/sprites/hud/hotbar_selection", 0, 22);
        place(widgets, "gui/sprites/widget/button_disabled", 0, 46);
        place(widgets, "gui/sprites/widget/button", 0, 66);
        place(widgets, "gui/sprites/widget/button_highlighted", 0, 86);
        place(widgets, "gui/sprites/widget/slider_handle", 200, 46);
        place(widgets, "gui/sprites/widget/slider_handle_highlighted", 208, 46);
        place(widgets, iconButton("gui/sprites/widget/button", "gui/sprites/icon/language"), 0, 106);
        place(widgets, iconButton("gui/sprites/widget/button_highlighted", "gui/sprites/icon/language"), 0, 126);
        String[] lockStates = {"", "_highlighted", "_disabled"};

        for (int index = 0; index < lockStates.length; index++)
        {
            place(widgets, "gui/sprites/widget/locked_button" + lockStates[index], 0, 146 + 20 * index);
            place(widgets, "gui/sprites/widget/unlocked_button" + lockStates[index], 20, 146 + 20 * index);
        }

        place(widgets, "gui/sprites/widget/slider", 0, 206);
        write("gui/widgets", widgets);
    }

    /**
     * A 20 x 20 button with a 26.3 icon on it, the way 26.3 draws its language button: the button's
     * two ends, then the icon centred on top.
     *
     * Parameters:
     *     Mandatory:
     *         - button (String): The 200 x 20 button sprite, e.g. "gui/sprites/widget/button".
     *         - icon (String): The icon sprite, e.g. "gui/sprites/icon/language".
     * Returns:
     *     BufferedImage: The 20 x 20 button.
     * Raises:
     *     IOException: A sprite is missing or cannot be read.
     */
    private BufferedImage iconButton(String button, String icon) throws IOException
    {
        BufferedImage buttonImage = readModern(button);
        BufferedImage iconImage = readModern(icon);
        BufferedImage result = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
        place(result, buttonImage.getSubimage(0, 0, 10, 20), 0, 0);
        place(result, buttonImage.getSubimage(buttonImage.getWidth() - 10, 0, 10, 20), 10, 0);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(iconImage, (20 - iconImage.getWidth()) / 2, (20 - iconImage.getHeight()) / 2, null);
        graphics.dispose();
        return result;
    }

    /**
     * Build icons.png, the HUD atlas: crosshair, hearts (hardcore ones 45 pixels lower), armor, air,
     * food, the experience, boss and jump bars, and the ping bars of the server and player lists. 26.3
     * has no blinking food, so the blinking food cells get the plain food.
     *
     * Raises:
     *     IOException: A sprite is missing or cannot be read.
     */
    private void buildIcons() throws IOException
    {
        BufferedImage icons = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        String hud = "gui/sprites/hud/";
        String heart = hud + "heart/";
        place(icons, hud + "crosshair", 0, 0);

        for (boolean isHardcore : new boolean[] {false, true})
        {
            int y = isHardcore ? 45 : 0;
            String hardcore = isHardcore ? "hardcore_" : "";
            String container = isHardcore ? "container_hardcore" : "container";
            place(icons, heart + container, 16, y);
            place(icons, heart + container + "_blinking", 25, y);
            String[] heartTypes = {"", "poisoned_", "withered_"};

            // GuiIngame adds 36 per heart type to x = 16, then 36 / 45 / 54 / 63 for full / half / blinking, 144 / 153 for absorption.
            for (int index = 0; index < heartTypes.length; index++)
            {
                int typeX = 16 + 36 * index;
                place(icons, heart + heartTypes[index] + hardcore + "full", typeX + 36, y);
                place(icons, heart + heartTypes[index] + hardcore + "half", typeX + 45, y);
                place(icons, heart + heartTypes[index] + hardcore + "full_blinking", typeX + 54, y);
                place(icons, heart + heartTypes[index] + hardcore + "half_blinking", typeX + 63, y);
                place(icons, heart + "absorbing_" + hardcore + "full", typeX + 144, y);
                place(icons, heart + "absorbing_" + hardcore + "half", typeX + 153, y);
            }
        }

        place(icons, hud + "armor_empty", 16, 9);
        place(icons, hud + "armor_half", 25, 9);
        place(icons, hud + "armor_full", 34, 9);
        place(icons, heart + "vehicle_container", 52, 9);
        place(icons, heart + "vehicle_full", 88, 9);
        place(icons, heart + "vehicle_half", 97, 9);
        place(icons, hud + "air", 16, 18);
        place(icons, hud + "air_bursting", 25, 18);
        place(icons, hud + "food_empty", 16, 27);
        place(icons, hud + "food_empty", 25, 27);
        place(icons, hud + "food_empty_hunger", 133, 27);

        for (int blinkX : new int[] {0, 18})
        {
            place(icons, hud + "food_full", 52 + blinkX, 27);
            place(icons, hud + "food_half", 61 + blinkX, 27);
            place(icons, hud + "food_full_hunger", 88 + blinkX, 27);
            place(icons, hud + "food_half_hunger", 97 + blinkX, 27);
        }

        place(icons, hud + "experience_bar_background", 0, 64);
        place(icons, hud + "experience_bar_progress", 0, 69);
        place(icons, "gui/sprites/boss_bar/pink_background", 0, 74);
        place(icons, "gui/sprites/boss_bar/pink_progress", 0, 79);
        place(icons, hud + "jump_bar_background", 0, 84);
        place(icons, hud + "jump_bar_progress", 0, 89);

        // Ping column: five bars down to one bar, then unreachable; the next column holds the pinging frames.
        for (int index = 0; index < 5; index++)
        {
            place(icons, "gui/sprites/server_list/ping_" + (5 - index), 0, 176 + 8 * index);
            place(icons, "gui/sprites/server_list/pinging_" + (index + 1), 10, 176 + 8 * index);
        }

        place(icons, "gui/sprites/server_list/unreachable", 0, 216);
        write("gui/icons", icons);
    }

    /**
     * Build the container backgrounds that need more than a copy: 26.3 keeps their progress arrows,
     * buttons and text fields as separate sprites, which go back where the 1.8.9 code reads them.
     * The inventory loses the 26.3 offhand slot and gains the potion effect panel and icons.
     *
     * Raises:
     *     IOException: A texture is missing or cannot be read.
     */
    private void buildContainers() throws IOException
    {
        String sprites = "gui/sprites/container/";
        BufferedImage inventory = readModern("gui/container/inventory");
        fill(inventory, 76, 61, 18, 18, PANEL_COLOR);
        place(inventory, nineSlice(readModern(sprites + "inventory/effect_background"), 140, 32, 4), 0, 166);

        for (int index = 0; index < EFFECT_ICONS.length; index++)
        {
            place(inventory, "mob_effect/" + EFFECT_ICONS[index], index % 8 * 18, 198 + index / 8 * 18);
        }

        write("gui/container/inventory", inventory);

        BufferedImage furnace = readModern("gui/container/furnace");
        place(furnace, sprites + "furnace/lit_progress", 176, 0);
        place(furnace, sprites + "furnace/burn_progress", 176, 14);
        write("gui/container/furnace", furnace);

        BufferedImage enchantingTable = readModern("gui/container/enchanting_table");
        place(enchantingTable, sprites + "enchanting_table/enchantment_slot", 0, 166);
        place(enchantingTable, sprites + "enchanting_table/enchantment_slot_disabled", 0, 185);
        place(enchantingTable, sprites + "enchanting_table/enchantment_slot_highlighted", 0, 204);

        for (int level = 1; level <= 3; level++)
        {
            place(enchantingTable, sprites + "enchanting_table/level_" + level, 16 * (level - 1), 223);
            place(enchantingTable, sprites + "enchanting_table/level_" + level + "_disabled", 16 * (level - 1), 239);
        }

        write("gui/container/enchanting_table", enchantingTable);

        BufferedImage anvil = readModern("gui/container/anvil");
        place(anvil, sprites + "anvil/text_field", 0, 166);
        place(anvil, sprites + "anvil/text_field_disabled", 0, 182);
        place(anvil, sprites + "anvil/error", 176, 0);
        write("gui/container/anvil", anvil);

        BufferedImage book = readModern("gui/book");
        place(book, "gui/sprites/widget/page_forward", 0, 192);
        place(book, "gui/sprites/widget/page_forward_highlighted", 23, 192);
        place(book, "gui/sprites/widget/page_backward", 0, 205);
        place(book, "gui/sprites/widget/page_backward_highlighted", 23, 205);
        write("gui/book", book);
    }

    /**
     * Build the 32 x 32 hover buttons of the server and resource pack lists (join or select at
     * x = 0, unselect at 32, move down at 64, move up at 96; hovered ones 32 lower) and the
     * spectator menu icons.
     *
     * Raises:
     *     IOException: A sprite is missing or cannot be read.
     */
    private void buildListIcons() throws IOException
    {
        BufferedImage servers = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        BufferedImage packs = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        String[] states = {"", "_highlighted"};

        for (int index = 0; index < states.length; index++)
        {
            int y = 32 * index;
            place(servers, "gui/sprites/server_list/join" + states[index], 0, y);
            place(servers, "gui/sprites/server_list/move_down" + states[index], 64, y);
            place(servers, "gui/sprites/server_list/move_up" + states[index], 96, y);
            place(packs, "gui/sprites/transferable_list/select" + states[index], 0, y);
            place(packs, "gui/sprites/transferable_list/unselect" + states[index], 32, y);
            place(packs, "gui/sprites/transferable_list/move_down" + states[index], 64, y);
            place(packs, "gui/sprites/transferable_list/move_up" + states[index], 96, y);
        }

        write("gui/server_selection", servers);
        write("gui/resource_packs", packs);

        BufferedImage spectator = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        place(spectator, "gui/sprites/spectator/teleport_to_player", 0, 0);
        place(spectator, "gui/sprites/spectator/teleport_to_team", 16, 0);
        place(spectator, "gui/sprites/spectator/close", 128, 0);
        place(spectator, "gui/sprites/spectator/scroll_left", 144, 0);
        place(spectator, "gui/sprites/spectator/scroll_right", 160, 0);
        write("gui/spectator_widgets", spectator);
    }

    /**
     * Copy the 26.3 counterpart of every 1.8.9 texture in TEXTURE_TABLE (or named alike), plus
     * NEW_TEXTURES. Runs last, so a texture an earlier step built is not overwritten.
     *
     * Returns:
     *     List[String]: The 1.8.9 blocks and items that have no usable 26.3 counterpart.
     * Raises:
     *     IOException: A listed texture is missing, or a file cannot be read or written.
     */
    private List<String> copyTextures() throws IOException
    {
        Map<String, String> table = new LinkedHashMap<>();

        for (String eachLine : TEXTURE_TABLE.strip().split("\n"))
        {
            String[] sides = eachLine.split("=");
            table.put(sides[0].strip(), sides[1].strip());
        }

        List<String> keptTextures = new ArrayList<>();

        for (String eachOld : listOldTextures())
        {
            String modern = table.get(eachOld);
            boolean isSprite = eachOld.startsWith("blocks/") || eachOld.startsWith("items/");

            if (Files.exists(pngPath(outputRoot, eachOld)) || modern == null && !isSprite)
            {
                continue;
            }

            if (modern == null)
            {
                modern = eachOld.replaceFirst("^blocks/", "block/").replaceFirst("^items/", "item/");

                // 1.13 dropped the underscore before crop growth stages: wheat_stage_0 became wheat_stage0.
                if (!Files.exists(pngPath(modernRoot, modern)))
                {
                    modern = modern.replaceFirst("_stage_(\\d)$", "_stage$1");
                }
            }

            if (!Files.exists(pngPath(modernRoot, modern)) || !copy(eachOld, modern, isSprite))
            {
                if (table.containsKey(eachOld))
                {
                    throw new IOException("The table maps " + eachOld + " to " + modern + ", which 26.3 lacks or cannot be used");
                }

                keptTextures.add(eachOld);
            }
        }

        for (String eachNew : NEW_TEXTURES)
        {
            copy(eachNew, eachNew, false);
        }

        return keptTextures;
    }

    /**
     * Copy one 26.3 texture under its 1.8.9 name with its .mcmeta. When only 1.8.9 had a .mcmeta
     * (an animation 26.3 dropped), an empty one replaces it, as the 1.8.9 one stays on the class path.
     *
     * Parameters:
     *     Mandatory:
     *         - oldName (String): The 1.8.9 name, e.g. "blocks/water_still".
     *         - modernName (String): The 26.3 name, e.g. "block/water_still".
     *         - isSprite (boolean): Whether it goes into the block and item atlas, which needs square
     *           textures unless they are animations.
     * Returns:
     *     boolean: false when the texture cannot be used (a non-square sprite without animation).
     * Raises:
     *     IOException: The texture cannot be read or written.
     */
    private boolean copy(String oldName, String modernName, boolean isSprite) throws IOException
    {
        Path modernMeta = metaPath(modernRoot, modernName);
        boolean hasModernMeta = Files.exists(modernMeta);
        BufferedImage image = readModern(modernName);

        if (isSprite && !hasModernMeta && image.getWidth() != image.getHeight())
        {
            return false;
        }

        if (oldName.startsWith("blocks/water_"))
        {
            write(oldName, tint(image, WATER_COLOR));
        }
        else
        {
            Files.createDirectories(pngPath(outputRoot, oldName).getParent());
            Files.copy(pngPath(modernRoot, modernName), pngPath(outputRoot, oldName));
            writtenCount++;
        }

        if (hasModernMeta)
        {
            Files.copy(modernMeta, metaPath(outputRoot, oldName));
        }
        else if (Files.exists(metaPath(oldRoot, oldName)))
        {
            Files.writeString(metaPath(outputRoot, oldName), "{}\n");
        }

        return true;
    }

    /**
     * Every 1.8.9 texture, e.g. "blocks/stone", sorted.
     *
     * Returns:
     *     List[String]: Paths under textures/ without ".png".
     * Raises:
     *     IOException: The jar cannot be read.
     */
    private List<String> listOldTextures() throws IOException
    {
        try (Stream<Path> paths = Files.walk(oldRoot))
        {
            return paths.map(eachPath -> oldRoot.relativize(eachPath).toString())
                .filter(eachName -> eachName.endsWith(".png"))
                .map(eachName -> eachName.substring(0, eachName.length() - 4))
                .sorted()
                .toList();
        }
    }

    /**
     * Read a 26.3 texture.
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): Path under textures/ without ".png", e.g. "gui/sprites/hud/hotbar".
     * Returns:
     *     BufferedImage: The image.
     * Raises:
     *     IOException: It is missing or not a readable image.
     */
    private BufferedImage readModern(String name) throws IOException
    {
        try (InputStream stream = Files.newInputStream(pngPath(modernRoot, name)))
        {
            return toArgb(ImageIO.read(stream));
        }
    }

    /**
     * A writable ARGB copy of a decoded PNG. Gray PNGs are copied sample by sample: Java decodes them
     * into a linear gray color space, so getRGB would return them lighter than they are.
     *
     * Parameters:
     *     Mandatory:
     *         - image (BufferedImage): As ImageIO.read returns it.
     * Returns:
     *     BufferedImage: A TYPE_INT_ARGB copy.
     */
    private static BufferedImage toArgb(BufferedImage image)
    {
        if (image.getColorModel().getColorSpace().getType() != ColorSpace.TYPE_GRAY)
        {
            return copyOf(image);
        }

        Raster raster = image.getRaster();
        int maxSample = (1 << raster.getSampleModel().getSampleSize(0)) - 1;
        boolean hasAlpha = raster.getNumBands() == 2;
        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                int gray = raster.getSample(x, y, 0) * 255 / maxSample;
                int alpha = hasAlpha ? raster.getSample(x, y, 1) * 255 / maxSample : 255;
                result.setRGB(x, y, alpha << 24 | gray * 0x010101);
            }
        }

        return result;
    }

    /**
     * Copy a 26.3 sprite's pixels into an image at (x, y), replacing what was there.
     *
     * Raises:
     *     IOException: The sprite is missing or cannot be read.
     *     ArrayIndexOutOfBoundsException: It does not fit, i.e. 26.3 changed its size.
     */
    private void place(BufferedImage target, String sprite, int x, int y) throws IOException
    {
        place(target, readModern(sprite), x, y);
    }

    private static void place(BufferedImage target, BufferedImage image, int x, int y)
    {
        int width = image.getWidth();
        int height = image.getHeight();
        target.setRGB(x, y, width, height, image.getRGB(0, 0, width, height, null, 0, width), 0, width);
    }

    /**
     * Scale a nine-slice sprite the way 26.3 does: corners as they are, edges and middle tiled.
     *
     * Parameters:
     *     Mandatory:
     *         - sprite (BufferedImage): The sprite.
     *         - width (int): Width of the result.
     *         - height (int): Height of the result.
     *         - border (int): Width of the fixed border on every side.
     * Returns:
     *     BufferedImage: The sprite at the new size.
     */
    private static BufferedImage nineSlice(BufferedImage sprite, int width, int height, int border)
    {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < height; y++)
        {
            int spriteY = sliceSource(y, height, sprite.getHeight(), border);

            for (int x = 0; x < width; x++)
            {
                result.setRGB(x, y, sprite.getRGB(sliceSource(x, width, sprite.getWidth(), border), spriteY));
            }
        }

        return result;
    }

    /**
     * Where a pixel of a nine-slice result comes from along one axis.
     *
     * Parameters:
     *     Mandatory:
     *         - position (int): Pixel position in the result.
     *         - size (int): Size of the result.
     *         - spriteSize (int): Size of the sprite.
     *         - border (int): Width of the fixed border.
     * Returns:
     *     int: The sprite position: the same in the first border, counted from the end in the last
     *     one, and repeating the sprite's middle in between.
     */
    private static int sliceSource(int position, int size, int spriteSize, int border)
    {
        if (position < border)
        {
            return position;
        }

        if (position >= size - border)
        {
            return spriteSize - (size - position);
        }

        return border + (position - border) % (spriteSize - 2 * border);
    }

    /**
     * Multiply every pixel's color by a tint, keeping its alpha, as the game does with tinted textures.
     *
     * Parameters:
     *     Mandatory:
     *         - image (BufferedImage): A gray texture.
     *         - rgb (int): The tint, e.g. 0x3F76E4.
     * Returns:
     *     BufferedImage: The tinted copy.
     */
    private static BufferedImage tint(BufferedImage image, int rgb)
    {
        BufferedImage result = copyOf(image);

        for (int y = 0; y < result.getHeight(); y++)
        {
            for (int x = 0; x < result.getWidth(); x++)
            {
                int argb = result.getRGB(x, y);
                int red = (argb >> 16 & 0xFF) * (rgb >> 16 & 0xFF) / 255;
                int green = (argb >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255;
                int blue = (argb & 0xFF) * (rgb & 0xFF) / 255;
                result.setRGB(x, y, argb & 0xFF000000 | red << 16 | green << 8 | blue);
            }
        }

        return result;
    }

    /** A writable ARGB copy of an image, which may be read as an indexed-color PNG. */
    private static BufferedImage copyOf(BufferedImage image)
    {
        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        place(result, image, 0, 0);
        return result;
    }

    private static void fill(BufferedImage image, int x, int y, int width, int height, int argb)
    {
        for (int eachY = y; eachY < y + height; eachY++)
        {
            for (int eachX = x; eachX < x + width; eachX++)
            {
                image.setRGB(eachX, eachY, argb);
            }
        }
    }

    /**
     * Write an image as a PNG under the output textures folder.
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): Path under textures/ without ".png", e.g. "gui/icons".
     *         - image (BufferedImage): The image.
     * Raises:
     *     IOException: The file cannot be written.
     */
    private void write(String name, BufferedImage image) throws IOException
    {
        Path path = pngPath(outputRoot, name);
        Files.createDirectories(path.getParent());

        if (!ImageIO.write(image, "png", path.toFile()))
        {
            throw new IOException("No PNG writer for " + path);
        }

        writtenCount++;
    }

    private static Path pngPath(Path root, String name)
    {
        return root.resolve(name + ".png");
    }

    private static Path metaPath(Path root, String name)
    {
        return root.resolve(name + ".png.mcmeta");
    }
}
