package com.elemental.skill.entity;

import com.elemental.skill.ESConfig;
import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.Hero;
import com.elemental.skill.data.Skills;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;

/** Karakter Elemental Skill (model R15) — Sektor Nol, Ordo Kurotsuki, dan warga. */
public class EntityHero extends EntityCreature implements IBossDisplayData {
    private final int[] skillCd = new int[10];
    private int castCd = 40, specialCd = 60, sayCd = 0;
    private boolean initialized = false, phase2 = false;
    private String owner = "";
    private boolean stay = false;
    private float lastScale = -1;

    public EntityHero(World w) {
        super(w);
        setSize(0.6F, 1.8F);
        getNavigator().setAvoidsWater(true);
        getNavigator().setCanSwim(true);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIAvoidEntity(this, EntityMob.class, 8.0F, 0.9D, 1.25D) {
            @Override public boolean shouldExecute() { return getHero().civil() && super.shouldExecute(); }
        });
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityLivingBase.class, 1.15D, true) {
            @Override public boolean shouldExecute() { return !getHero().civil() && super.shouldExecute(); }
        });
        tasks.addTask(3, new AIFollowOwner());
        tasks.addTask(5, new EntityAIWander(this, 0.8D) {
            @Override public boolean shouldExecute() { return !stay && super.shouldExecute(); }
        });
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 0, true, false, new IEntitySelector() {
            @Override public boolean isEntityApplicable(Entity e) { return !getHero().civil() && Skills.hostile(EntityHero.this, e); }
        }));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40.0D);
    }

    @Override
    public boolean isAIEnabled() { return true; }

    public Hero getHero() { return Hero.get(dataWatcher.getWatchableObjectInt(20)); }
    public boolean isEnemy() { return dataWatcher.getWatchableObjectByte(21) != 0; }
    public boolean isTamedBy(EntityPlayer p) { return owner.length() > 0 && owner.equals(p.getCommandSenderName()); }

    public void setHero(Hero h, boolean enemy) {
        initialized = true;
        dataWatcher.updateObject(20, Integer.valueOf(h.ordinal()));
        dataWatcher.updateObject(21, Byte.valueOf((byte) (enemy ? 1 : 0)));
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(h.hp);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(h.attack);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(h.boss() || h == Hero.GENDA || h == Hero.QABU ? 0.8D : 0.2D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(h.civil() ? 0.25D : h == Hero.RUKNO || h == Hero.QABU ? 0.36D : 0.31D);
        setHealth(h.hp);
        ItemStack held = null;
        if (h == Hero.QABU) held = new ItemStack(ElementalSkill.qabuSword);
        else if (h == Hero.AOI) held = new ItemStack(ElementalSkill.aoiSword);
        else if (h == Hero.RUKNO) held = new ItemStack(ElementalSkill.kunai);
        setCurrentItemOrArmor(0, held);
        experienceValue = h.boss() ? 150 : 10;
        updateSize();
    }

    public void setOwner(EntityPlayer p) { owner = p == null ? "" : p.getCommandSenderName(); }
    public EntityPlayer getOwner() { return owner.length() == 0 ? null : worldObj.getPlayerEntityByName(owner); }

    private void updateSize() {
        float s = getHero().scale;
        if (s != lastScale) { lastScale = s; setSize(0.6F * s, 1.8F * s); }
    }

    @Override
    public float getEyeHeight() { return height * 0.9F; }

    @Override
    public String getCommandSenderName() { return getHero().display; }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData d) {
        d = super.onSpawnWithEgg(d);
        if (!initialized) {
            Hero[] ordo = {Hero.RIKU, Hero.SORA, Hero.KURO, Hero.JIRO};
            setHero(ordo[rand.nextInt(4)], true);
        }
        return d;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY), z = MathHelper.floor_double(posZ);
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL && worldObj.getBlockLightValue(x, y, z) <= rand.nextInt(8) && super.getCanSpawnHere();
    }

    @Override
    protected boolean canDespawn() { return !initialized || (isEnemy() && getHero().ordoExec() && owner.length() == 0 && !getEntityData().getBoolean("es_summoned")); }

    @Override
    public void setAttackTarget(EntityLivingBase e) {
        if (e != null && (getHero().civil() || !Skills.hostile(this, e))) return;
        if (e != null && getAttackTarget() == null && isEnemy() && getHero().boss()) say(getHero().line);
        super.setAttackTarget(e);
    }

    @Override
    public void setRevengeTarget(EntityLivingBase e) {
        if (e != null && !Skills.hostile(this, e)) return;
        super.setRevengeTarget(e);
    }

    void say(String s) {
        if (!ESConfig.bossMessages || sayCd > 0) return;
        sayCd = 60;
        String col = isEnemy() ? "§5" : getHero().civil() ? "§a" : "§b";
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.getDistanceSqToEntity(this) < 40 * 40) p.addChatMessage(new ChatComponentText(col + getHero().display + ": §f" + s));
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        float dmg = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean r = e.attackEntityFrom(DamageSource.causeMobDamage(this), dmg);
        if (r) {
            float yaw = rotationYaw * (float) Math.PI / 180F;
            e.addVelocity(-MathHelper.sin(yaw) * 0.4, 0.15, MathHelper.cos(yaw) * 0.4);
            if (getHero() == Hero.RENJI) e.setFire(3);
            swingItem();
            if (getHero() == Hero.HAYATO || getHero() == Hero.GENDA) Skills.anim(this, Skills.P_PUNCH, 0xFFFFFF);
        }
        return r;
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        Entity src = s.getEntity();
        if (src != null && !Skills.hostile(this, src) && src instanceof EntityLivingBase && Skills.side(src) == Skills.side(this)) return false;
        Hero h = getHero();
        if (h == Hero.RENJI && s.isFireDamage()) return false;
        if (h == Hero.GENDA && s.isExplosion()) a *= 0.5F;
        if (h == Hero.RUKNO && rand.nextInt(3) == 0 && !s.isUnblockable()) {
            addPotionEffect(new PotionEffect(Potion.invisibility.id, 60, 0));
            ((WorldServer) worldObj).func_147487_a("smoke", posX, posY + 1, posZ, 20, 0.3, 0.6, 0.3, 0.02);
            return false;
        }
        return super.attackEntityFrom(s, a);
    }

    @Override
    public void onLivingUpdate() {
        updateArmSwingProgress();
        super.onLivingUpdate();
        updateSize();
        if (worldObj.isRemote) return;
        if (sayCd > 0) sayCd--;
        if (isEnemy() && worldObj.difficultySetting == EnumDifficulty.PEACEFUL) { setDead(); return; }
        if (ticksExisted % 40 == 0 && getHealth() < getMaxHealth()) heal(getHero().boss() ? 1.0F : 0.5F);
        for (int i = 0; i < skillCd.length; i++) if (skillCd[i] > 0) skillCd[i]--;
        if (castCd > 0) castCd--;
        if (specialCd > 0) specialCd--;
        Hero h = getHero();
        // bela pemilik
        EntityPlayer own = getOwner();
        if (own != null && getAttackTarget() == null) {
            EntityLivingBase t = own.getAITarget();
            if (t == null) t = own.getLastAttacker();
            if (t != null && t.isEntityAlive() && Skills.hostile(this, t)) setAttackTarget(t);
        }
        EntityLivingBase t = getAttackTarget();
        if (t != null && !t.isEntityAlive()) { setAttackTarget(null); t = null; }
        if (t == null || h.civil()) return;
        double dist = getDistanceToEntity(t);
        if (h == Hero.QABU) { qabu(t, dist); return; }
        if (h == Hero.RUKNO) { rukno(t, dist); return; }
        if (h.power == null || castCd > 0 || Skills.buffOf(this, "es_silence") > 0 || !canEntityBeSeen(t)) return;
        if (h == Hero.RYOJI && !phase2 && getHealth() < getMaxHealth() * 0.5F) { phase2 = true; say("Cukup main-mainnya. Petir, turunlah!"); }
        castSkill(h.power, h.level, t, dist);
    }

    private void castSkill(Element e, int lvl, EntityLivingBase t, double dist) {
        List<Integer> ok = new ArrayList<Integer>();
        for (int s = 0; s < e.skills.length; s++) {
            if (e.reqLevel[s] > lvl || skillCd[s] > 0) continue;
            if (e == Element.RENJI && s == 7 && getHealth() > getMaxHealth() * 0.3F) continue;
            if (e == Element.RENJI && s == 2 && dist < 6) continue;
            if (e == Element.RYOJI && s == 4 && !phase2) continue;
            boolean melee = (e == Element.RENJI && (s == 1 || s == 3 || s == 4)) || (e == Element.HAYATO && s == 1);
            if (melee && dist > 4.5) continue;
            ok.add(s);
        }
        if (ok.isEmpty()) return;
        int s = ok.get(rand.nextInt(ok.size()));
        if (Skills.use(this, e, s, lvl, t)) {
            skillCd[s] = (int) (e.cooldown[s] * 1.4F) + 20;
            castCd = (getHero().boss() ? 25 : 40) + rand.nextInt(30);
            if (getHero().boss() || e.cooldown[s] >= 120) say(e.skills[s] + "!");
        }
    }

    /** Qabu Tenci: tanpa elemen, kecepatan & tebasan pedang baja hitam yang membelah medan. */
    private void qabu(EntityLivingBase t, double dist) {
        if (specialCd > 0) return;
        WorldServer ws = (WorldServer) worldObj;
        if (dist > 6 && dist < 20) {
            double dx = t.posX - posX, dz = t.posZ - posZ, l = Math.sqrt(dx * dx + dz * dz);
            ws.func_147487_a("cloud", posX, posY + 0.5, posZ, 20, 0.3, 0.2, 0.3, 0.05);
            setPositionAndUpdate(t.posX - dx / l * 1.5, t.posY, t.posZ - dz / l * 1.5);
            specialCd = 20;
            return;
        }
        if (dist < 5) {
            Skills.anim(this, Skills.P_SLASH, 0x303036);
            for (EntityLivingBase e : Skills.enemiesOf(this, posX, posY + 1, posZ, 5)) {
                e.hurtResistantTime = 0;
                e.attackEntityFrom(DamageSource.causeMobDamage(this), 20);
                e.addVelocity((e.posX - posX) * 0.3, 0.4, (e.posZ - posZ) * 0.3);
                e.getEntityData().setInteger("es_absorb", 0);
            }
            removePotionEffect(Potion.moveSlowdown.id);
            removePotionEffect(Potion.jump.id);
            ws.func_147487_a("crit", posX, posY + 1.2, posZ, 40, 2.5, 0.3, 2.5, 0.2);
            worldObj.playSoundAtEntity(this, "elementalskill:slash", 1.5F, 0.6F);
            specialCd = 70;
            say("Tebasan baja hitam!");
        }
    }

    /** Rukno: ninja tanpa elemen — lemparan kunai, kamuflase. */
    private void rukno(EntityLivingBase t, double dist) {
        if (specialCd > 0 || dist > 20 || !canEntityBeSeen(t)) return;
        Skills.anim(this, Skills.P_THROW, 0xC0C0C0);
        for (int i = 0; i < 3; i++) {
            EntityElementBolt b = new EntityElementBolt(worldObj, this, EntityElementBolt.KUNAI, 4);
            double dx = t.posX - posX, dy = t.posY + t.getEyeHeight() - (posY + getEyeHeight()), dz = t.posZ - posZ;
            b.setThrowableHeading(dx, dy + dist * 0.05, dz, 1.8F, 4.0F);
            worldObj.spawnEntityInWorld(b);
        }
        worldObj.playSoundAtEntity(this, "random.bow", 0.8F, 1.6F);
        specialCd = 25;
    }

    @Override
    protected boolean interact(EntityPlayer p) {
        if (worldObj.isRemote) return true;
        Hero h = getHero();
        if (isEnemy()) return false;
        if (!h.civil() && owner.length() == 0) {
            setOwner(p);
            getEntityData().setBoolean("es_summoned", true);
            p.addChatMessage(new ChatComponentText("§b" + h.display + ": §fAku ikut denganmu."));
            return true;
        }
        if (isTamedBy(p) && p.isSneaking()) {
            stay = !stay;
            getNavigator().clearPathEntity();
            p.addChatMessage(new ChatComponentText("§7" + h.display + (stay ? " menunggu di sini." : " mengikutimu lagi.")));
            return true;
        }
        p.addChatMessage(new ChatComponentText((h.civil() ? "§a" : "§b") + h.display + ": §f" + h.line));
        return true;
    }

    @Override
    public void onDeath(DamageSource s) {
        Hero h = getHero();
        if (!worldObj.isRemote) {
            if (h == Hero.RYOJI && isEnemy()) say("Aku menyesal, Renji... aku cuma ingin kembali menjadi rakyat biasa.");
            if (h == Hero.HAYATO && isEnemy()) say("Ingat ini, Kurosawa!");
            if (h == Hero.AOI && isEnemy()) say("Kau... jauh lebih kuat dari dua minggu lalu.");
        }
        super.onDeath(s);
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (!isEnemy()) return;
        Hero h = getHero();
        if (h.boss()) {
            entityDropItem(new ItemStack(ElementalSkill.orb, 1, h.power.ordinal()), 0.5F);
            entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 2), 0.5F);
            if (h == Hero.RYOJI) entityDropItem(new ItemStack(ElementalSkill.recordOrdo), 0.5F);
            if (h == Hero.AOI) entityDropItem(new ItemStack(ElementalSkill.aoiSword), 0.5F);
        } else {
            if (rand.nextInt(3) == 0) entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 0), 0.5F);
            if (h.power != null && rand.nextInt(20) == 0) entityDropItem(new ItemStack(ElementalSkill.orb, 1, h.power.ordinal()), 0.5F);
        }
    }

    @Override
    protected String getHurtSound() { return "game.player.hurt"; }
    @Override
    protected String getDeathSound() { return "game.player.die"; }

    @Override
    public void writeEntityToNBT(NBTTagCompound c) {
        super.writeEntityToNBT(c);
        c.setInteger("Hero", getHero().ordinal());
        c.setBoolean("Enemy", isEnemy());
        c.setString("Owner", owner);
        c.setBoolean("Stay", stay);
        c.setBoolean("Init", initialized);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound c) {
        super.readEntityFromNBT(c);
        float hp = getHealth();
        if (c.getBoolean("Init")) { setHero(Hero.get(c.getInteger("Hero")), c.getBoolean("Enemy")); setHealth(hp); }
        owner = c.getString("Owner");
        stay = c.getBoolean("Stay");
    }

    class AIFollowOwner extends EntityAIBase {
        EntityPlayer o;
        AIFollowOwner() { setMutexBits(3); }
        @Override
        public boolean shouldExecute() {
            o = getOwner();
            return o != null && !stay && getAttackTarget() == null && getDistanceSqToEntity(o) > 36;
        }
        @Override
        public boolean continueExecuting() { return o != null && !stay && getAttackTarget() == null && getDistanceSqToEntity(o) > 9 && !getNavigator().noPath(); }
        @Override
        public void startExecuting() { getNavigator().tryMoveToEntityLiving(o, 1.15D); }
        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(o, 10F, 40F);
            if (getDistanceSqToEntity(o) > 24 * 24 && o.onGround) {
                setLocationAndAngles(o.posX + rand.nextInt(3) - 1, o.posY, o.posZ + rand.nextInt(3) - 1, rotationYaw, rotationPitch);
                getNavigator().clearPathEntity();
            } else if (ticksExisted % 10 == 0) getNavigator().tryMoveToEntityLiving(o, 1.15D);
        }
    }
}
