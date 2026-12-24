package com.dtf.bot.printerra.enums;

public enum BotState {

    // Главное меню
    MAIN_MENU,

    // Создание заказа
    WAITING_ORDER_ID,
    WAITING_ATTACHMENT_MODE,
    WAITING_FILE_COUNT,
    WAITING_OTHER_FILE,
    WAITING_IMAGE,
    WAITING_IMAGE_SIZE,
    WAITING_CUSTOM_WIDTH,
    WAITING_CUSTOM_HEIGHT,
    WAITING_PHONE,
    WAITING_PICKUP_POINT,
    WAITING_DESCRIPTION,
    WAITING_CONFIRMATION,

    // Поиск заказа
    WAITING_SEARCH_ID,

    // Редактирование заказа
    WAITING_EDIT_ID,
    WAITING_EDIT_FIELD,
    WAITING_EDIT_VALUE,

    // Удаление заказа
    WAITING_DELETE_ID,
    WAITING_DELETE_CONFIRMATION
}