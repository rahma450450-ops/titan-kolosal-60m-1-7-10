package com.elemental.skill.data;

import com.elemental.skill.ESConfig;
import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntityElementBolt;
import com.elemental.skill.entity.EntityHero;
import com.elemental.skill.entity.EntityLittleDemon;
import com.elemental.skill.network.PacketAnim;
import cpw.mods.fml.common.network.NetworkRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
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

/** Mesin jurus: dipakai pemain (lewat Sarung Tangan / tombol) dan NPC karakter. */
public class Skills {
    public static final int P_NONE = 0, P_POINT = 1, P_PALMS = 2, P_SLAM = 3, P_RAISE = 4, P_GROUND = 5, P_DASH = 6, P_PUNCH = 7, P_SLASH = 8, P_THROW = 9, P_GRAB = 10, P_GUARD = 11;

    // ======================= pemain =======================
    public static void msg(EntityPlayer p, String s) { p.addChatMessage(new ChatComponentText(s)); }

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
        if (d.cds[s] > 0) { msg(p, EnumChatFormatting.GRAY + e.skills[s] + " masih cooldown " + (d.cds[s] / 20 + 1) + " detik."); return; }
        if (buffOf(p, "es_silence") > 0) { msg(p, EnumChatFormatting.DARK_PURPLE + "[SISTEM] Medan elektromagnetik mengacaukan aliran energimu!"); return; }
        boolean limit = e == Element.RENJI && s == 7;
        if (limit && !p.capabilities.isCreativeMode && p.getHealth() > p.getMaxHealth() * 0.35F) {
            msg(p, EnumChatFormatting.RED + "[SISTEM] Limit Breaker hanya terbuka saat inang sekarat (HP 35% ke bawah)."); return;
        }
        float cost = e.cost[s];
        if (!p.capabilities.isCreativeMode && d.energy < cost) { msg(p, EnumChatFormatting.RED + "[SISTEM] Energi tidak cukup!"); return; }
        if (!use(p, e, s, d.level, null)) return;
        if (!p.capabilities.isCreativeMode) d.energy -= cost;
        d.cds[s] = e.cooldown[s];
        d.cooldown = Math.min(e.cooldown[s], 8);
        d.addXp(1);
        d.sync();
        if (s >= 1) msg(p, EnumChatFormatting.GOLD + "" + EnumChatFormatting.BOLD + e.skills[s].toUpperCase() + "!!");
    }

    // ======================= fakta / pihak =======================
    /** 0 = pihak pemain/Sektor Nol, 1 = musuh, 2 = netral (hewan, warga) */
    public static int side(Entity e) {
        if (e instanceof EntityPlayer) return 0;
        if (e instanceof EntityHero) return ((EntityHero) e).isEnemy() ? 1 : 0;
        if (e instanceof EntityLittleDemon) return ((EntityLittleDemon) e).isTamed() ? 0 : 2;
        if (e instanceof EntityTameable && ((EntityTameable) e).isTamed()) return 0;
        if (e instanceof IMob) return 1;
        return 2;
    }

    public static boolean hostile(EntityLivingBase c, Entity e) {
        if (e == c || !(e instanceof EntityLivingBase) || !e.isEntityAlive()) return false;
        int a = side(c), b = side(e);
        if (a == 1) return b == 0;          // musuh menyerang pemain & sekutu
        if (a == 0) return b == 1;          // kita menyerang musuh saja (hewan & warga aman)
        return b != 2;
    }

    public static List<EntityLivingBase> allAround(World w, double x, double y, double z, double r) {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r))) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (e.isEntityAlive() && e.getDistanceSq(x, y, z) <= r * r) out.add(e);
        }
        return out;
    }

    public static List<EntityLivingBase> enemiesOf(EntityLivingBase c, double x, double y, double z, double r) {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        for (EntityLivingBase e : allAround(c.worldObj, x, y, z, r)) if (hostile(c, e)) out.add(e);
        return out;
    }

    public static DamageSource src(EntityLivingBase c) {
        if (c instanceof EntityPlayer) return DamageSource.causePlayerDamage((EntityPlayer) c);
        if (c != null) return DamageSource.causeMobDamage(c);
        return DamageSource.magic;
    }

    // ======================= buff (NBT, berlaku untuk semua makhluk) =======================
    public static void buff(EntityLivingBase e, String k, int ticks) { e.getEntityData().setInteger(k, Math.max(ticks, e.getEntityData().getInteger(k))); }
    public static int buffOf(EntityLivingBase e, String k) { return e.getEntityData().getInteger(k); }

    // ======================= animasi =======================
    public static void anim(EntityLivingBase c, int pose, int color) {
        ElementalSkill.net.sendToAllAround(new PacketAnim(c.getEntityId(), pose, color), new NetworkRegistry.TargetPoint(c.dimension, c.posX, c.posY, c.posZ, 80));
    }

    // ======================= konteks =======================
    static class C {
        EntityLivingBase c; World w; WorldServer ws; int lvl; EntityLivingBase tgt; boolean player; Element e;
        Vec3 look() {
            if (!player && tgt != null) {
                Vec3 v = Vec3.createVectorHelper(tgt.posX - c.posX, tgt.posY + tgt.getEyeHeight() * 0.7 - (c.posY + c.getEyeHeight()), tgt.posZ - c.posZ);
                return v.normalize();
            }
            return c.getLook(1.0F);
        }
        Vec3 eye() { return Vec3.createVectorHelper(c.posX, c.posY + c.getEyeHeight(), c.posZ); }
        float dmg(float base) { return (base + lvl * 0.35F) * (player ? ESConfig.skillDamage : 0.75F); }
        EntityLivingBase target(double range) {
            if (!player) return tgt != null && tgt.getDistanceToEntity(c) <= range + 2 ? tgt : null;
            return lookEntity(c, range);
        }
        Vec3 point(double range) {
            if (!player && tgt != null) return Vec3.createVectorHelper(tgt.posX, tgt.posY, tgt.posZ);
            Vec3 l = look(), e = eye();
            Vec3 end = e.addVector(l.xCoord * range, l.yCoord * range, l.zCoord * range);
            MovingObjectPosition m = w.rayTraceBlocks(e, end);
            return m != null && m.hitVec != null ? m.hitVec : end;
        }
        List<EntityLivingBase> around(double x, double y, double z, double r) { return enemiesOf(c, x, y, z, r); }
        void hit(EntityLivingBase t, float a) { t.hurtResistantTime = 0; t.attackEntityFrom(src(c), a); }
        void fx(String n, double x, double y, double z, int cnt, double sp, double speed) { ws.func_147487_a(n, x, y, z, cnt, sp, sp, sp, speed); }
        void sound(String s) { w.playSoundAtEntity(c, "elementalskill:" + s, 1.0F, 0.9F + w.rand.nextFloat() * 0.2F); }
        void vsound(String s, float pitch) { w.playSoundAtEntity(c, s, 1.0F, pitch); }
        void pose(int p) { anim(c, p, e.color); }
        EntityElementBolt bolt(int type, float speed, float dmg, float spread) {
            EntityElementBolt b = new EntityElementBolt(w, c, type, dmg);
            Vec3 l = look();
            float sx = (w.rand.nextFloat() - 0.5F) * spread, sy = (w.rand.nextFloat() - 0.5F) * spread, sz = (w.rand.nextFloat() - 0.5F) * spread;
            b.setThrowableHeading(l.xCoord + sx, l.yCoord + sy, l.zCoord + sz, speed, 0.0F);
            w.spawnEntityInWorld(b);
            return b;
        }
        void dash(double sp, double up) {
            Vec3 l = look();
            c.motionX = l.xCoord * sp; c.motionY = Math.max(up, l.yCoord * sp * 0.6 + up); c.motionZ = l.zCoord * sp;
            c.velocityChanged = true; c.fallDistance = 0;
            buff(c, "es_nofall", 60);
        }
        /** garis lurus dari mata; kembalikan musuh yang dilewati */
        List<EntityLivingBase> beam(double len, double rad, String particle) {
            Vec3 e = eye(), l = look();
            Vec3 end = point(len);
            double dist = e.distanceTo(end);
            List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
            for (double t = 0.8; t < dist; t += 0.7) {
                double x = e.xCoord + l.xCoord * t, y = e.yCoord + l.yCoord * t, z = e.zCoord + l.zCoord * t;
                if (particle != null) fx(particle, x, y, z, 3, 0.1, 0.01);
                for (EntityLivingBase en : around(x, y, z, rad)) if (!out.contains(en)) out.add(en);
            }
            return out;
        }
    }

    public static EntityLivingBase lookEntity(EntityLivingBase p, double range) {
        Vec3 eye = Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ), look = p.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        MovingObjectPosition bm = p.worldObj.rayTraceBlocks(eye, end);
        double maxD = bm != null && bm.hitVec != null ? eye.distanceTo(bm.hitVec) + 0.5 : range;
        List list = p.worldObj.getEntitiesWithinAABBExcludingEntity(p, p.boundingBox.addCoord(look.xCoord * range, look.yCoord * range, look.zCoord * range).expand(1.5D, 1.5D, 1.5D));
        EntityLivingBase best = null;
        double bd = maxD;
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase)) continue;
            Entity en = (Entity) o;
            if (side(p) == 0 && side(en) == 0) continue;
            AxisAlignedBB bb = en.boundingBox.expand(0.6D, 0.6D, 0.6D);
            MovingObjectPosition m = bb.calculateIntercept(eye, end);
            if (m != null || bb.isVecInside(eye)) {
                double dd = m == null ? 0 : eye.distanceTo(m.hitVec);
                if (dd < bd) { bd = dd; best = (EntityLivingBase) en; }
            }
        }
        return best;
    }

    static void push(Entity e, double x, double y, double z) { e.motionX += x; e.motionY += y; e.motionZ += z; e.velocityChanged = true; }

    static void bind(EntityLivingBase t, int ticks) {
        t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, ticks, 9));
        t.addPotionEffect(new PotionEffect(Potion.jump.id, ticks, 128));
        buff(t, "es_bind", ticks);
    }

    static boolean frozen(EntityLivingBase t) {
        PotionEffect pe = t.getActivePotionEffect(Potion.moveSlowdown);
        return buffOf(t, "es_frozen") > 0 || (pe != null && pe.getAmplifier() >= 2);
    }

    // ======================= dispatcher =======================
    public static boolean use(EntityLivingBase caster, Element e, int s, int lvl, EntityLivingBase target) {
        C x = new C();
        x.c = caster; x.w = caster.worldObj; x.ws = (WorldServer) caster.worldObj; x.lvl = lvl; x.tgt = target; x.player = caster instanceof EntityPlayer; x.e = e;
        if (caster instanceof EntityLiving && target != null) ((EntityLiving) caster).getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
        switch (e) {
            case RENJI: return renji(x, s);
            case KAITO: return kaito(x, s);
            case YUNA: return yuna(x, s);
            case TAKERU: return takeru(x, s);
            case GENDA: return genda(x, s);
            case RYOJI: return ryoji(x, s);
            case HAYATO: return hayato(x, s);
            case AOI: return aoi(x, s);
            case RIKU: return riku(x, s);
            case SORA: return sora(x, s);
            case KURO: return kuro(x, s);
            default: return jiro(x, s);
        }
    }

    static boolean noTarget(C x) {
        if (x.player) msg((EntityPlayer) x.c, EnumChatFormatting.GRAY + "Tidak ada target.");
        return false;
    }

    // ---------------- RENJI: Flame Manipulation ----------------
    static boolean renji(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        switch (s) {
            case 0: // Flame Burst: semburan api bertekanan tinggi
                x.pose(P_PALMS);
                x.bolt(EntityElementBolt.FIRE, 1.9F, x.dmg(7), 0);
                x.bolt(EntityElementBolt.FIRE, 1.7F, x.dmg(3), 0.12F);
                x.sound("fire");
                return true;
            case 1: { // Thermal Shock: ledakan jarak nol, x3 pada target beku
                EntityLivingBase t = x.target(4.5);
                if (t == null) return noTarget(x);
                x.pose(P_PUNCH);
                boolean ice = frozen(t);
                x.hit(t, x.dmg(ice ? 26 : 9));
                t.setFire(4);
                push(t, l.xCoord * 1.2, 0.4, l.zCoord * 1.2);
                x.fx(ice ? "explode" : "flame", t.posX, t.posY + 1, t.posZ, ice ? 12 : 30, 0.4, 0.1);
                if (ice) { x.fx("snowballpoof", t.posX, t.posY + 1, t.posZ, 40, 0.6, 0.2); t.removePotionEffect(Potion.moveSlowdown.id); }
                x.vsound("random.explode", 1.3F);
                return true;
            }
            case 2: // Micro-Thruster: Step Zero
                x.pose(P_DASH);
                x.dash(1.25 + x.lvl * 0.01, 0.2);
                c.addPotionEffect(new PotionEffect(Potion.resistance.id, 12, 4));
                x.fx("flame", c.posX, c.posY + 0.2, c.posZ, 20, 0.2, 0.04);
                x.sound("jet");
                return true;
            case 3: { // Crimson Edge: tebasan telapak api biru-jingga
                x.pose(P_SLASH);
                double cx = c.posX + l.xCoord * 2.5, cy = c.posY + 1, cz = c.posZ + l.zCoord * 2.5;
                for (EntityLivingBase t : x.around(cx, cy, cz, 3.2)) { x.hit(t, x.dmg(11)); t.setFire(5); push(t, l.xCoord * 1.4, 0.3, l.zCoord * 1.4); }
                double a0 = Math.atan2(l.zCoord, l.xCoord);
                for (int i = -5; i <= 5; i++) {
                    double a = a0 + i * 0.22;
                    x.fx("flame", c.posX + Math.cos(a) * 2.7, cy, c.posZ + Math.sin(a) * 2.7, 6, 0.08, 0.02);
                    x.fx("fireworksSpark", c.posX + Math.cos(a) * 2.4, cy, c.posZ + Math.sin(a) * 2.4, 1, 0.05, 0.02);
                }
                x.sound("slash");
                return true;
            }
            case 4: { // Compressed Flare: tinju panas terkompresi di buku jari
                EntityLivingBase t = x.target(5);
                if (t == null) return noTarget(x);
                x.pose(P_PUNCH);
                for (int i = 0; i < 3; i++) x.hit(t, x.dmg(5));
                push(t, l.xCoord * 1.6, 0.35, l.zCoord * 1.6);
                x.fx("flame", t.posX, t.posY + 1.2, t.posZ, 25, 0.15, 0.08);
                x.fx("largeexplode", t.posX, t.posY + 1.2, t.posZ, 1, 0, 0);
                x.sound("punch");
                return true;
            }
            case 5: // Thermal Overcharge
                x.pose(P_RAISE);
                buff(c, "es_overcharge", 400);
                c.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 400, 1));
                c.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 400, 1));
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 4.5)) { t.setFire(5); x.hit(t, x.dmg(4)); }
                x.fx("flame", c.posX, c.posY + 1, c.posZ, 80, 0.7, 0.08);
                x.fx("lava", c.posX, c.posY + 1, c.posZ, 15, 0.7, 0.1);
                x.sound("fireup");
                return true;
            case 6: { // Compressed Flare: True Dragon Fang
                x.pose(P_PUNCH);
                List<EntityLivingBase> hits = x.beam(34, 1.6, "flame");
                for (EntityLivingBase t : hits) { x.hit(t, x.dmg(32)); t.setFire(8); push(t, l.xCoord * 2, 0.6, l.zCoord * 2); }
                Vec3 end = x.point(34);
                x.fx("fireworksSpark", end.xCoord, end.yCoord, end.zCoord, 40, 1, 0.2);
                x.w.newExplosion(c, end.xCoord, end.yCoord, end.zCoord, 3.0F + x.lvl * 0.05F, false, ESConfig.griefing && x.player);
                x.sound("dragon");
                return true;
            }
            default: { // Limit Breaker: Fire Dragon Punch 100%
                x.pose(P_PUNCH);
                if (x.player) {
                    EntityPlayer p = (EntityPlayer) c;
                    msg(p, EnumChatFormatting.DARK_RED + "[FATAL ERROR] INTI ELEMENTAL RETAK SEMPURNA.");
                    msg(p, EnumChatFormatting.RED + "[STATUS BARU TERBUKA: RENJI KUROSAWA - LIMIT BREAKER]");
                }
                List<EntityLivingBase> hits = x.beam(40, 3.0, "lava");
                for (EntityLivingBase t : hits) { x.hit(t, x.dmg(70)); t.setFire(12); push(t, l.xCoord * 3, 1.0, l.zCoord * 3); }
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 9)) { x.hit(t, x.dmg(20)); t.setFire(8); }
                Vec3 end = x.point(40);
                x.w.newExplosion(c, end.xCoord, end.yCoord, end.zCoord, 6.0F, ESConfig.griefing && x.player, ESConfig.griefing && x.player);
                x.fx("flame", c.posX, c.posY + 1, c.posZ, 200, 3, 0.3);
                x.sound("dragon");
                // Burnout Syndrome
                buff(c, "es_burnout", 2400);
                c.addPotionEffect(new PotionEffect(Potion.weakness.id, 2400, 1));
                c.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 600, 1));
                c.heal(c.getMaxHealth() * 0.3F);
                if (x.player) msg((EntityPlayer) c, EnumChatFormatting.GRAY + "[Status Inang: Efek Samping Limit Breaker Aktif] [Burnout Syndrome - Saluran Energi Kanan Rusak 70%]");
                return true;
            }
        }
    }

    // ---------------- KAITO: Frost Manipulation ----------------
    static boolean kaito(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        switch (s) {
            case 0: // Ice Lance: lima tombak es
                x.pose(P_POINT);
                for (int i = 0; i < 5; i++) x.bolt(EntityElementBolt.ICE, 2.1F, x.dmg(5), 0.14F);
                x.sound("ice");
                return true;
            case 1: { // Frost Crawl: es bergerigi merambat di tanah, kunci kaki
                x.pose(P_GROUND);
                double dx = l.xCoord, dz = l.zCoord, len = Math.sqrt(dx * dx + dz * dz) + 1e-4; dx /= len; dz /= len;
                List<EntityLivingBase> got = new ArrayList<EntityLivingBase>();
                for (int i = 1; i <= 14; i++) {
                    double px = c.posX + dx * i, pz = c.posZ + dz * i;
                    x.fx("snowshovel", px, c.posY + 0.2, pz, 8, 0.4, 0.02);
                    int bx = MathHelper.floor_double(px), bz = MathHelper.floor_double(pz), by = MathHelper.floor_double(c.posY) - 1;
                    for (int yy = by - 1; yy <= by + 1; yy++) if (x.w.getBlock(bx, yy, bz) == Blocks.water) x.w.setBlock(bx, yy, bz, Blocks.ice);
                    for (EntityLivingBase t : x.around(px, c.posY, pz, 1.8)) if (!got.contains(t)) got.add(t);
                }
                for (EntityLivingBase t : got) { bind(t, 70); buff(t, "es_frozen", 70); x.hit(t, x.dmg(5)); }
                x.sound("icecrack");
                return true;
            }
            case 2: { // Pilar Es: pilar es menopang tubuh
                x.pose(P_RAISE);
                int bx = MathHelper.floor_double(c.posX), by = MathHelper.floor_double(c.boundingBox.minY), bz = MathHelper.floor_double(c.posZ);
                c.setPositionAndUpdate(c.posX, by + 4.1, c.posZ);
                for (int i = 0; i < 4; i++) WorldFx.place(x.w, bx, by + i, bz, Blocks.packed_ice, 300);
                for (EntityLivingBase t : x.around(c.posX, by, c.posZ, 3)) { push(t, (t.posX - c.posX) * 0.4, 0.6, (t.posZ - c.posZ) * 0.4); x.hit(t, x.dmg(4)); }
                x.fx("snowshovel", bx + 0.5, by + 2, bz + 0.5, 40, 0.6, 0.05);
                x.sound("icecrack");
                return true;
            }
            case 3: { // Ice Cage: enam dinding es tebal
                EntityLivingBase t = x.target(26);
                if (t == null) return noTarget(x);
                x.pose(P_POINT);
                int bx = MathHelper.floor_double(t.posX), by = MathHelper.floor_double(t.boundingBox.minY), bz = MathHelper.floor_double(t.posZ);
                int r = Math.max(1, (int) Math.ceil(t.width / 2)), h = (int) Math.ceil(t.height) + 1;
                for (int xx = -r; xx <= r; xx++) for (int zz = -r; zz <= r; zz++) for (int yy = -1; yy <= h; yy++) {
                    boolean shell = Math.abs(xx) == r || Math.abs(zz) == r || yy == -1 || yy == h;
                    if (shell) WorldFx.place(x.w, bx + xx, by + yy, bz + zz, Blocks.ice, 200);
                }
                bind(t, 120); buff(t, "es_frozen", 120);
                x.hit(t, x.dmg(6));
                x.sound("icecrack");
                return true;
            }
            case 4: // Pedang Es
                x.pose(P_GUARD);
                buff(c, "es_iceblade", 300);
                x.fx("snowshovel", c.posX, c.posY + 1, c.posZ, 40, 0.5, 0.05);
                x.sound("ice");
                return true;
            default: { // Glacial Prison
                x.pose(P_GROUND);
                double a0 = Math.atan2(l.zCoord, l.xCoord);
                List<EntityLivingBase> got = new ArrayList<EntityLivingBase>();
                for (int r = 1; r <= 11; r++) for (int i = -3; i <= 3; i++) {
                    double a = a0 + i * 0.18;
                    double px = c.posX + Math.cos(a) * r, pz = c.posZ + Math.sin(a) * r;
                    if (r % 2 == 0) x.fx("snowshovel", px, c.posY + 0.5, pz, 4, 0.3, 0.02);
                    for (EntityLivingBase t : x.around(px, c.posY + 1, pz, 1.6)) if (!got.contains(t)) got.add(t);
                }
                for (EntityLivingBase t : got) {
                    bind(t, 160); buff(t, "es_frozen", 160);
                    x.hit(t, x.dmg(14));
                    t.extinguish();
                    int bx = MathHelper.floor_double(t.posX), by = MathHelper.floor_double(t.boundingBox.minY), bz = MathHelper.floor_double(t.posZ);
                    for (int yy = 0; yy < Math.min(3, (int) Math.ceil(t.height)); yy++) for (int k = 0; k < 4; k++)
                        WorldFx.place(x.w, bx + (k == 0 ? 1 : k == 1 ? -1 : 0), by + yy, bz + (k == 2 ? 1 : k == 3 ? -1 : 0), Blocks.ice, 160);
                }
                x.fx("cloud", c.posX + l.xCoord * 5, c.posY + 0.5, c.posZ + l.zCoord * 5, 60, 3, 0.02);
                x.sound("freeze");
                return true;
            }
        }
    }

    // ---------------- YUNA: Wind Manipulation ----------------
    static boolean yuna(C x, int s) {
        EntityLivingBase c = x.c;
        switch (s) {
            case 0:
                x.pose(P_SLASH);
                x.bolt(EntityElementBolt.WIND, 2.6F, x.dmg(7), 0);
                x.sound("wind");
                return true;
            case 1: // Pijakan Angin
                x.pose(P_RAISE);
                Vec3 l = x.look();
                c.motionX = l.xCoord * 0.9; c.motionY = 1.05 + x.lvl * 0.01; c.motionZ = l.zCoord * 0.9;
                c.velocityChanged = true; c.fallDistance = 0;
                buff(c, "es_nofall", 120);
                x.fx("cloud", c.posX, c.posY, c.posZ, 30, 0.6, 0.05);
                x.sound("wind");
                return true;
            case 2: { // Wind Bind
                EntityLivingBase t = x.target(24);
                if (t == null) return noTarget(x);
                x.pose(P_THROW);
                t.motionX = 0; t.motionZ = 0; t.motionY = 0.5; t.velocityChanged = true;
                bind(t, 120);
                buff(t, "es_grounded", 120);
                t.getEntityData().setDouble("es_gy", t.posY);
                x.fx("cloud", t.posX, t.posY + 1, t.posZ, 40, 0.8, 0.08);
                x.hit(t, x.dmg(5));
                x.sound("wind");
                return true;
            }
            default: { // Gale Cutter: sabit angin raksasa
                x.pose(P_SLASH);
                Vec3 lg = x.look();
                List<EntityLivingBase> hits = x.beam(28, 2.2, "cloud");
                for (EntityLivingBase t : hits) { x.hit(t, x.dmg(18)); push(t, lg.xCoord * 1.5, 0.5, lg.zCoord * 1.5); t.getEntityData().setInteger("es_heavy", 0); }
                c.removePotionEffect(Potion.moveSlowdown.id);
                x.sound("tornado");
                return true;
            }
        }
    }

    // ---------------- TAKERU: Metal Manipulation ----------------
    static boolean takeru(C x, int s) {
        EntityLivingBase c = x.c;
        switch (s) {
            case 0: { // Rantai Baja: cuma tahan lima detik
                EntityLivingBase t = x.target(24);
                if (t == null) return noTarget(x);
                x.pose(P_POINT);
                bind(t, 100);
                t.addPotionEffect(new PotionEffect(Potion.weakness.id, 100, 2));
                x.hit(t, x.dmg(4));
                x.fx("crit", t.posX, t.posY + 1, t.posZ, 60, 0.6, 0.3);
                x.sound("chain");
                return true;
            }
            case 1:
                x.pose(P_GUARD);
                c.addPotionEffect(new PotionEffect(Potion.resistance.id, 300, 2));
                c.addPotionEffect(new PotionEffect(Potion.field_76444_x.id, 300, 3));
                x.fx("crit", c.posX, c.posY + 1, c.posZ, 80, 1, 0.3);
                x.sound("clang");
                return true;
            case 2:
                x.pose(P_THROW);
                for (int i = 0; i < 6; i++) x.bolt(EntityElementBolt.METAL, 2.3F, x.dmg(4), 0.2F);
                x.sound("clang");
                return true;
            default: { // Kendali Logam: angkat lalu banting; logam di tubuh target = x2
                EntityLivingBase t = x.target(24);
                if (t == null) return noTarget(x);
                x.pose(P_RAISE);
                boolean metal = t.getTotalArmorValue() > 0 || t.getHeldItem() != null;
                t.motionX = 0; t.motionZ = 0; t.motionY = 1.3; t.velocityChanged = true;
                buff(t, "es_slam", 14);
                t.getEntityData().setInteger("es_slamby", c.getEntityId());
                t.getEntityData().setFloat("es_slamdmg", x.dmg(metal ? 22 : 11));
                x.fx("crit", t.posX, t.posY + 1, t.posZ, 40, 0.5, 0.3);
                x.sound("chain");
                return true;
            }
        }
    }

    // ---------------- GENDA: Earth Manipulation ----------------
    static boolean genda(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        switch (s) {
            case 0: { // Pilar Tanah
                Vec3 pt = x.point(22);
                x.pose(P_GROUND);
                int bx = MathHelper.floor_double(pt.xCoord), bz = MathHelper.floor_double(pt.zCoord), by = MathHelper.floor_double(pt.yCoord);
                for (int i = 0; i < 3; i++) WorldFx.place(x.w, bx, by + i, bz, Blocks.dirt, 200);
                for (EntityLivingBase t : x.around(pt.xCoord, pt.yCoord, pt.zCoord, 2.5)) { x.hit(t, x.dmg(10)); push(t, 0, 1.2, 0); }
                x.fx("blockcrack_3_0", pt.xCoord, pt.yCoord + 1, pt.zCoord, 40, 0.6, 0.2);
                x.vsound("dig.gravel", 0.7F);
                return true;
            }
            case 1: { // Perisai Granit: dinding batu di depan
                x.pose(P_GROUND);
                double px = -l.zCoord, pz = l.xCoord, n = Math.sqrt(px * px + pz * pz) + 1e-4; px /= n; pz /= n;
                double cx = c.posX + l.xCoord * 2.2, cz = c.posZ + l.zCoord * 2.2;
                int by = MathHelper.floor_double(c.boundingBox.minY);
                for (int i = -2; i <= 2; i++) for (int yy = 0; yy < 3; yy++)
                    WorldFx.place(x.w, MathHelper.floor_double(cx + px * i), by + yy, MathHelper.floor_double(cz + pz * i), Blocks.stone, 240);
                c.addPotionEffect(new PotionEffect(Potion.resistance.id, 200, 1));
                x.vsound("dig.stone", 0.6F);
                return true;
            }
            case 2: { // Getaran Tanah
                x.pose(P_SLAM);
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 9)) {
                    x.hit(t, x.dmg(13)); push(t, (t.posX - c.posX) * 0.15, 0.7, (t.posZ - c.posZ) * 0.15);
                    t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 100, 2));
                }
                for (int i = 0; i < 16; i++) { double a = i / 16.0 * Math.PI * 2; x.fx("blockcrack_1_0", c.posX + Math.cos(a) * 4, c.posY + 0.2, c.posZ + Math.sin(a) * 4, 12, 0.5, 0.2); }
                x.vsound("random.explode", 0.6F);
                return true;
            }
            default: { // Tectonic Fortress: Gaia's Rampart
                x.pose(P_SLAM);
                int cx = MathHelper.floor_double(c.posX), cz = MathHelper.floor_double(c.posZ), by = MathHelper.floor_double(c.boundingBox.minY);
                for (int i = 0; i < 64; i++) {
                    double a = i / 64.0 * Math.PI * 2;
                    int wx = cx + (int) Math.round(Math.cos(a) * 7), wz = cz + (int) Math.round(Math.sin(a) * 7);
                    for (int yy = 0; yy < 6; yy++) WorldFx.place(x.w, wx, by + yy, wz, yy == 5 ? Blocks.stonebrick : Blocks.stone, 600);
                }
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 12)) {
                    x.hit(t, x.dmg(24));
                    double dx = t.posX - c.posX, dz = t.posZ - c.posZ, d = Math.sqrt(dx * dx + dz * dz) + 0.1;
                    push(t, dx / d * 2.2, 0.9, dz / d * 2.2);
                }
                c.addPotionEffect(new PotionEffect(Potion.resistance.id, 400, 2));
                x.fx("blockcrack_1_0", c.posX, c.posY + 1, c.posZ, 300, 6, 0.3);
                x.vsound("random.explode", 0.5F);
                if (x.player) msg((EntityPlayer) c, EnumChatFormatting.GOLD + "[Earth Manipulation - Output 100%]");
                return true;
            }
        }
    }

    // ---------------- RYOJI: Thunder Sovereign ----------------
    static boolean ryoji(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        switch (s) {
            case 0: // Thunder Spear
                x.pose(P_THROW);
                x.bolt(EntityElementBolt.THUNDER, 2.8F, x.dmg(13), 0);
                x.sound("zap");
                return true;
            case 1: { // Langkah Kilat
                x.pose(P_DASH);
                Vec3 end = x.point(14);
                double tx = end.xCoord - l.xCoord, ty = end.yCoord, tz = end.zCoord - l.zCoord;
                if (!x.player && x.tgt != null) {
                    float yaw = x.tgt.rotationYaw * (float) Math.PI / 180F;
                    tx = x.tgt.posX + MathHelper.sin(yaw) * 1.6; tz = x.tgt.posZ - MathHelper.cos(yaw) * 1.6; ty = x.tgt.posY;
                }
                x.fx("magicCrit", c.posX, c.posY + 1, c.posZ, 40, 0.4, 0.2);
                c.setPositionAndUpdate(tx, ty, tz);
                c.fallDistance = 0;
                x.fx("magicCrit", tx, ty + 1, tz, 40, 0.4, 0.2);
                x.sound("zap");
                return true;
            }
            case 2: // Perisai Petir
                x.pose(P_GUARD);
                buff(c, "es_tshield", 300);
                x.fx("magicCrit", c.posX, c.posY + 1, c.posZ, 60, 0.6, 0.3);
                x.sound("zap");
                return true;
            case 3: // Electromagnetic Domain
                x.pose(P_RAISE);
                WorldFx.field(x.w, c.posX, c.posY, c.posZ, 18, 240, WorldFx.F_EMDOMAIN, c);
                x.fx("portal", c.posX, c.posY + 1, c.posZ, 200, 8, 0.5);
                x.sound("domain");
                if (x.player) msg((EntityPlayer) c, EnumChatFormatting.LIGHT_PURPLE + "Thunder Sovereign: Electromagnetic Domain.");
                return true;
            default: { // Full Output: puluhan pilar petir
                x.pose(P_RAISE);
                for (int i = 0; i < 24; i++) {
                    double a = x.w.rand.nextDouble() * Math.PI * 2, r = 3 + x.w.rand.nextDouble() * 14;
                    WorldFx.lightning(x.w, c.posX + Math.cos(a) * r, c.posY, c.posZ + Math.sin(a) * r);
                }
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 18)) { WorldFx.lightning(x.w, t.posX, t.posY, t.posZ); x.hit(t, x.dmg(26)); t.setFire(3); }
                c.addPotionEffect(new PotionEffect(Potion.resistance.id, 60, 4));
                x.sound("domain");
                if (x.player) msg((EntityPlayer) c, EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + "Thunder Sovereign: Electromagnetic Domain - Full Output!");
                return true;
            }
        }
    }

    // ---------------- HAYATO: Gravity Manipulation ----------------
    static boolean hayato(C x, int s) {
        EntityLivingBase c = x.c;
        switch (s) {
            case 0: { // Gravity Press
                x.pose(P_SLAM);
                Vec3 pt = x.player ? x.point(18) : Vec3.createVectorHelper(c.posX, c.posY, c.posZ);
                double r = x.player ? 6 : 9;
                for (EntityLivingBase t : x.around(pt.xCoord, pt.yCoord, pt.zCoord, r)) {
                    t.motionX = 0; t.motionZ = 0; t.motionY = -2.0; t.velocityChanged = true;
                    t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 100, 4));
                    x.hit(t, x.dmg(12));
                }
                x.fx("portal", pt.xCoord, pt.yCoord + 0.5, pt.zCoord, 150, r * 0.5, 1.0);
                x.fx("explode", pt.xCoord, pt.yCoord + 0.3, pt.zCoord, 10, 2, 0.02);
                x.sound("gravity");
                return true;
            }
            case 1: { // Gravity Slam: cengkeram kerah lalu banting
                EntityLivingBase t = x.target(4.5);
                if (t == null) return noTarget(x);
                x.pose(P_GRAB);
                x.hit(t, x.dmg(16));
                t.motionY = -1.5; t.velocityChanged = true;
                Vec3 l = x.look();
                push(t, l.xCoord * 1.5, 0, l.zCoord * 1.5);
                x.fx("explode", t.posX, t.posY, t.posZ, 6, 0.6, 0.05);
                x.sound("gravity");
                return true;
            }
            case 2: // Gravity Pull
                x.pose(P_GRAB);
                for (EntityLivingBase t : x.around(c.posX, c.posY, c.posZ, 15)) {
                    double dx = c.posX - t.posX, dy = c.posY - t.posY, dz = c.posZ - t.posZ;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.01;
                    push(t, dx / len * 1.7, 0.35 + dy / len * 0.5, dz / len * 1.7);
                }
                x.fx("portal", c.posX, c.posY + 1, c.posZ, 150, 5, 1.5);
                x.sound("gravity");
                return true;
            case 3: // Bola Gravitasi
                x.pose(P_THROW);
                x.bolt(EntityElementBolt.GRAVITY, 1.1F, x.dmg(12), 0);
                x.sound("gravity");
                return true;
            default: // Gravity Field: Triple Weight
                x.pose(P_SLAM);
                WorldFx.field(x.w, c.posX, c.posY, c.posZ, 13, 220, WorldFx.F_GRAVITY, c);
                x.fx("portal", c.posX, c.posY + 0.5, c.posZ, 250, 7, 1.0);
                x.sound("gravity");
                if (x.player) msg((EntityPlayer) c, EnumChatFormatting.DARK_PURPLE + "Gravity Field: Triple Weight!");
                return true;
        }
    }

    // ---------------- AOI: Shadow Kinetic ----------------
    static boolean aoi(C x, int s) {
        EntityLivingBase c = x.c;
        switch (s) {
            case 0:
                x.pose(P_THROW);
                x.bolt(EntityElementBolt.KINETIC, 2.4F, x.dmg(8), 0);
                x.vsound("mob.endermen.portal", 1.6F);
                return true;
            case 1: { // Tebasan Bayangan: melesat menembus target
                EntityLivingBase t = x.target(14);
                Vec3 l = x.look();
                x.pose(P_SLASH);
                double tx, tz, ty;
                if (t != null) { tx = t.posX + l.xCoord * 1.5; tz = t.posZ + l.zCoord * 1.5; ty = t.posY; x.hit(t, x.dmg(14)); t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 2)); }
                else { Vec3 p = x.point(8); tx = p.xCoord; ty = p.yCoord; tz = p.zCoord; }
                x.fx("smoke", c.posX, c.posY + 1, c.posZ, 30, 0.3, 0.05);
                c.setPositionAndUpdate(tx, ty, tz);
                x.fx("smoke", tx, ty + 1, tz, 30, 0.3, 0.05);
                x.vsound("mob.endermen.portal", 1.2F);
                return true;
            }
            default: // Serap Kinetik
                x.pose(P_GUARD);
                buff(c, "es_absorb", 140);
                x.fx("portal", c.posX, c.posY + 1, c.posZ, 60, 0.6, 0.5);
                x.vsound("mob.endermen.portal", 0.7F);
                return true;
        }
    }

    // ---------------- RIKU: Api Biru ----------------
    static boolean riku(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        if (s == 0) { // Azure Flame Stream
            x.pose(P_PALMS);
            for (int i = 0; i < 4; i++) x.bolt(EntityElementBolt.BLUEFIRE, 1.4F + i * 0.15F, x.dmg(3), 0.25F);
            x.sound("fire");
            return true;
        }
        EntityLivingBase t = x.target(22); // Azure Flame Net
        if (t == null) return noTarget(x);
        x.pose(P_THROW);
        bind(t, 80);
        t.setFire(6);
        x.hit(t, x.dmg(8));
        for (int i = 0; i < 12; i++) { double a = i / 12.0 * Math.PI * 2; x.fx("flame", t.posX + Math.cos(a) * 1.2, t.posY + 1, t.posZ + Math.sin(a) * 1.2, 4, 0.1, 0.01); }
        x.fx("witchMagic", t.posX, t.posY + 1, t.posZ, 20, 0.5, 0.01);
        x.sound("fire");
        return true;
    }

    // ---------------- SORA: Kabut ----------------
    static boolean sora(C x, int s) {
        EntityLivingBase c = x.c;
        x.pose(P_PALMS);
        Vec3 pt = x.player ? x.point(10) : Vec3.createVectorHelper(c.posX, c.posY, c.posZ);
        WorldFx.field(x.w, pt.xCoord, pt.yCoord, pt.zCoord, 8, 200, s == 0 ? WorldFx.F_MIST : WorldFx.F_POISON, c);
        x.fx(s == 0 ? "witchMagic" : "mobSpell", pt.xCoord, pt.yCoord + 1, pt.zCoord, 150, 5, 0.02);
        x.sound("mist");
        return true;
    }

    // ---------------- KURO: Bayangan ----------------
    static boolean kuro(C x, int s) {
        EntityLivingBase c = x.c;
        if (s == 0) {
            x.pose(P_SLASH);
            x.bolt(EntityElementBolt.SHADOW, 2.2F, x.dmg(8), 0);
            x.bolt(EntityElementBolt.SHADOW, 2.2F, x.dmg(4), 0.15F);
            x.vsound("mob.endermen.portal", 1.4F);
            return true;
        }
        EntityLivingBase t = x.target(18);
        x.pose(P_DASH);
        c.addPotionEffect(new PotionEffect(Potion.invisibility.id, 80, 0));
        if (t != null) {
            float yaw = t.rotationYaw * (float) Math.PI / 180F;
            c.setPositionAndUpdate(t.posX + MathHelper.sin(yaw) * 1.5, t.posY, t.posZ - MathHelper.cos(yaw) * 1.5);
            x.hit(t, x.dmg(9));
        }
        x.fx("smoke", c.posX, c.posY + 1, c.posZ, 40, 0.4, 0.05);
        return true;
    }

    // ---------------- JIRO: Sonik ----------------
    static boolean jiro(C x, int s) {
        EntityLivingBase c = x.c;
        Vec3 l = x.look();
        if (s == 0) { // Sonic Stun
            EntityLivingBase t = x.target(18);
            if (t == null) return noTarget(x);
            x.pose(P_PALMS);
            t.addPotionEffect(new PotionEffect(Potion.confusion.id, 120, 0));
            t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 5));
            t.addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0));
            buff(t, "es_silence", 60);
            x.hit(t, x.dmg(6));
            x.fx("note", t.posX, t.posY + 2, t.posZ, 15, 0.6, 1.0);
            x.sound("sonic");
            return true;
        }
        x.pose(P_PALMS); // Sonic Wave
        double a0 = Math.atan2(l.zCoord, l.xCoord);
        List<EntityLivingBase> got = new ArrayList<EntityLivingBase>();
        for (int r = 1; r <= 10; r++) for (int i = -2; i <= 2; i++) {
            double a = a0 + i * 0.22, px = c.posX + Math.cos(a) * r, pz = c.posZ + Math.sin(a) * r;
            if (r % 3 == 0) x.fx("note", px, c.posY + 1.2, pz, 1, 0.2, 1.0);
            for (EntityLivingBase t : x.around(px, c.posY + 1, pz, 1.5)) if (!got.contains(t)) got.add(t);
        }
        for (EntityLivingBase t : got) { x.hit(t, x.dmg(10)); push(t, l.xCoord * 1.8, 0.4, l.zCoord * 1.8); t.addPotionEffect(new PotionEffect(Potion.confusion.id, 80, 0)); }
        x.sound("sonic");
        return true;
    }

    /** dipakai Pedang Baja Hitam & kunai (tanpa elemen) */
    public static List<EntityLivingBase> arc(EntityLivingBase c, double radius, double halfAngle) {
        Vec3 l = c.getLook(1.0F);
        double a0 = Math.atan2(l.zCoord, l.xCoord);
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        for (EntityLivingBase t : enemiesOf(c, c.posX, c.posY + 1, c.posZ, radius)) {
            double a = Math.atan2(t.posZ - c.posZ, t.posX - c.posX), da = Math.abs(MathHelper.wrapAngleTo180_double(Math.toDegrees(a - a0)));
            if (da <= halfAngle) out.add(t);
        }
        return out;
    }

}
