package com.dtf.bot.printerra.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderStatus {
    OPEN("Открыто"),
    IN_PROGRESS("В процессе"),
    CLOSED("Закрыто");
    private final String displayName;
}
