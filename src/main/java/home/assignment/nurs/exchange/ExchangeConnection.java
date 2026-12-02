package home.assignment.nurs.exchange;

import home.assignment.nurs.orderbook.OrderSide;
import home.assignment.nurs.orderbook.OrderType;

public interface ExchangeConnection {

    void onOrderAccepted(long orderId, OrderSide side, OrderType type, long price, long volume);

    void onOrderFilled(long orderId, long tradeId, long price, long fillVolume, long remainingVolume);

    void onOrderCancelled(long orderId, long cancelledVolume, OrderCancelReason reason);

    void onOrderAmended(long orderId, long newPrice, long newRemainingVolume);

    void onRequestReject(long orderId, RejectReason reason);
}
