package com.dtf.bot.printerra.orders.enums;

/** Reference: a mug held in the right hand. UNSPECIFIED is only for historical records. */
public enum MugPosition {
    OPPOSITE_HANDLE, BEHIND_HANDLE, IN_FRONT_OF_HANDLE, NOT_APPLICABLE, UNSPECIFIED;
    public boolean isActualPosition() {
        return this == OPPOSITE_HANDLE || this == BEHIND_HANDLE || this == IN_FRONT_OF_HANDLE;
    }
}
