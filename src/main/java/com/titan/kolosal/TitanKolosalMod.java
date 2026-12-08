package com.titan.kolosal;

import com.titan.kolosal.command.CommandSummonTitan;
import com.titan.kolosal.entity.EntityTitanKolosal;
import com.titan.kolosal.entity.EntityTitanRodReis;
import com.titan.kolosal.item.ItemODMAntiTitanBlade;
import com.titan.kolosal.item.ItemTitanSerum;
import com.titan.kolosal.item.ItemRodReisSpawner;
import com.titan.kolosal.item.ItemTitanSpawner;
import com.titan.kolosal.network.PacketTitan;
import com.titan.kolosal.proxy.CommonProxy;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.EnumHelper;

@Mod(modid = TitanKolosalMod.MODID, name = TitanKolosalMod.NAME, version = TitanKolosalMod.VERSION)
public class TitanKolosalMod {
    public static final String MODID = "titankolosal";
    public static final String NAME = "Titan Kolosal 60M";
    public static final String VERSION = "2.0.0";

    @Instance(MODID)
    public static TitanKolosalMod instance;

    @SidedProxy(clientSide = "com.titan.kolosal.proxy.ClientProxy", serverSide = "com.titan.kolosal.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper network;

    public static Item itemTitanSpawner;
    public static Item itemTitanSerum;
    public static Item itemOdmBlade;
    public static Item itemRodReisSpawner;
    public static Item itemYmirSpawner;

    /** Panas tubuh Rod Reis. Damage api, jadi Potion Fire Resistance melindungi. */
    public static final net.minecraft.util.DamageSource DMG_HEAT =
            new net.minecraft.util.DamageSource("titanHeat").setFireDamage();
    public static final Item.ToolMaterial MATERIAL_ODM = EnumHelper.addToolMaterial("TK_ULTRACARBON", 3, 1800, 10.0F, 5.0F, 18);

    public static final CreativeTabs TAB_TITAN = new CreativeTabs("tabTitanKolosal") {
        @Override
        public Item getTabIconItem() {
            return itemTitanSerum;
        }
    };

    @EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        TitanConfig.load(e.getSuggestedConfigurationFile());

        itemTitanSpawner = new ItemTitanSpawner().setUnlocalizedName("titanSpawner")
                .setTextureName(MODID + ":titan_spawner").setCreativeTab(TAB_TITAN);
        itemTitanSerum = new ItemTitanSerum().setUnlocalizedName("titanSerum")
                .setTextureName(MODID + ":titan_serum").setCreativeTab(TAB_TITAN);
        itemOdmBlade = new ItemODMAntiTitanBlade(MATERIAL_ODM).setUnlocalizedName("odmBlade")
                .setTextureName(MODID + ":odm_blade").setCreativeTab(TAB_TITAN);
        GameRegistry.registerItem(itemTitanSpawner, "titan_spawner");
        GameRegistry.registerItem(itemTitanSerum, "titan_serum");
        GameRegistry.registerItem(itemOdmBlade, "odm_blade");
        itemRodReisSpawner = new ItemRodReisSpawner().setUnlocalizedName("rodReisSpawner")
                .setTextureName(MODID + ":rodreis_spawner").setCreativeTab(TAB_TITAN);
        GameRegistry.registerItem(itemRodReisSpawner, "rodreis_spawner");
        itemYmirSpawner = new com.titan.kolosal.item.ItemYmirSpawner().setUnlocalizedName("ymirSpawner")
                .setTextureName(MODID + ":ymir_spawner").setCreativeTab(TAB_TITAN);
        GameRegistry.registerItem(itemYmirSpawner, "ymir_spawner");

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketTitan.Handler.class, PacketTitan.class, 0, Side.SERVER);
    }

    @EventHandler
    public void init(FMLInitializationEvent e) {
        // tracking range 160, update tiap 2 tick, kirim velocity
        EntityRegistry.registerModEntity(EntityTitanKolosal.class, "TitanKolosal", 0, this, 160, 2, true);
        EntityRegistry.registerModEntity(EntityTitanRodReis.class, "TitanRodReis", 1, this, 160, 2, true);
        EntityRegistry.registerModEntity(com.titan.kolosal.entity.EntityTitanYmir.class, "TitanYmir", 2, this, 160, 2, true);

        GameRegistry.addRecipe(new ItemStack(itemTitanSpawner), "RGR", "GNG", "RGR",
                'R', Blocks.redstone_block, 'G', Items.ghast_tear, 'N', Items.diamond);
        GameRegistry.addRecipe(new ItemStack(itemTitanSerum), " B ", "GLG", " E ",
                'B', Items.blaze_powder, 'G', Items.gold_ingot, 'L', Items.glass_bottle, 'E', Items.emerald);
        GameRegistry.addRecipe(new ItemStack(itemOdmBlade), "  I", " I ", "S  ",
                'I', Items.iron_ingot, 'S', Items.stick);
        GameRegistry.addRecipe(new ItemStack(itemYmirSpawner), "GBG", "BNB", "GBG",
                'G', Blocks.gold_block, 'B', Items.bone, 'N', Items.nether_star);
        GameRegistry.addRecipe(new ItemStack(itemRodReisSpawner), "BGB", "GNG", "BGB",
                'B', Items.bone, 'G', Items.ghast_tear, 'N', Items.nether_star);

        TitanEvents events = new TitanEvents();
        MinecraftForge.EVENT_BUS.register(events);
        proxy.init();
    }

    @EventHandler
    public void serverLoad(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandSummonTitan());
    }
}
