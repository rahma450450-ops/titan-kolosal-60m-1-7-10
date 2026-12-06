package com.nuklir.command;

import java.util.List;

import com.nuklir.NuklirConfig;
import com.nuklir.entity.EntityNukeBlast;
import com.nuklir.entity.EntityNukePrimed;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/** /nuklir [radius] | /nuklir bom [detik] */
public class CommandNuke extends CommandBase {
    @Override
    public String getCommandName() {
        return "nuklir";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/nuklir [radius] | /nuklir bom [detik]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender s, String[] args) {
        World w = s.getEntityWorld();
        ChunkCoordinates c = s.getPlayerCoordinates();
        double x = c.posX + 0.5D, y = c.posY, z = c.posZ + 0.5D;

        if (args.length > 0 && ("bom".equalsIgnoreCase(args[0]) || "bomb".equalsIgnoreCase(args[0]))) {
            int fuse = args.length > 1 ? Math.max(1, Math.min(600, parseInt(s, args[1]))) * 20 : NuklirConfig.defaultFuseTicks();
            w.spawnEntityInWorld(new EntityNukePrimed(w, x, y, z, fuse));
            s.addChatMessage(new ChatComponentText("Bom nuklir dinyalakan: " + (fuse / 20) + " detik."));
            return;
        }

        int radius = NuklirConfig.destroyRadius;
        if (args.length > 0) {
            radius = NuklirConfig.clampRadius(parseInt(s, args[0]));
        }
        if (args.length > 1) throw new WrongUsageException(getCommandUsage(s));
        w.spawnEntityInWorld(new EntityNukeBlast(w, x, y, z, radius));
        s.addChatMessage(new ChatComponentText("Ledakan nuklir radius " + radius + " blok ("
                + String.format("%.1f", radius / 1000.0D) + " km), gelombang api " + NuklirConfig.waveSpeedKmh + " km/jam."));
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender s, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "bom", "70", "500", "1000", "3000") : null;
    }
}
