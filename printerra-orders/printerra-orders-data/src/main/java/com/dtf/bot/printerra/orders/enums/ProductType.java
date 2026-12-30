package com.dtf.bot.printerra.orders.enums;

public enum ProductType {
    CHILDRENS_T_SHIRTS(OrderCategory.TEXTILE),
    UMBRELLAS(OrderCategory.TEXTILE),
    JACKETS(OrderCategory.TEXTILE),
    VESTS(OrderCategory.TEXTILE),
    SHOPPER_BAGS(OrderCategory.TEXTILE),
    BAGS_BACKPACKS(OrderCategory.TEXTILE),
    THERMAL_UNDERWEAR(OrderCategory.TEXTILE),
    APRONS(OrderCategory.TEXTILE),
    SHORTS(OrderCategory.TEXTILE),
    TROUSERS(OrderCategory.TEXTILE),
    WOMENS_T_SHIRTS(OrderCategory.TEXTILE),
    MENS_T_SHIRTS(OrderCategory.TEXTILE),
    HOODIES(OrderCategory.TEXTILE),
    SWEATSHIRTS(OrderCategory.TEXTILE),
    CAPS(OrderCategory.TEXTILE),
    BOTTLES(OrderCategory.SUBLIMATION),
    MUGS(OrderCategory.SUBLIMATION),
    PILLOWCASES(OrderCategory.SUBLIMATION),
    PENS(OrderCategory.SUBLIMATION),
    THERMAL_MUGS(OrderCategory.SUBLIMATION),
    THERMOSES(OrderCategory.SUBLIMATION),
    PHOTO_STONES(OrderCategory.SUBLIMATION),
    PHOTO_CRYSTALS(OrderCategory.SUBLIMATION),
    KEYCHAINS(OrderCategory.SUBLIMATION),
    PUZZLES(OrderCategory.SUBLIMATION),
    MICE_MOUSEPADS(OrderCategory.SUBLIMATION),
    PHOTO_FRAMES(OrderCategory.SUBLIMATION),
    SUBLIMATION_PAPER(OrderCategory.SUBLIMATION),
    PLAQUES(OrderCategory.SUBLIMATION),
    ALUMINIUM_BOARDS(OrderCategory.SUBLIMATION),
    PLATES(OrderCategory.SUBLIMATION),
    CLOCKS(OrderCategory.SUBLIMATION),
    UNSPECIFIED(OrderCategory.UNSPECIFIED);

    private final OrderCategory category;
    ProductType(OrderCategory category) { this.category = category; }
    public OrderCategory category() { return category; }
}
