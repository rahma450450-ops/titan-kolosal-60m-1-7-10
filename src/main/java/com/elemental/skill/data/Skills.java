package com.elemental.skill.data;

import com.elemental.skill.ESConfig;
import com.elemental.skill.Element;
import com.elemental.skill.entity.EntityElementBolt;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;

public class Skills {

    public static void msg(EntityPlayer p, String s) {
        p.addChatMessage(new ChatComponentText(s));
    }

    public static void cycle(EntityPlayerMP p, ElementData d) {
        Element e = d.el();
        if (e == null) { msg(p, EnumChatFormatting.RED + "[SISTEM] Kamu belum punya elemen. Pakai Bola Elemental dulu!"); return; }
        int n = e.skills.length;
        for (int i = 1; i <= n; i++) {
            int s = (d.skill + i) % n;
            if (d.level >= e.reqLevel[s]) { d.skill = s; break; }
        }
        msg(p, EnumChatFormatting.AQUA + "[JURUS] " + EnumChatFormatting.WHITE + e.skills[d.skill] + EnumChatFormatting.GRAY + " (energi " + e.cost[d.skill] + ")");
        p.worldObj.playSoundAtEntity(p, "random.click", 0.5F, 1.6F);
        d.sync();
    }

    public static void cast(EntityPlayerMP p, ElementData d) {
        Element e = d.el();
        if (e == null) { msg(p, EnumChatFormatting.RED + "[SISTEM] Kamu belum punya elemen. Pakai Bola Elemental dulu!"); return; }
        if (d.skill >= e.skills.length) d.skill = 0;
        int s = d.skill;
        if (d.level < e.reqLevel[s]) { msg(p, EnumChatFormatting.RED + "[SISTEM] " + e.skills[s] + " butuh Lv. " + e.reqLevel[s]); return; }
        if (d.cooldown > 0) return;
        float cost = e.cost[s];
        if (!p.capabilities.isCreativeMode && d.energy < cost) { msg(p, EnumChatFormatting.RED + "[SISTEM] Energi tidak cukup!"); return; }
        boolean ok;
        switch (e) {
            case FIRE: ok = fire(p, d, s); break;
            case ICE: ok = ice(p, d, s); break;
            case WIND: ok = wind(p, d, s); break;
            case THUNDER: ok = thunder(p, d, s); break;
            case GRAVITY: ok = gravity(p, d, s); break;
            case MIST: ok = mist(p, d, s); break;
            default: ok = metal(p, d, s); break;
        }
        if (!ok) return;
        if (!p.capabilities.isCreativeMode) d.energy -= cost;
        d.cooldown = e.cooldown[s];
        d.addXp(1);
        d.sync();
        if (s >= 2) msg(p, EnumChatFormatting.GOLD + "" + EnumChatFormatting.BOLD + e.skills[s].toUpperCase() + "!!");
        p.swingItem();
    }

    // ---------------- helper ----------------
    static float dmg(ElementData d, float base) { return (base + d.level * 0.35F) * ESConfig.skillDamage; }

    static void fx(World w, String name, double x, double y, double z, int n, double sp, double speed) {
        if (w instanceof WorldServer) ((WorldServer) w).func_147487_a(name, x, y, z, n, sp, sp, sp, speed);
    }

    static Vec3 eye(EntityPlayer p) { return Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ); }

    public static EntityLivingBase lookEntity(EntityPlayer p, double range) {
        Vec3 eye = eye(p), look = p.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        List list = p.worldObj.getEntitiesWithinAABBExcludingEntity(p, p.boundingBox.addCoord(look.xCoord * range, look.yCoord * range, look.zCoord * range).expand(1.5D, 1.5D, 1.5D));
        EntityLivingBase best = null;
        double bd = range;
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase)) continue;
            Entity en = (Entity) o;
            AxisAlignedBB bb = en.boundingBox.expand(0.5D, 0.5D, 0.5D);
            MovingObjectPosition m = bb.calculateIntercept(eye, end);
            if (m != null || bb.isVecInside(eye)) {
                double dd = m == null ? 0 : eye.distanceTo(m.hitVec);
                if (dd < bd) { bd = dd; best = (EntityLivingBase) en; }
            }
        }
        return best;
    }

    static Vec3 lookPoint(EntityPlayer p, double range) {
        Vec3 eye = eye(p), look = p.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        MovingObjectPosition m = p.worldObj.rayTraceBlocks(eye, end);
        return m != null && m.hitVec != null ? m.hitVec : end;
    }

    public static List<EntityLivingBase> around(EntityPlayer p, double x, double y, double z, double r) {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        List list = p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r));
        for (Object o : list) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (e != p && e.isEntityAlive() && e.getDistanceSq(x, y, z) <= r * r) out.add(e);
        }
        return out;
    }

    static void hit(EntityPlayer p, EntityLivingBase e, float amount) {
        e.attackEntityFrom(DamageSource.causePlayerDamage(p), amount);
    }

    static void shoot(EntityPlayer p, int type, float speed, int count, float spread) {
        for (int i = 0; i < count; i++) {
            EntityElementBolt b = new EntityElementBolt(p.worldObj, p, type);
            Vec3 l = p.getLook(1.0F);
            float sx = (p.getRNG().nextFloat() - 0.5F) * spread, sy = (p.getRNG().nextFloat() - 0.5F) * spread, sz = (p.getRNG().nextFloat() - 0.5F) * spread;
            b.setThrowableHeading(l.xCoord + sx, l.yCoord + sy, l.zCoord + sz, speed, 0.0F);
            p.worldObj.spawnEntityInWorld(b);
        }
    }

    static void sound(EntityPlayer p, String s) { p.worldObj.playSoundAtEntity(p, "elementalskill:" + s, 1.0F, 0.9F + p.getRNG().nextFloat() * 0.2F); }

    static void push(Entity e, double x, double y, double z) {
        e.motionX += x; e.motionY += y; e.motionZ += z;
        e.velocityChanged = true;
    }

    // ---------------- API ----------------
    static boolean fire(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        Vec3 l = p.getLook(1.0F);
        switch (s) {
            case 0:
                shoot(p, 0, 1.8F, 1, 0);
                sound(p, "fire");
                return true;
            case 1: {
                double sp = 1.6 + d.level * 0.02;
                p.motionX = l.xCoord * sp; p.motionY = Math.max(0.35, l.yCoord * sp + 0.25); p.motionZ = l.zCoord * sp;
                p.velocityChanged = true; p.fallDistance = 0; d.noFall = 60;
                fx(w, "flame", p.posX, p.posY + 0.2, p.posZ, 30, 0.3, 0.05);
                fx(w, "largesmoke", p.posX, p.posY + 0.2, p.posZ, 10, 0.3, 0.02);
                sound(p, "jet");
                return true;
            }
            case 2: {
                double cx = p.posX + l.xCoord * 2.5, cy = p.posY + 1, cz = p.posZ + l.zCoord * 2.5;
                for (EntityLivingBase e : around(p, cx, cy, cz, 3.5)) { hit(p, e, dmg(d, 9)); e.setFire(5); push(e, l.xCoord * 0.8, 0.3, l.zCoord * 0.8); }
                for (int i = -4; i <= 4; i++) {
                    double a = Math.atan2(l.zCoord, l.xCoord) + i * 0.25;
                    fx(w, "flame", p.posX + Math.cos(a) * 2.6, cy, p.posZ + Math.sin(a) * 2.6, 8, 0.15, 0.03);
                }
                fx(w, "lava", cx, cy, cz, 6, 0.6, 0.1);
                sound(p, "slash");
                return true;
            }
            case 3: {
                p.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 400, 0));
                p.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 300, 1));
                p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 300, 1));
                for (EntityLivingBase e : around(p, p.posX, p.posY, p.posZ, 5)) { e.setFire(6); hit(p, e, dmg(d, 4)); }
                fx(w, "flame", p.posX, p.posY + 1, p.posZ, 80, 0.8, 0.08);
                fx(w, "lava", p.posX, p.posY + 1, p.posZ, 20, 0.8, 0.1);
                sound(p, "fireup");
                return true;
            }
            default: {
                Vec3 eye = eye(p);
                double len = 32;
                Vec3 end = lookPoint(p, len);
                double dist = eye.distanceTo(end);
                List<EntityLivingBase> hitList = new ArrayList<EntityLivingBase>();
                for (double t = 1; t < dist; t += 0.8) {
                    double x = eye.xCoord + l.xCoord * t, y = eye.yCoord + l.yCoord * t, z = eye.zCoord + l.zCoord * t;
                    fx(w, "flame", x, y, z, 4, 0.12, 0.01);
                    if (((int) (t * 10)) % 3 == 0) fx(w, "fireworksSpark", x, y, z, 2, 0.15, 0.02);
                    for (EntityLivingBase e : around(p, x, y, z, 1.6)) if (!hitList.contains(e)) hitList.add(e);
                }
                for (EntityLivingBase e : hitList) { hit(p, e, dmg(d, 30)); e.setFire(8); push(e, l.xCoord * 2, 0.6, l.zCoord * 2); }
                w.newExplosion(p, end.xCoord, end.yCoord, end.zCoord, 3.0F + d.level * 0.05F, false, ESConfig.griefing);
                sound(p, "dragon");
                return true;
            }
        }
    }

    // ---------------- ES ----------------
    static boolean ice(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        switch (s) {
            case 0:
                shoot(p, 1, 2.0F, 3, 0.08F);
                sound(p, "ice");
                return true;
            case 1: {
                Vec3 pt = lookPoint(p, 20);
                List<EntityLivingBase> list = around(p, pt.xCoord, pt.yCoord, pt.zCoord, 4);
                for (EntityLivingBase e : list) { hit(p, e, dmg(d, 10)); push(e, 0, 1.0, 0); e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 100, 2)); }
                for (int i = 0; i < 6; i++) {
                    double a = i / 6.0 * Math.PI * 2;
                    fx(w, "snowshovel", pt.xCoord + Math.cos(a) * 2, pt.yCoord + 1, pt.zCoord + Math.sin(a) * 2, 25, 0.3, 0.15);
                }
                fx(w, "snowballpoof", pt.xCoord, pt.yCoord + 1, pt.zCoord, 40, 1, 0.1);
                sound(p, "icecrack");
                return true;
            }
            case 2: {
                EntityLivingBase t = lookEntity(p, 24);
                if (t == null) { msg(p, EnumChatFormatting.GRAY + "Tidak ada target."); return false; }
                int bx = MathHelper.floor_double(t.posX), by = MathHelper.floor_double(t.posY), bz = MathHelper.floor_double(t.posZ);
                int h = (int) Math.ceil(t.height) + 1;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y <= h; y++) {
                    boolean shell = x != 0 || z != 0 || y == -1 || y == h;
                    if (shell && w.isAirBlock(bx + x, by + y, bz + z)) w.setBlock(bx + x, by + y, bz + z, Blocks.ice);
                }
                t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 160, 6));
                t.addPotionEffect(new PotionEffect(Potion.weakness.id, 160, 2));
                hit(p, t, dmg(d, 6));
                sound(p, "icecrack");
                return true;
            }
            default: {
                for (EntityLivingBase e : around(p, p.posX, p.posY, p.posZ, 10)) {
                    e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 200, 4));
                    e.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 200, 2));
                    hit(p, e, dmg(d, 12));
                    e.extinguish();
                }
                int px = MathHelper.floor_double(p.posX), py = MathHelper.floor_double(p.posY), pz = MathHelper.floor_double(p.posZ);
                for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = -2; y <= 1; y++) {
                    if (x * x + z * z > 64) continue;
                    if (w.getBlock(px + x, py + y, pz + z) == Blocks.water) w.setBlock(px + x, py + y, pz + z, Blocks.ice);
                    if (w.getBlock(px + x, py + y, pz + z) == Blocks.lava) w.setBlock(px + x, py + y, pz + z, Blocks.obsidian);
                }
                fx(w, "snowshovel", p.posX, p.posY + 1, p.posZ, 200, 6, 0.05);
                fx(w, "cloud", p.posX, p.posY + 0.5, p.posZ, 80, 5, 0.02);
                sound(p, "freeze");
                return true;
            }
        }
    }

    // ---------------- ANGIN ----------------
    static boolean wind(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        Vec3 l = p.getLook(1.0F);
        switch (s) {
            case 0:
                shoot(p, 2, 2.2F, 1, 0);
                sound(p, "wind");
                return true;
            case 1: {
                p.motionX = l.xCoord * 1.2; p.motionY = 1.1 + d.level * 0.01; p.motionZ = l.zCoord * 1.2;
                p.velocityChanged = true; p.fallDistance = 0; d.noFall = 100;
                fx(w, "cloud", p.posX, p.posY, p.posZ, 30, 0.6, 0.05);
                sound(p, "wind");
                return true;
            }
            case 2: {
                EntityLivingBase t = lookEntity(p, 24);
                if (t == null) { msg(p, EnumChatFormatting.GRAY + "Tidak ada target."); return false; }
                t.motionX = 0; t.motionZ = 0; t.motionY = 0.9; t.velocityChanged = true;
                t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 120, 5));
                t.addPotionEffect(new PotionEffect(Potion.weakness.id, 120, 1));
                fx(w, "cloud", t.posX, t.posY + 1, t.posZ, 40, 0.8, 0.08);
                hit(p, t, dmg(d, 5));
                sound(p, "wind");
                return true;
            }
            default: {
                Vec3 pt = lookPoint(p, 16);
                for (EntityLivingBase e : around(p, pt.xCoord, pt.yCoord, pt.zCoord, 8)) {
                    double dx = pt.xCoord - e.posX, dz = pt.zCoord - e.posZ;
                    push(e, dx * 0.15, 1.2, dz * 0.15);
                    hit(p, e, dmg(d, 10));
                }
                for (int i = 0; i < 40; i++) {
                    double a = i * 0.6, r = 0.5 + i * 0.08;
                    fx(w, "cloud", pt.xCoord + Math.cos(a) * r, pt.yCoord + i * 0.15, pt.zCoord + Math.sin(a) * r, 3, 0.1, 0.02);
                }
                sound(p, "tornado");
                return true;
            }
        }
    }

    // ---------------- PETIR ----------------
    static boolean thunder(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        Vec3 l = p.getLook(1.0F);
        switch (s) {
            case 0: {
                EntityLivingBase t = lookEntity(p, 40);
                Vec3 pt = t != null ? Vec3.createVectorHelper(t.posX, t.posY, t.posZ) : lookPoint(p, 40);
                if (pt.squareDistanceTo(p.posX, p.posY, p.posZ) < 9) { msg(p, EnumChatFormatting.GRAY + "Terlalu dekat!"); return false; }
                w.addWeatherEffect(new EntityLightningBolt(w, pt.xCoord, pt.yCoord, pt.zCoord));
                for (EntityLivingBase e : around(p, pt.xCoord, pt.yCoord, pt.zCoord, 2.5)) hit(p, e, dmg(d, 12));
                sound(p, "zap");
                return true;
            }
            case 1: {
                Vec3 eye = eye(p);
                Vec3 end = lookPoint(p, 12);
                double back = 1.0;
                double x = end.xCoord - l.xCoord * back, y = end.yCoord - l.yCoord * back, z = end.zCoord - l.zCoord * back;
                fx(w, "magicCrit", p.posX, p.posY + 1, p.posZ, 40, 0.4, 0.2);
                p.setPositionAndUpdate(x, Math.max(y, end.yCoord), z);
                p.fallDistance = 0;
                fx(w, "magicCrit", x, y + 1, z, 40, 0.4, 0.2);
                sound(p, "zap");
                return true;
            }
            default: {
                List<EntityLivingBase> list = around(p, p.posX, p.posY, p.posZ, 14);
                int n = 0;
                for (EntityLivingBase e : list) {
                    if (n++ > 12) break;
                    w.addWeatherEffect(new EntityLightningBolt(w, e.posX, e.posY, e.posZ));
                    hit(p, e, dmg(d, 20));
                }
                for (int i = 0; i < 6; i++) {
                    double a = i / 6.0 * Math.PI * 2;
                    w.addWeatherEffect(new EntityLightningBolt(w, p.posX + Math.cos(a) * 9, p.posY, p.posZ + Math.sin(a) * 9));
                }
                p.addPotionEffect(new PotionEffect(Potion.resistance.id, 60, 4));
                fx(w, "portal", p.posX, p.posY + 1, p.posZ, 200, 6, 0.5);
                sound(p, "domain");
                return true;
            }
        }
    }

    // ---------------- GRAVITASI ----------------
    static boolean gravity(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        switch (s) {
            case 0: {
                Vec3 pt = lookPoint(p, 20);
                for (EntityLivingBase e : around(p, pt.xCoord, pt.yCoord, pt.zCoord, 6)) {
                    e.motionX = 0; e.motionZ = 0; e.motionY = -2.0; e.velocityChanged = true;
                    e.fallDistance += 6;
                    e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 100, 4));
                    hit(p, e, dmg(d, 12));
                }
                fx(w, "portal", pt.xCoord, pt.yCoord + 0.5, pt.zCoord, 120, 3, 1.0);
                fx(w, "explode", pt.xCoord, pt.yCoord + 0.3, pt.zCoord, 10, 2, 0.02);
                sound(p, "gravity");
                return true;
            }
            case 1: {
                for (EntityLivingBase e : around(p, p.posX, p.posY, p.posZ, 14)) {
                    double dx = p.posX - e.posX, dy = p.posY - e.posY, dz = p.posZ - e.posZ;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.01;
                    push(e, dx / len * 1.6, 0.4 + dy / len * 0.5, dz / len * 1.6);
                }
                fx(w, "portal", p.posX, p.posY + 1, p.posZ, 150, 5, 1.5);
                sound(p, "gravity");
                return true;
            }
            default:
                d.floatTicks = 160;
                p.addPotionEffect(new PotionEffect(Potion.jump.id, 160, 3));
                p.motionY = 0.6; p.velocityChanged = true; d.noFall = 200;
                fx(w, "portal", p.posX, p.posY, p.posZ, 60, 1, 0.5);
                sound(p, "gravity");
                return true;
        }
    }

    // ---------------- KABUT ----------------
    static boolean mist(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        if (s == 0) {
            for (EntityLivingBase e : around(p, p.posX, p.posY, p.posZ, 9)) {
                e.addPotionEffect(new PotionEffect(Potion.blindness.id, 200, 0));
                e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 200, 3));
                e.addPotionEffect(new PotionEffect(Potion.weakness.id, 200, 2));
                e.addPotionEffect(new PotionEffect(Potion.confusion.id, 200, 0));
            }
            fx(w, "witchMagic", p.posX, p.posY + 1, p.posZ, 200, 6, 0.02);
            fx(w, "cloud", p.posX, p.posY + 0.5, p.posZ, 150, 6, 0.01);
            sound(p, "mist");
        } else {
            p.addPotionEffect(new PotionEffect(Potion.invisibility.id, 400, 0));
            p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 400, 1));
            fx(w, "witchMagic", p.posX, p.posY + 1, p.posZ, 80, 1, 0.02);
            sound(p, "mist");
        }
        return true;
    }

    // ---------------- LOGAM ----------------
    static boolean metal(EntityPlayerMP p, ElementData d, int s) {
        World w = p.worldObj;
        switch (s) {
            case 0: {
                EntityLivingBase t = lookEntity(p, 24);
                if (t == null) { msg(p, EnumChatFormatting.GRAY + "Tidak ada target."); return false; }
                t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 140, 9));
                t.addPotionEffect(new PotionEffect(Potion.jump.id, 140, 128));
                t.addPotionEffect(new PotionEffect(Potion.weakness.id, 140, 3));
                hit(p, t, dmg(d, 6));
                fx(w, "crit", t.posX, t.posY + 1, t.posZ, 60, 0.6, 0.3);
                sound(p, "chain");
                return true;
            }
            case 1:
                p.addPotionEffect(new PotionEffect(Potion.resistance.id, 300, 2));
                p.addPotionEffect(new PotionEffect(Potion.field_76444_x.id, 300, 3));
                fx(w, "crit", p.posX, p.posY + 1, p.posZ, 80, 1, 0.3);
                sound(p, "clang");
                return true;
            default:
                shoot(p, 3, 2.4F, 5, 0.15F);
                sound(p, "clang");
                return true;
        }
    }
}
