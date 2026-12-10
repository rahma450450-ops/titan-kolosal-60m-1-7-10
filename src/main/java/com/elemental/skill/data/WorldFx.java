package com.elemental.skill.data;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Blok sementara (dinding es, benteng tanah), medan (gravitasi, domain), petir palsu. */
public class WorldFx {
    static class TB { World w; int x, y, z, t; Block b; }
    static class Field { World w; double x, y, z, r; int t, type; EntityLivingBase owner; }
    public static final int F_GRAVITY = 0, F_EMDOMAIN = 1, F_MIST = 2, F_POISON = 3;

    private static final List<TB> blocks = new ArrayList<TB>();
    private static final List<Field> fields = new ArrayList<Field>();

    public static boolean place(World w, int x, int y, int z, Block b, int ticks) {
        if (y < 1 || y > 254) return false;
        Block cur = w.getBlock(x, y, z);
        if (!(cur.isAir(w, x, y, z) || cur.getMaterial().isReplaceable())) return false;
        w.setBlock(x, y, z, b, 0, 3);
        TB t = new TB(); t.w = w; t.x = x; t.y = y; t.z = z; t.b = b; t.t = ticks;
        blocks.add(t);
        return true;
    }

    public static void field(World w, double x, double y, double z, double r, int ticks, int type, EntityLivingBase owner) {
        Field f = new Field(); f.w = w; f.x = x; f.y = y; f.z = z; f.r = r; f.t = ticks; f.type = type; f.owner = owner;
        fields.add(f);
    }

    public static void lightning(World w, double x, double y, double z) {
        w.addWeatherEffect(new FakeBolt(w, x, y, z));
    }

    /** Petir visual tanpa merusak/membakar; damage diberikan oleh skill hanya ke musuh. */
    public static class FakeBolt extends EntityLightningBolt {
        private int life = 0;
        public FakeBolt(World w, double x, double y, double z) { super(w, x, -40, z); setLocationAndAngles(x, y, z, 0, 0); }
        @Override
        public void onUpdate() {
            if (life == 0) worldObj.playSoundEffect(posX, posY, posZ, "ambient.weather.thunder", 4.0F, 0.9F + rand.nextFloat() * 0.2F);
            if (++life > 6) setDead();
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote) return;
        World w = e.world;
        Iterator<TB> it = blocks.iterator();
        while (it.hasNext()) {
            TB t = it.next();
            if (t.w != w) continue;
            if (--t.t <= 0) {
                if (w.blockExists(t.x, t.y, t.z) && w.getBlock(t.x, t.y, t.z) == t.b) {
                    w.setBlockToAir(t.x, t.y, t.z);
                    if (w.rand.nextInt(3) == 0) ((WorldServer) w).func_147487_a("blockcrack_" + Block.getIdFromBlock(t.b) + "_0", t.x + 0.5, t.y + 0.5, t.z + 0.5, 4, 0.3, 0.3, 0.3, 0.05);
                }
                it.remove();
            }
        }
        Iterator<Field> fi = fields.iterator();
        while (fi.hasNext()) {
            Field f = fi.next();
            if (f.w != w) continue;
            if (--f.t <= 0 || (f.owner != null && f.owner.isDead && f.type != F_MIST && f.type != F_POISON)) { fi.remove(); continue; }
            WorldServer ws = (WorldServer) w;
            if (f.owner != null && (f.type == F_GRAVITY || f.type == F_EMDOMAIN)) { f.x = f.owner.posX; f.y = f.owner.posY; f.z = f.owner.posZ; }
            boolean pulse = f.t % 10 == 0;
            if (pulse) {
                String p = f.type == F_GRAVITY ? "portal" : f.type == F_EMDOMAIN ? "magicCrit" : f.type == F_MIST ? "witchMagic" : "mobSpellAmbient";
                ws.func_147487_a(p, f.x, f.y + 1, f.z, f.type >= F_MIST ? 60 : 30, f.r * 0.6, 1.0, f.r * 0.6, 0.05);
            }
            List<EntityLivingBase> in = f.owner != null ? Skills.enemiesOf(f.owner, f.x, f.y, f.z, f.r) : Skills.allAround(w, f.x, f.y, f.z, f.r);
            for (EntityLivingBase t : in) {
                switch (f.type) {
                    case F_GRAVITY:
                        t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 15, 3));
                        t.addPotionEffect(new PotionEffect(Potion.jump.id, 15, 128));
                        if (!t.onGround) { t.motionY -= 0.25; t.velocityChanged = true; }
                        t.fallDistance += 0.5F;
                        if (pulse) t.attackEntityFrom(Skills.src(f.owner), 1.5F);
                        break;
                    case F_EMDOMAIN:
                        t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 15, 2));
                        t.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 15, 3));
                        t.addPotionEffect(new PotionEffect(Potion.weakness.id, 15, 1));
                        Skills.buff(t, "es_silence", 15);
                        if (pulse && t.getTotalArmorValue() > 6) t.attackEntityFrom(Skills.src(f.owner), 2.0F);
                        break;
                    case F_MIST:
                        t.addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0));
                        t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 4));
                        t.addPotionEffect(new PotionEffect(Potion.weakness.id, 40, 2));
                        break;
                    default:
                        t.addPotionEffect(new PotionEffect(Potion.poison.id, 60, 1));
                        t.addPotionEffect(new PotionEffect(Potion.confusion.id, 60, 0));
                }
            }
        }
    }
}
