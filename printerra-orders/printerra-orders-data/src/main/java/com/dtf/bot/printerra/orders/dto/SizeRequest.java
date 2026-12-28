package com.dtf.bot.printerra.orders.dto;
import com.dtf.bot.printerra.orders.enums.ImageSize;
public record SizeRequest(ImageSize format, Integer widthMm, Integer heightMm) {}
