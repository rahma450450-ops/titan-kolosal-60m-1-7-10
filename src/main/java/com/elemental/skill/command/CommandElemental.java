package com.elemental.skill.command;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import java.util.List;

public class CommandElemental extends CommandBase {
    @Override
    public String getCommandName() { return "elemental"; }

    @Override
    public String getCommandUsage(ICommandSender s) { return "/elemental <set api|es|angin|logam|tanah|petir|gravitasi|bayangan_kinetik|api_biru|kabut|bayangan|sonik> | <level N> | <reset> | <info> | <kit>"; }

    @Override
    public int getRequiredPermissionLevel() { return 2; }

    @Override
    public void processCommand(ICommandSender s, String[] a) {
        if (a.length == 0) throw new WrongUsageException(getCommandUsage(s));
        EntityPlayerMP p = getCommandSenderAsPlayer(s);
        ElementData d = ElementData.get(p);
        String c = a[0].toLowerCase();
        if (c.equals("set") && a.length > 1) {
            Element e = Element.byName(a[1]);
            if (e == null) throw new WrongUsageException(getCommandUsage(s));
            d.setElement(e);
            p.addChatMessage(new ChatComponentText("§6[SISTEM] Elemen diatur ke " + e.title));
        } else if (c.equals("level") && a.length > 1) {
            d.level = parseIntBounded(s, a[1], 1, 999);
            d.xp = 0;
            d.energy = d.maxEnergy();
            p.addChatMessage(new ChatComponentText("§6[SISTEM] Level diatur ke " + d.level));
        } else if (c.equals("reset")) {
            d.element = -1; d.level = 1; d.xp = 0; d.skill = 0;
            p.addChatMessage(new ChatComponentText("§6[SISTEM] Data elemen direset."));
        } else if (c.equals("kit")) {
            p.inventory.addItemStackToInventory(new ItemStack(ElementalSkill.gauntlet));
            p.inventory.addItemStackToInventory(new ItemStack(ElementalSkill.crabArm));
            p.inventory.addItemStackToInventory(new ItemStack(ElementalSkill.qabuSword));
            p.inventory.addItemStackToInventory(new ItemStack(ElementalSkill.kunai, 16));
        } else {
            Element e = d.el();
            p.addChatMessage(new ChatComponentText("§6[SISTEM] Elemen: " + (e == null ? "-" : e.title) + " | Lv. " + d.level + " | XP " + d.xp + "/" + d.xpNeeded() + " | Energi " + (int) d.energy + "/" + (int) d.maxEnergy()));
        }
        d.sync();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender s, String[] a) {
        if (a.length == 1) return getListOfStringsMatchingLastWord(a, "set", "level", "reset", "info", "kit");
        if (a.length == 2 && a[0].equalsIgnoreCase("set")) { String[] n = new String[Element.values().length]; for (int i = 0; i < n.length; i++) n[i] = Element.values()[i].nameId; return getListOfStringsMatchingLastWord(a, n); }
        return null;
    }
}
