package com.dtf.bot.printerra.session;

import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.enums.BotState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSession {
    private BotState state = BotState.MAIN_MENU;
    private OrderDraft orderDraft;
    private Integer selectedOrderId;
    private String selectedField;
}
