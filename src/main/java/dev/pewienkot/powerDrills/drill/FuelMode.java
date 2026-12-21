package dev.pewienkot.powerDrills.drill;

/**
 * How the fuel is used, when an area upgrade breaks many blocks at once
 */
public enum FuelMode {

    /** One portion of fuel for the whole action, no matter how many blocks are broken **/
    ONCE,

    /** One portion of fuel for every broken block **/
    PER_BLOCK
}
