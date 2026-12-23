package com.dtf.bot.printerra.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ImageSize {
    A3("A3", 297, 420),
    A4("A4", 210, 297),
    A5("A5", 148, 210),
    A6("A6", 105, 148),
    CUSTOM("Свой размер", null, null);
    private final String displayName;
    private final Integer widthMm;
    private final Integer heightMm;
}
