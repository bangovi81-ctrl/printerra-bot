package com.dtf.bot.printerra.orders.api;

import com.dtf.bot.printerra.orders.dto.DownloadTicketResponse;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.model.DownloadFile;
import java.util.UUID;

public interface DownloadTicketApi {
    DownloadTicketResponse issue(Actor actor, int orderId, UUID fileId);
    DownloadFile redeem(String ticket);
}
