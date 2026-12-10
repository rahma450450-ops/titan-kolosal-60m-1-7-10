package com.elemental.skill.client;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.Hero;
import com.elemental.skill.entity.EntityHero;
import com.elemental.skill.entity.EntityLittleDemon;
import com.elemental.skill.entity.EntitySoulless;
import net.minecraft.block.Block;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/** Renderer R15 untuk semua karakter (dan pemain). */
public class RenderR15 extends RendererLivingEntity {
    private final ModelR15 r15;
    private static final Map<String, ResourceLocation> TEX = new HashMap<String, ResourceLocation>();

    public RenderR15(ModelR15 model, float shadow) {
        super(model, shadow);
        r15 = model;
    }

    static ResourceLocation tex(String n) {
        ResourceLocation r = TEX.get(n);
        if (r == null) { r = new ResourceLocation(ElementalSkill.MODID, "textures/entity/" + n + ".png"); TEX.put(n, r); }
        return r;
    }

    public static int kindOf(Entity e) {
        if (e instanceof EntityHero) {
            Hero h = ((EntityHero) e).getHero();
            if (h == Hero.RENJI) return ModelR15.K_CRAB;
            if (h == Hero.YUNA) return ModelR15.K_PONY;
            if (h == Hero.RYOJI) return ModelR15.K_LONGHAIR;
            return 0;
        }
        if (e instanceof EntityLittleDemon) return ModelR15.K_HORNS | ModelR15.K_WINGS | ModelR15.K_TAIL | ModelR15.K_FLY;
        if (e instanceof EntitySoulless) return ModelR15.K_CHIN | ModelR15.K_ROBE;
        return 0;
    }

    public static float scaleOf(Entity e) {
        if (e instanceof EntityHero) return ((EntityHero) e).getHero().scale * 0.9375F;
        if (e instanceof EntityLittleDemon) return ((EntityLittleDemon) e).getGrowth() * 0.62F;
        if (e instanceof EntitySoulless) return 1.18F;
        return 0.9375F;
    }

    @Override
    public void doRender(EntityLivingBase e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof EntityHero && ((EntityHero) e).isEnemy() && ((EntityHero) e).getHero().boss()) BossStatus.setBossStatus((IBossDisplayData) e, true);
        if (e instanceof EntitySoulless) BossStatus.setBossStatus((IBossDisplayData) e, true);
        r15.kind = kindOf(e);
        float[] a = ClientAnim.get(e.getEntityId(), pt);
        r15.pose = a == null ? 0 : (int) a[0];
        r15.poseT = a == null ? 0 : a[1];
        r15.sneak = e.isSneaking();
        r15.holding = e.getHeldItem() != null;
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { doRender((EntityLivingBase) e, x, y, z, yaw, pt); }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        float s = scaleOf(e);
        GL11.glScalef(s, s, s);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        if (e instanceof AbstractClientPlayer) return ((AbstractClientPlayer) e).getLocationSkin();
        if (e instanceof EntityHero) return tex("hero/" + ((EntityHero) e).getHero().key());
        if (e instanceof EntityLittleDemon) return tex("iblis_kecil");
        if (e instanceof EntitySoulless) return tex("tanpa_jiwa");
        return tex("hero/renji");
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float pt) {
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
        super.renderEquippedItems(e, pt);
        ItemStack s = e.getHeldItem();
        if (s == null || s.getItem() == null) return;
        Item it = s.getItem();
        GL11.glPushMatrix();
        r15.postRenderHand(0.0625F);
        GL11.glTranslatef(0.0F, -0.0625F, 0.0625F);
        IItemRenderer custom = MinecraftForgeClient.getItemRenderer(s, IItemRenderer.ItemRenderType.EQUIPPED);
        boolean is3D = custom != null && custom.shouldUseRenderHelper(IItemRenderer.ItemRenderType.EQUIPPED, s, IItemRenderer.ItemRendererHelper.BLOCK_3D);
        if (it instanceof ItemBlock && (is3D || RenderBlocks.renderItemIn3d(Block.getBlockFromItem(it).getRenderType()))) {
            float f = 0.375F;
            GL11.glTranslatef(0.0F, 0.1875F, -0.3125F);
            GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(-f, -f, f);
        } else if (it == Items.bow) {
            float f = 0.625F;
            GL11.glTranslatef(0.0F, 0.125F, 0.3125F);
            GL11.glRotatef(-20.0F, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(f, -f, f);
            GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        } else if (it.isFull3D()) {
            float f = it == ElementalSkill.qabuSword ? 1.25F : 0.625F;
            if (it.shouldRotateAroundWhenRendering()) { GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F); GL11.glTranslatef(0.0F, -0.125F, 0.0F); }
            GL11.glTranslatef(0.0F, 0.1875F, 0.0F);
            if (it == ElementalSkill.qabuSword) GL11.glTranslatef(0.0F, 0.25F, 0.0F);
            GL11.glScalef(f, -f, f);
            GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        } else {
            float f = 0.375F;
            GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
            GL11.glScalef(f, f, f);
            GL11.glRotatef(60.0F, 0.0F, 0.0F, 1.0F);
            GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
        }
        if (it.requiresMultipleRenderPasses()) {
            for (int i = 0; i < it.getRenderPasses(s.getItemDamage()); i++) {
                int c = it.getColorFromItemStack(s, i);
                GL11.glColor4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1.0F);
                renderManager.itemRenderer.renderItem(e, s, i);
            }
        } else {
            int c = it.getColorFromItemStack(s, 0);
            GL11.glColor4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1.0F);
            renderManager.itemRenderer.renderItem(e, s, 0);
        }
        GL11.glPopMatrix();
    }

    @Override
    protected boolean func_110813_b(EntityLivingBase e) {
        if (e instanceof EntityPlayer) return super.func_110813_b(e) && e != renderManager.livingPlayer;
        return super.func_110813_b(e);
    }
}
