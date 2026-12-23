package com.dtf.bot.printerra.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PickupPoint {
    IZMAIL("Измаил"),
    MUNCESTI("Мунчешты");
    private final String displayName;
}
