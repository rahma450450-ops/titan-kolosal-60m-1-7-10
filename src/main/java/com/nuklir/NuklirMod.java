package com.nuklir;

import com.nuklir.block.BlockNukeBomb;
import com.nuklir.command.CommandNuke;
import com.nuklir.entity.EntityNukeBlast;
import com.nuklir.entity.EntityNukePrimed;
import com.nuklir.item.ItemDetonator;
import com.nuklir.proxy.CommonProxy;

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
import cpw.mods.fml.relauncher.Side;
import com.nuklir.network.PacketNukeState;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

@Mod(modid = NuklirMod.MODID, name = NuklirMod.NAME, version = NuklirMod.VERSION)
public class NuklirMod {
    public static final String MODID = "nuklir";
    public static final String NAME = "Nuklir";
    public static final String VERSION = "1.0.0";

    @Instance(MODID)
    public static NuklirMod instance;

    @SidedProxy(clientSide = "com.nuklir.proxy.ClientProxy", serverSide = "com.nuklir.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper network;

    public static Block blockNuke;
    public static Item itemDetonator;

    public static final DamageSource DMG_BLAST = new DamageSource("nuklirLedakan").setExplosion().setDamageBypassesArmor();
    public static final DamageSource DMG_HEAT = new DamageSource("nuklirPanas").setFireDamage().setDamageBypassesArmor();
    public static final DamageSource DMG_RAD = new DamageSource("nuklirRadiasi").setDamageBypassesArmor();

    public static final CreativeTabs TAB = new CreativeTabs("tabNuklir") {
        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(blockNuke);
        }
    };

    @EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        NuklirConfig.load(e.getSuggestedConfigurationFile());
        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketNukeState.Handler.class, PacketNukeState.class, 0, Side.CLIENT);

        blockNuke = new BlockNukeBomb().setBlockName("nukeBomb").setCreativeTab(TAB);
        GameRegistry.registerBlock(blockNuke, com.nuklir.item.ItemBlockNuke.class, "nuke_bomb");
        GameRegistry.registerTileEntity(com.nuklir.block.TileEntityNukeBomb.class, MODID + "_bomb");

        itemDetonator = new ItemDetonator().setUnlocalizedName("detonator")
                .setTextureName(MODID + ":detonator").setCreativeTab(TAB);
        GameRegistry.registerItem(itemDetonator, "detonator");
    }

    @EventHandler
    public void init(FMLInitializationEvent e) {
        EntityRegistry.registerModEntity(EntityNukePrimed.class, "NukePrimed", 0, this, 128, 4, true);
        EntityRegistry.registerModEntity(EntityNukeBlast.class, "NukeBlast", 1, this, 256, 2, true);

        GameRegistry.addRecipe(new ItemStack(blockNuke), "TRT", "RGR", "TRT",
                'T', Blocks.tnt, 'R', Items.redstone, 'G', Blocks.gold_block);
        GameRegistry.addRecipe(new ItemStack(itemDetonator), "R  ", "IRI", "ISI",
                'R', Items.redstone, 'I', Items.iron_ingot, 'S', Blocks.stone_button);

        // ledakan menahan chunk pusatnya tetap dimuat. Setelah world dimuat ulang tiket lama
        // dilepas: kerusakan blok memang tidak dilanjutkan, hanya zona radiasinya.
        ForgeChunkManager.setForcedChunkLoadingCallback(this, new ForgeChunkManager.LoadingCallback() {
            @Override
            public void ticketsLoaded(java.util.List<ForgeChunkManager.Ticket> tickets, World world) {
                for (ForgeChunkManager.Ticket t : tickets) ForgeChunkManager.releaseTicket(t);
            }
        });

        proxy.init();
    }

    /** Blok mod lain yang ikut rusak kena EMP, dari config. Dibangun sekali saat pertama dipakai. */
    private static java.util.HashSet<Block> extraEmp;

    public static boolean isExtraEmpBlock(Block b) {
        if (NuklirConfig.empExtraBlocks.length == 0) return false;
        if (extraEmp == null) {
            extraEmp = new java.util.HashSet<Block>();
            for (String name : NuklirConfig.empExtraBlocks) {
                int i = name.indexOf(':');
                if (i <= 0) continue;
                Block found = GameRegistry.findBlock(name.substring(0, i).trim(), name.substring(i + 1).trim());
                if (found != null) extraEmp.add(found);
            }
        }
        return extraEmp.contains(b);
    }

    @EventHandler
    public void serverLoad(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandNuke());
    }
}
