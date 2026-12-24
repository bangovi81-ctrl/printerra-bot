package com.dtf.bot.printerra.bot.callback;

import com.dtf.bot.printerra.bot.keyboard.CreateOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.KeyboardSupport;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.enums.PickupPoint;
import com.dtf.bot.printerra.exception.InvalidOrderException;
import com.dtf.bot.printerra.service.OrderFormService;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

/** Кнопки заполнения формы и подтверждения нового заказа. */
@Component
public class CreateOrderCallbackHandler implements CallbackActionHandler {

    private final OrderFormService orderFormService;
    private final CreateOrderKeyboardFactory createOrderKeyboardFactory;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;
    private final CallbackMessageSender sender;

    public CreateOrderCallbackHandler(
            OrderFormService orderFormService,
            CreateOrderKeyboardFactory createOrderKeyboardFactory,
            MainMenuKeyboardFactory mainMenuKeyboardFactory,
            CallbackMessageSender sender
    ) {
        this.orderFormService = orderFormService;
        this.createOrderKeyboardFactory = createOrderKeyboardFactory;
        this.mainMenuKeyboardFactory = mainMenuKeyboardFactory;
        this.sender = sender;
    }

    @Override
    public Set<String> actions() {
        return Set.of(
                "CREATE", "SIZE", "MORE", "PICKUP", "CONFIRM_CREATE"
        );
    }

    @Override
    public void handle(CallbackContext context) {

        switch (context.action()) {
            case "CREATE" -> startOrder(context);
            case "SIZE" -> handleSize(context, context.argument(1));
            case "MORE" -> handleMoreImages(context, context.argument(1));
            case "PICKUP" -> handlePickupPoint(context, context.argument(1));
            case "CONFIRM_CREATE" -> confirmCreate(
                    context,
                    Integer.valueOf(context.argument(1))
            );
            default -> throw new IllegalArgumentException(
                    "Неизвестная команда создания заказа"
            );
        }
    }

    private void startOrder(CallbackContext context) {

        orderFormService.startOrder(context.userId());

        sender.send(context.chatId(),
                "Введите пятизначный ID заказа",
                KeyboardSupport.cancelOnly());
    }

    private void handleSize(CallbackContext context, String value) {

        ImageSize size = ImageSize.valueOf(value);

        orderFormService.setImageSize(context.userId(), size);

        if (size == ImageSize.CUSTOM) {
            sender.send(context.chatId(),
                    "Введите ширину изображения в миллиметрах:",
                    KeyboardSupport.cancelOnly());
        } else {
            sender.send(context.chatId(),
                    "Желаете ли вы добавить ещё одну картинку?",
                    createOrderKeyboardFactory.moreImages());
        }
    }

    private void handleMoreImages(CallbackContext context, String value) {

        boolean answer = switch (value) {
            case "YES" -> true;
            case "NO" -> false;
            default -> throw new InvalidOrderException(
                    "Необходимо выбрать Да или Нет"
            );
        };

        orderFormService.addMoreImages(context.userId(), answer);

        if (answer) {
            sender.send(context.chatId(),
                    "Отправьте одно изображение как файл",
                    KeyboardSupport.cancelOnly());
        } else {
            sender.send(context.chatId(),
                    "Введите номер телефона клиента:",
                    KeyboardSupport.cancelOnly());
        }
    }

    private void handlePickupPoint(CallbackContext context, String value) {

        PickupPoint pickupPoint = PickupPoint.valueOf(value);

        orderFormService.setPickupPoint(context.userId(), pickupPoint);

        sender.send(context.chatId(),
                "Введите описание заказа:",
                KeyboardSupport.cancelOnly());
    }

    private void confirmCreate(CallbackContext context, Integer orderId) {

        OrderDraft draft = orderFormService.getPreview(context.userId());

        if (!Objects.equals(draft.getOrderId(), orderId)) {
            throw new InvalidOrderException(
                    "Кнопка относится к другому заказу"
            );
        }

        Order order = orderFormService.confirmOrder(context.userId());

        sender.send(context.chatId(),
                "Заказ №" + order.getOrderId() + " успешно создан!",
                mainMenuKeyboardFactory.mainMenu());
    }
}
