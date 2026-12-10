package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.ResourceLocation;

public class ItemESRecord extends ItemRecord {
    public ItemESRecord(String name) {
        super("es_" + name);
        setUnlocalizedName("record");
        setTextureName(ElementalSkill.MODID + ":record_" + name);
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public ResourceLocation getRecordResource(String name) {
        return new ResourceLocation(ElementalSkill.MODID + ":records." + recordName.substring(3));
    }
}
