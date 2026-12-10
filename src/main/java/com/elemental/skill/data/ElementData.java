package com.elemental.skill.data;

import com.elemental.skill.ESConfig;
import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.network.PacketSync;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

public class ElementData implements IExtendedEntityProperties {
    public static final String ID = "ElementalSkillData";
    public final EntityPlayer player;
    public int element = -1, level = 1, xp = 0, skill = 0, cooldown = 0, floatTicks = 0, noFall = 0;
    public final int[] cds = new int[10];
    public float energy = 100;

    public ElementData(EntityPlayer p) { this.player = p; }

    public static ElementData get(EntityPlayer p) {
        IExtendedEntityProperties d = p.getExtendedProperties(ID);
        if (d == null) { register(p); d = p.getExtendedProperties(ID); }
        return (ElementData) d;
    }

    public static void register(EntityPlayer p) {
        if (p.getExtendedProperties(ID) == null) p.registerExtendedProperties(ID, new ElementData(p));
    }

    public Element el() { return Element.get(element); }
    public float maxEnergy() { return 100 + level * 8; }
    public int xpNeeded() { return 40 + level * level * 6; }

    public void setElement(Element e) {
        element = e == null ? -1 : e.ordinal();
        level = 1; xp = 0; skill = 0; energy = maxEnergy(); cooldown = 0;
        sync();
    }

    public void addXp(int amount) {
        if (el() == null || amount <= 0) return;
        xp += (int) (amount * ESConfig.xpMultiplier);
        boolean up = false;
        while (xp >= xpNeeded() && level < ESConfig.maxLevel) {
            xp -= xpNeeded();
            level++;
            up = true;
        }
        if (level >= ESConfig.maxLevel) xp = Math.min(xp, xpNeeded());
        if (up) {
            energy = maxEnergy();
            player.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "[SISTEM] " + EnumChatFormatting.YELLOW + el().title + " naik ke Lv. " + level + "!"));
            player.worldObj.playSoundAtEntity(player, "elementalskill:levelup", 1.0F, 1.0F);
            Element e = el();
            for (int i = 0; i < e.skills.length; i++) {
                if (e.reqLevel[i] == level) {
                    player.addChatMessage(new ChatComponentText(EnumChatFormatting.AQUA + "[SISTEM] Jurus baru terbuka: " + EnumChatFormatting.WHITE + e.skills[i]));
                }
            }
        }
        sync();
    }

    public void sync() {
        if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
            ElementalSkill.net.sendTo(new PacketSync(this), (EntityPlayerMP) player);
        }
    }

    public void copyFrom(ElementData o) {
        element = o.element; level = o.level; xp = o.xp; skill = o.skill; energy = o.maxEnergy();
    }

    @Override
    public void saveNBTData(NBTTagCompound c) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("element", element);
        t.setInteger("level", level);
        t.setInteger("xp", xp);
        t.setInteger("skill", skill);
        t.setFloat("energy", energy);
        c.setTag(ID, t);
    }

    @Override
    public void loadNBTData(NBTTagCompound c) {
        if (!c.hasKey(ID)) return;
        NBTTagCompound t = c.getCompoundTag(ID);
        element = t.getInteger("element");
        level = Math.max(1, t.getInteger("level"));
        xp = t.getInteger("xp");
        skill = t.getInteger("skill");
        energy = t.getFloat("energy");
    }

    @Override
    public void init(Entity entity, World world) {}
}
