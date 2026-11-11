package com.forgecraft.forge;

/**
 * Client/server action ids for the forge anvil GUI. Heating, blowing and
 * quenching now happen in the world (hearth, bellows, quench barrel), so the
 * anvil only exposes hammer, mark and repair actions.
 */
public final class ForgeActions {
    private ForgeActions() {
    }

    public static final int STRIKE = 0;
    public static final int SELECT_MARK = 1;
    public static final int REPAIR = 2;
    public static final int WELD = 3;
    public static final int NORMALIZE = 4;
    public static final int DEENCHANT = 5;
    public static final int REFORGE = 6;
    public static final int RESTORE = 7;
    public static final int PROMOTE = 8;
}
