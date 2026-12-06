package com.titan.kolosal.command;

import java.util.List;

import com.titan.kolosal.item.ItemTitanSerum;
import com.titan.kolosal.item.ItemTitanSpawner;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/** /titankolosal [liar|ubah] */
public class CommandSummonTitan extends CommandBase {
    @Override
    public String getCommandName() {
        return "titankolosal";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/titankolosal [liar|ubah]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender s, String[] args) {
        String mode = args.length > 0 ? args[0] : "liar";
        World w = s.getEntityWorld();
        if ("ubah".equalsIgnoreCase(mode) || "transform".equalsIgnoreCase(mode)) {
            EntityPlayerMP p = getCommandSenderAsPlayer(s);
            if (p.ridingEntity != null) throw new WrongUsageException("Turun dulu sebelum berubah!");
            ItemTitanSerum.transform(w, p);
            return;
        }
        if (!"liar".equalsIgnoreCase(mode) && !"wild".equalsIgnoreCase(mode)) throw new WrongUsageException(getCommandUsage(s));
        float yaw = 0.0F;
        double x, y, z;
        if (s instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) s;
            yaw = p.rotationYaw;
            x = p.posX; y = p.posY; z = p.posZ;
        } else {
            ChunkCoordinates c = s.getPlayerCoordinates();
            x = c.posX + 0.5D; y = c.posY; z = c.posZ + 0.5D;
        }
        ItemTitanSpawner.spawnWildTitan(w, x, y, z, yaw);
        s.addChatMessage(new ChatComponentText("Titan Kolosal 60M dipanggil!"));
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender s, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "liar", "ubah") : null;
    }
}
