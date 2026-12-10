package com.elemental.skill;

import com.elemental.skill.block.BlockMeteorOre;
import com.elemental.skill.command.CommandElemental;
import com.elemental.skill.data.ESEvents;
import com.elemental.skill.data.WorldFx;
import com.elemental.skill.entity.*;
import com.elemental.skill.item.*;
import com.elemental.skill.network.PacketAnim;
import com.elemental.skill.network.PacketCast;
import com.elemental.skill.network.PacketSync;
import com.elemental.skill.proxy.CommonProxy;
import com.elemental.skill.world.WorldGenMeteor;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.EnumHelper;

@Mod(modid = ElementalSkill.MODID, name = "Elemental Skill", version = "2.0.0")
public class ElementalSkill {
    public static final String MODID = "elementalskill";

    @Mod.Instance(MODID)
    public static ElementalSkill instance;

    @SidedProxy(clientSide = "com.elemental.skill.proxy.ClientProxy", serverSide = "com.elemental.skill.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper net;
    public static CreativeTabs tab;
    public static Item orb, gauntlet, crabArm, beastCore, summoner, recordFight, recordOrdo, recordSoulless, qabuSword, aoiSword, kunai, matcha, yakisoba;
    public static Block meteorOre;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        ESConfig.load(e.getSuggestedConfigurationFile());
        tab = new CreativeTabs("elementalskill") {
            @Override
            public Item getTabIconItem() { return gauntlet; }
        };
        orb = new ItemElementOrb();
        gauntlet = new ItemGauntlet();
        crabArm = new ItemCrabArm();
        beastCore = new ItemBeastCore();
        summoner = new ItemSummoner();
        recordFight = new ItemESRecord("tema_tarung");
        recordOrdo = new ItemESRecord("ordo_kurotsuki");
        recordSoulless = new ItemESRecord("tanpa_jiwa");
        qabuSword = new ItemQabuSword();
        aoiSword = new ItemSword(EnumHelper.addToolMaterial("ES_AOI", 3, 1800, 8.0F, 4.0F, 18)).setUnlocalizedName("es_aoi_sword").setTextureName(MODID + ":aoi_sword").setCreativeTab(tab);
        kunai = new ItemKunai();
        matcha = new ItemFood(4, 0.4F, false).setAlwaysEdible().setUnlocalizedName("es_matcha").setTextureName(MODID + ":matcha").setCreativeTab(tab);
        yakisoba = new ItemFood(8, 0.8F, false).setUnlocalizedName("es_yakisoba").setTextureName(MODID + ":yakisoba").setCreativeTab(tab);
        GameRegistry.registerItem(orb, "element_orb");
        GameRegistry.registerItem(gauntlet, "gauntlet");
        GameRegistry.registerItem(crabArm, "crab_arm");
        GameRegistry.registerItem(beastCore, "beast_core");
        GameRegistry.registerItem(summoner, "summoner");
        GameRegistry.registerItem(recordFight, "record_tema_tarung");
        GameRegistry.registerItem(recordOrdo, "record_ordo_kurotsuki");
        GameRegistry.registerItem(recordSoulless, "record_tanpa_jiwa");
        GameRegistry.registerItem(qabuSword, "qabu_sword");
        GameRegistry.registerItem(aoiSword, "aoi_sword");
        GameRegistry.registerItem(kunai, "kunai");
        GameRegistry.registerItem(matcha, "matcha_ice_cream");
        GameRegistry.registerItem(yakisoba, "yakisoba_bread");
        meteorOre = new BlockMeteorOre();
        GameRegistry.registerBlock(meteorOre, "meteor_ore");

        net = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        net.registerMessage(PacketSync.Handler.class, PacketSync.class, 0, Side.CLIENT);
        net.registerMessage(PacketCast.Handler.class, PacketCast.class, 1, Side.SERVER);
        net.registerMessage(PacketAnim.Handler.class, PacketAnim.class, 2, Side.CLIENT);

        int id = 0;
        EntityRegistry.registerModEntity(EntityElementBolt.class, "ElementBolt", id++, this, 64, 1, true);
        EntityRegistry.registerModEntity(EntityHero.class, "Karakter", id++, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityLittleDemon.class, "IblisKecil", id++, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntitySoulless.class, "MakhlukTanpaJiwa", id++, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityIronWolf.class, "SerigalaBesi", id++, this, 100, 3, true);
        EntityRegistry.registerModEntity(EntityRazorMantis.class, "RazorMantis", id++, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityObsidianJuggernaut.class, "ObsidianJuggernaut", id++, this, 100, 3, true);

        if (ESConfig.spawnWolf > 0) EntityRegistry.addSpawn(EntityIronWolf.class, ESConfig.spawnWolf, 1, 3, EnumCreatureType.monster, BiomeGenBase.plains, BiomeGenBase.forest, BiomeGenBase.taiga, BiomeGenBase.extremeHills, BiomeGenBase.forestHills);
        if (ESConfig.spawnMantis > 0) EntityRegistry.addSpawn(EntityRazorMantis.class, ESConfig.spawnMantis, 1, 1, EnumCreatureType.monster, BiomeGenBase.jungle, BiomeGenBase.swampland, BiomeGenBase.beach, BiomeGenBase.river);
        if (ESConfig.spawnJuggernaut > 0) EntityRegistry.addSpawn(EntityObsidianJuggernaut.class, ESConfig.spawnJuggernaut, 1, 1, EnumCreatureType.monster, BiomeGenBase.extremeHills, BiomeGenBase.mesa, BiomeGenBase.desert);
        if (ESConfig.spawnOrdo > 0) EntityRegistry.addSpawn(EntityHero.class, ESConfig.spawnOrdo, 1, 2, EnumCreatureType.monster, BiomeGenBase.plains, BiomeGenBase.forest, BiomeGenBase.desert, BiomeGenBase.savanna);
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ESEvents ev = new ESEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
        FMLCommonHandler.instance().bus().register(new WorldFx());
        GameRegistry.registerWorldGenerator(new WorldGenMeteor(), 5);

        GameRegistry.addRecipe(new ItemStack(gauntlet), "GBG", "IRI", " I ", 'G', Items.gold_ingot, 'B', Items.blaze_powder, 'I', Items.iron_ingot, 'R', Items.redstone);
        GameRegistry.addRecipe(new ItemStack(crabArm), " II", "IBI", "SI ", 'I', Items.iron_ingot, 'B', Blocks.iron_block, 'S', Items.stick);
        GameRegistry.addRecipe(new ItemStack(qabuSword), "  O", " B ", "S  ", 'O', Blocks.obsidian, 'B', Blocks.iron_block, 'S', Items.stick);
        GameRegistry.addShapelessRecipe(new ItemStack(kunai, 4), Items.iron_ingot, Items.stick, Items.flint);
        GameRegistry.addShapelessRecipe(new ItemStack(matcha, 2), Items.sugar, Items.snowball, new ItemStack(Items.dye, 1, 2), Items.milk_bucket);
        GameRegistry.addShapelessRecipe(new ItemStack(yakisoba), Items.bread, Items.wheat, Items.cooked_porkchop);
        Object[] cores = {Items.blaze_rod, Blocks.packed_ice, Items.feather, Blocks.iron_block, Blocks.stone, Items.glowstone_dust, Blocks.obsidian, Items.ender_pearl, new ItemStack(Items.dye, 1, 4), Items.ghast_tear, Items.coal, Blocks.noteblock};
        for (int i = 0; i < cores.length; i++) GameRegistry.addRecipe(new ItemStack(orb, 1, i), " X ", "XDX", " X ", 'X', cores[i], 'D', Items.diamond);
        // Gulungan panggil
        for (Hero h : Hero.values()) {
            ItemStack out = new ItemStack(summoner, 1, h.ordinal());
            if (h.power != null) GameRegistry.addShapelessRecipe(out, Items.paper, new ItemStack(orb, 1, h.power.ordinal()), new ItemStack(beastCore, 1, h.boss() ? 2 : 1));
            else if (h == Hero.QABU) GameRegistry.addShapelessRecipe(out, Items.paper, Blocks.iron_block, new ItemStack(beastCore, 1, 2));
            else if (h == Hero.RUKNO) GameRegistry.addShapelessRecipe(out, Items.paper, new ItemStack(kunai), new ItemStack(beastCore, 1, 1));
            else GameRegistry.addShapelessRecipe(out, Items.paper, Items.book, new ItemStack(Items.dye, 1, h.ordinal() % 16));
        }
        int H = ItemSummoner.HEROES;
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H), Items.paper, Items.egg, Items.blaze_powder);
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 1), Items.paper, Items.nether_star, Items.bone);
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 2), Items.paper, Items.iron_ingot, new ItemStack(beastCore, 1, 0));
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 3), Items.paper, Blocks.iron_block, Items.nether_star);
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 4), Items.paper, Items.spider_eye, new ItemStack(beastCore, 1, 0));
        GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 5), Items.paper, Blocks.obsidian, new ItemStack(beastCore, 1, 1));
        for (int i = 0; i < 4; i++) GameRegistry.addShapelessRecipe(new ItemStack(summoner, 1, H + 6 + i), Items.paper, Items.gunpowder, new ItemStack(beastCore, 1, 0), new ItemStack(orb, 1, Element.RIKU.ordinal() + i));
        for (int i = 0; i < 3; i++) GameRegistry.addShapelessRecipe(new ItemStack(beastCore, 1, i + 1), new ItemStack(beastCore, 1, i), new ItemStack(beastCore, 1, i), new ItemStack(beastCore, 1, i), new ItemStack(beastCore, 1, i));
        GameRegistry.addRecipe(new ItemStack(recordFight), " C ", "CRC", " C ", 'C', new ItemStack(beastCore, 1, 0), 'R', Items.record_13);
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandElemental());
    }
}
