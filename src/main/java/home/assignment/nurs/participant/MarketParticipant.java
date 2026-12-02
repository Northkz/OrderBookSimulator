package home.assignment.nurs.participant;

import home.assignment.nurs.exchange.Exchange;
import home.assignment.nurs.exchange.ExchangeConnection;
import home.assignment.nurs.exchange.OrderCancelReason;
import home.assignment.nurs.exchange.RejectReason;
import home.assignment.nurs.orderbook.OrderSide;
import home.assignment.nurs.orderbook.OrderType;
import home.assignment.nurs.utils.PriceConverter;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MarketParticipant implements ExchangeConnection {

    private final String participantId;
    private final Exchange exchange;
    private final Map<Long, ParticipantOpenOrder> openOrders = new LinkedHashMap<>(); // NOTE: to keep oldest first order

    public MarketParticipant(String participantId, Exchange exchange){
        this.participantId = participantId;
        this.exchange = exchange;
        this.exchange.connect(participantId, this);
    }

    public long buyLimit(long volume, double price){
        long tickPrice = PriceConverter.convertToTick(price);
        return this.exchange.placeOrder(this.participantId, OrderSide.BUY, OrderType.LIMIT, volume, tickPrice);
    }


    public long sellLimit(long volume, double price){
        long tickPrice = PriceConverter.convertToTick(price);
        return this.exchange.placeOrder(this.participantId, OrderSide.SELL, OrderType.LIMIT, volume, tickPrice);
    }

    // NOTE: price is 0 because MARKET type orders sell/buy best options, does not depend on price
    public long buyMarket(long volume){
        return this.exchange.placeOrder(this.participantId, OrderSide.BUY, OrderType.MARKET, volume, 0);
    }

    public long sellMarket(long volume){
        return this.exchange.placeOrder(this.participantId, OrderSide.SELL, OrderType.MARKET, volume, 0);
    }

    public void cancel(long orderId){
        this.exchange.cancelOrder(this.participantId, orderId);
    }

    public void amendVolume(long orderId, long newVolume){
        this.exchange.amendVolume(this.participantId, orderId, newVolume);
    }

    public void amendPrice(long orderId, double newPrice){
        this.exchange.amendPrice(this.participantId, orderId, PriceConverter.convertToTick(newPrice));
    }


    // incoming callback msgs from exchange: 1. update records, 2. print the message, 3. print open orders
    @Override
    public void onOrderAccepted(long orderId, OrderSide side, OrderType type, long price, long volume) {
        this.openOrders.put(orderId, new ParticipantOpenOrder(orderId, side, type, price, volume));

        String ackMsg = "<- ACK orderId-" + orderId + " " + side + " " + type + " " + volume;
        if (type == OrderType.LIMIT) {
            ackMsg += "@" + PriceConverter.convertToString(price);
        }
        System.out.println("[" + this.participantId + "] " + ackMsg);
        printOpenOrders();
    }

    @Override
    public void onOrderFilled(long orderId, long tradeId, long price, long fillVolume, long remainingVolume) {
        ParticipantOpenOrder order = this.openOrders.get(orderId);
        if (order != null) {
            order.copyFromExchangeRemainingVolume(fillVolume, remainingVolume);
        }
        if (remainingVolume == 0) {
            this.openOrders.remove(orderId);
        }

        String kind = remainingVolume == 0 ? "FULL FILL" : "PARTIAL FILL";
        System.out.println("[" + this.participantId + "] <- " + kind + " orderId-" + orderId + " " + fillVolume + " @ " + PriceConverter.convertToString(price)
                + ", remaining " + remainingVolume);
        printOpenOrders();
    }

    @Override
    public void onOrderCancelled(long orderId, long cancelledVolume, OrderCancelReason reason) {
        this.openOrders.remove(orderId);

        System.out.println("[" + this.participantId + "] <- CANCELLED orderId-" + orderId + " " + cancelledVolume + " (" + reason + ")");
        printOpenOrders();
    }

    @Override
    public void onOrderAmended(long orderId, long newPrice, long newRemainingVolume) {
        ParticipantOpenOrder order = this.openOrders.get(orderId);
        if (order != null) {
            order.applyAmend(newPrice, newRemainingVolume);
        }

        System.out.println("[" + this.participantId + "] <- AMENDED orderId-" + orderId + " now " + newRemainingVolume + " @ " + PriceConverter.convertToString(newPrice));
        printOpenOrders();
    }

    @Override
    public void onRequestReject(long orderId, RejectReason reason) {
        System.out.println("[" + this.participantId + "] <- REJECTED orderId-" + orderId + " (" + reason + ")");
        printOpenOrders();
    }

    private void printOpenOrders() {
        if (this.openOrders.isEmpty()) {
            System.out.println("[" + this.participantId + "] open orders: none");
            return;
        }
        System.out.println("[" + this.participantId + "] Open orders:");
        for (ParticipantOpenOrder order : this.openOrders.values()) {
            System.out.println("[" + this.participantId + "]      " + order);
        }
    }
}
