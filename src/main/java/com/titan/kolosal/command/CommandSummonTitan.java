package com.titan.kolosal.command;

import java.util.List;

import com.titan.kolosal.item.ItemRodReisSpawner;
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
        return "/titankolosal [liar|ubah|rodreis|ymir]";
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
        if ("ymir".equalsIgnoreCase(mode)) {
            float yy = 0.0F;
            double ax, ay, az;
            if (s instanceof EntityPlayerMP) {
                EntityPlayerMP pp = (EntityPlayerMP) s;
                yy = pp.rotationYaw;
                ax = pp.posX; ay = pp.posY; az = pp.posZ;
            } else {
                ChunkCoordinates cc = s.getPlayerCoordinates();
                ax = cc.posX + 0.5D; ay = cc.posY; az = cc.posZ + 0.5D;
            }
            com.titan.kolosal.item.ItemYmirSpawner.spawn(w, ax, ay, az, yy);
            s.addChatMessage(new ChatComponentText("Titan Ymir Fritz dipanggil!"));
            return;
        }
        if ("rodreis".equalsIgnoreCase(mode) || "rod".equalsIgnoreCase(mode)) {
            float ry = 0.0F;
            double rx2, ry2, rz2;
            if (s instanceof EntityPlayerMP) {
                EntityPlayerMP pp = (EntityPlayerMP) s;
                ry = pp.rotationYaw;
                rx2 = pp.posX; ry2 = pp.posY; rz2 = pp.posZ;
            } else {
                ChunkCoordinates cc = s.getPlayerCoordinates();
                rx2 = cc.posX + 0.5D; ry2 = cc.posY; rz2 = cc.posZ + 0.5D;
            }
            ItemRodReisSpawner.spawn(w, rx2, ry2, rz2, ry);
            s.addChatMessage(new ChatComponentText("Titan Rod Reis dipanggil!"));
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
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "liar", "ubah", "rodreis", "ymir") : null;
    }
}
