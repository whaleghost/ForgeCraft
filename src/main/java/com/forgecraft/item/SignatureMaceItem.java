package com.forgecraft.item;

import net.minecraft.world.item.MaceItem;

public class SignatureMaceItem extends MaceItem {
    private final SignatureKind kind;

    public SignatureMaceItem(Properties properties, SignatureKind kind) {
        super(properties);
        this.kind = kind;
    }

    public SignatureKind kind() {
        return this.kind;
    }
}
