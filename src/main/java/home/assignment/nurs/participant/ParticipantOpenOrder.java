package home.assignment.nurs.participant;

import home.assignment.nurs.orderbook.OrderSide;
import home.assignment.nurs.orderbook.OrderType;
import home.assignment.nurs.utils.PriceConverter;
// note: only because we have 1 symbol, we can count it all in one class
public final class ParticipantOpenOrder{
    private final long orderId;
    private final OrderSide side;
    private final OrderType type;
    private long price;
    private long openOrdersVolume;
    private long filledOrdersVolume;

    ParticipantOpenOrder(long orderId, OrderSide side, OrderType type, long price, long volume) {
        this.orderId = orderId;
        this.side = side;
        this.type = type;
        this.price = price;
        this.openOrdersVolume = volume;
    }

    void copyFromExchangeRemainingVolume(long fillVolume, long remainingVolume) {
        this.filledOrdersVolume += fillVolume;
        this.openOrdersVolume = remainingVolume;
    }

    void applyAmend(long newPrice, long newRemainingVolume) {
        this.price = newPrice;
        this.openOrdersVolume = newRemainingVolume;
    }

    @Override
    public String toString() {
        String priceText = type == OrderType.MARKET ? "MKT" : PriceConverter.convertToString(price);
        return "orderId-" + orderId + " " + side + " " + openOrdersVolume + " @ " + priceText + " (filled " + filledOrdersVolume + ")";
    }
}
