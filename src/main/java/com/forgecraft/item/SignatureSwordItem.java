package com.forgecraft.item;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

public class SignatureSwordItem extends SwordItem {
    private final SignatureKind kind;

    public SignatureSwordItem(Tier tier, Properties properties, SignatureKind kind) {
        super(tier, properties);
        this.kind = kind;
    }

    public SignatureKind kind() {
        return this.kind;
    }
}
