package com.forgecraft.item;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tier;

public class SignatureAxeItem extends AxeItem {
    private final SignatureKind kind;

    public SignatureAxeItem(Tier tier, Properties properties, SignatureKind kind) {
        super(tier, properties);
        this.kind = kind;
    }

    public SignatureKind kind() {
        return this.kind;
    }
}
