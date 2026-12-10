package com.elemental.skill;

import com.elemental.skill.block.BlockMeteorOre;
import com.elemental.skill.command.CommandElemental;
import com.elemental.skill.data.ESEvents;
import com.elemental.skill.entity.*;
import com.elemental.skill.item.*;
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
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = ElementalSkill.MODID, name = "Elemental Skill", version = "1.0.0")
public class ElementalSkill {
    public static final String MODID = "elementalskill";

    @Mod.Instance(MODID)
    public static ElementalSkill instance;

    @SidedProxy(clientSide = "com.elemental.skill.proxy.ClientProxy", serverSide = "com.elemental.skill.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper net;
    public static CreativeTabs tab;
    public static Item orb, gauntlet, crabArm, beastCore, summoner, recordFight, recordOrdo, recordSoulless;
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
        GameRegistry.registerItem(orb, "element_orb");
        GameRegistry.registerItem(gauntlet, "gauntlet");
        GameRegistry.registerItem(crabArm, "crab_arm");
        GameRegistry.registerItem(beastCore, "beast_core");
        GameRegistry.registerItem(summoner, "summoner");
        GameRegistry.registerItem(recordFight, "record_tema_tarung");
        GameRegistry.registerItem(recordOrdo, "record_ordo_kurotsuki");
        GameRegistry.registerItem(recordSoulless, "record_tanpa_jiwa");
        meteorOre = new BlockMeteorOre();
        GameRegistry.registerBlock(meteorOre, "meteor_ore");

        net = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        net.registerMessage(PacketSync.Handler.class, PacketSync.class, 0, Side.CLIENT);
        net.registerMessage(PacketCast.Handler.class, PacketCast.class, 1, Side.SERVER);

        int id = 0;
        EntityRegistry.registerModEntity(EntityElementBolt.class, "ElementBolt", id++, this, 64, 1, true);
        mob(EntityLittleDemon.class, "IblisKecil", id++, 0xF4A0A8, 0x3A1A34);
        mob(EntityRyoji.class, "RyojiTachibana", id++, 0x1A1A22, 0xB080FF);
        mob(EntitySoulless.class, "MakhlukTanpaJiwa", id++, 0xF0F2F0, 0xD02A2A);
        mob(EntityPortMonster.class, "MonsterPelabuhan", id++, 0x2A4A3A, 0xE0A020);

        if (ESConfig.spawnDemon > 0) {
            EntityRegistry.addSpawn(EntityLittleDemon.class, ESConfig.spawnDemon, 1, 1, EnumCreatureType.monster, BiomeGenBase.hell, BiomeGenBase.desert, BiomeGenBase.plains, BiomeGenBase.forest);
        }
        if (ESConfig.spawnPortMonster > 0) {
            EntityRegistry.addSpawn(EntityPortMonster.class, ESConfig.spawnPortMonster, 1, 1, EnumCreatureType.monster, BiomeGenBase.beach, BiomeGenBase.ocean, BiomeGenBase.swampland, BiomeGenBase.river);
        }
        proxy.preInit();
    }

    private void mob(Class<? extends EntityLiving> c, String name, int id, int bg, int fg) {
        EntityRegistry.registerModEntity(c, name, id, this, 80, 3, true);
        int gid = EntityRegistry.findGlobalUniqueEntityId();
        EntityRegistry.registerGlobalEntityID(c, name, gid, bg, fg);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ESEvents ev = new ESEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
        GameRegistry.registerWorldGenerator(new WorldGenMeteor(), 5);

        GameRegistry.addRecipe(new ItemStack(gauntlet), "GBG", "IRI", " I ", 'G', Items.gold_ingot, 'B', Items.blaze_powder, 'I', Items.iron_ingot, 'R', Items.redstone);
        GameRegistry.addRecipe(new ItemStack(crabArm), " II", "IBI", "SI ", 'I', Items.iron_ingot, 'B', Blocks.iron_block, 'S', Items.stick);
        Object[] cores = {Items.blaze_rod, Blocks.packed_ice, Items.feather, Items.glowstone_dust, Blocks.obsidian, Items.ghast_tear, Blocks.iron_block};
        for (int i = 0; i < cores.length; i++) {
            GameRegistry.addRecipe(new ItemStack(orb, 1, i), " X ", "XDX", " X ", 'X', cores[i], 'D', Items.diamond);
        }
        GameRegistry.addRecipe(new ItemStack(summoner, 1, 0), "GLG", "LDL", "GLG", 'G', Items.gold_ingot, 'L', Items.glowstone_dust, 'D', Items.diamond);
        GameRegistry.addRecipe(new ItemStack(summoner, 1, 1), "BOB", "ONO", "BOB", 'B', Items.bone, 'O', Blocks.obsidian, 'N', Items.nether_star);
        GameRegistry.addRecipe(new ItemStack(summoner, 1, 2), " E ", "EPE", " E ", 'E', Items.egg, 'P', Items.blaze_powder);
        GameRegistry.addShapelessRecipe(new ItemStack(beastCore, 1, 1), new ItemStack(beastCore, 1, 0), new ItemStack(beastCore, 1, 0), new ItemStack(beastCore, 1, 0), new ItemStack(beastCore, 1, 0));
        GameRegistry.addShapelessRecipe(new ItemStack(beastCore, 1, 2), new ItemStack(beastCore, 1, 1), new ItemStack(beastCore, 1, 1), new ItemStack(beastCore, 1, 1), new ItemStack(beastCore, 1, 1));
        GameRegistry.addRecipe(new ItemStack(recordFight), " C ", "CRC", " C ", 'C', new ItemStack(beastCore, 1, 0), 'R', Items.record_13);
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandElemental());
    }
}
