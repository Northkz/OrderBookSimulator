package home.assignment.nurs.exchange;

import home.assignment.nurs.orderbook.Order;
import home.assignment.nurs.orderbook.OrderBook;
import home.assignment.nurs.orderbook.OrderSide;
import home.assignment.nurs.orderbook.OrderType;
import home.assignment.nurs.orderbook.Trade;
import home.assignment.nurs.utils.PriceConverter;

import java.util.HashMap;
import java.util.List;

public final class Exchange {
    OrderBook orderBook  = new OrderBook();
    HashMap<String, ExchangeConnection> connectedParticipants = new HashMap<>();
    private long availableOrderIds = 1;

    public void connect(String participantId, ExchangeConnection connection){
        this.connectedParticipants.put(participantId, connection);
    }

    // NOTE: this was added for personal debugging use
    public void printOrderBook(){
        System.out.println("[EXCHANGE] OrderBook state:");
        this.orderBook.printOrderBook();
    }

    public long placeOrder(String participantId, OrderSide side, OrderType type, long volume, long price){
        long orderId = this.availableOrderIds++;
        Order order = new Order(orderId, participantId, side, type, price, volume);

        String header = "[EXCHANGE] " + participantId + " PLACE " + side + " " + type + " " + volume;


        if (type == OrderType.LIMIT) {
            header += "@" + PriceConverter.convertToString(price);
        }


        System.out.println(header);
        List<Trade> trades = this.orderBook.placeOrder(order);
        ExchangeConnection orderOwner = this.connectedParticipants.get(participantId);

        if (orderOwner != null) {
            orderOwner.onOrderAccepted(orderId, side, type, order.getPrice(), volume);
        }

        notifyAboutTrades(trades);

        //  NOTE 1: if ther is not enough orders in opposite side, we return cancel on remaining volume of order
        if (type == OrderType.MARKET && !order.isFilled() && orderOwner != null) {
            orderOwner.onOrderCancelled(orderId, order.getRemainingVolume(), OrderCancelReason.NO_LIQUIDITY);
        }

        this.orderBook.printOrderBook();
        return orderId;
    }

    public void cancelOrder(String participantId, long orderId){
        System.out.println("[EXCHANGE] " + participantId + " CANCEL orderId-" + orderId);

        Order order = this.orderBook.findOrder(orderId);

        //  NOTE 2: assignment says all requests are correct, but I decided to add this rejects messages
        // to avoid cases when participants try to cancel what is already canceled or filled
        if (order == null) {
            System.out.println("X_X rejected: orderId-" + orderId + " is not open (might be filled already)");
            sendReject(participantId, orderId, RejectReason.ORDER_NOT_OPEN);
            this.orderBook.printOrderBook();
            return;
        }

        if (!order.getParticipantId().equals(participantId)) {
            System.out.println("X_X rejected: orderId-" + orderId + " does not belong to " + participantId);
            sendReject(participantId, orderId, RejectReason.NOT_OWNER);
            this.orderBook.printOrderBook();
            return;
        }

        long remainingVolume = order.getRemainingVolume();
        this.orderBook.cancelOrder(orderId);


        ExchangeConnection orderOwner = this.connectedParticipants.get(participantId);
        if (orderOwner != null) {
            orderOwner.onOrderCancelled(orderId, remainingVolume, OrderCancelReason.CANCELLED_BY_USER);
        }

        this.orderBook.printOrderBook();
    }

    public void amendVolume(String participantId, long orderId, long newVolume){
        System.out.println("[EXCHANGE] " + participantId + " AMEND QTY orderId-" + orderId + " -> " + newVolume);

        Order order = this.orderBook.findOrder(orderId);

        //  NOTE 3: same as  note 2
        if (order == null) {
            System.out.println("X_X rejected: orderId-" + orderId + " is not open (might be filled already)");
            sendReject(participantId, orderId, RejectReason.ORDER_NOT_OPEN);
            this.orderBook.printOrderBook();
            return;
        }

        if (!order.getParticipantId().equals(participantId)) {
            System.out.println("X_X rejected: orderId-" + orderId + " does not belong to " + participantId);
            sendReject(participantId, orderId, RejectReason.NOT_OWNER);
            this.orderBook.printOrderBook();
            return;
        }

        long volumeBefore = order.getRemainingVolume();
        boolean isSuccessful = this.orderBook.decreaseExistingOrderVolume(orderId, newVolume);


        // NOTE 4: same as  note 2, this was added purely for my own debugging, so i am not sending
        // decrease request on order which already partially filled and would go negative
        if (!isSuccessful) {
            System.out.println("X_X rejected: volume can only go down (now " + volumeBefore + ", asked " + newVolume + ")");
            sendReject(participantId, orderId, RejectReason.INVALID_VOLUME);
            this.orderBook.printOrderBook();
            return;
        }

        ExchangeConnection orderOwner = this.connectedParticipants.get(participantId);
        if (orderOwner != null) {
            if (newVolume == 0) {
                orderOwner.onOrderCancelled(orderId, volumeBefore, OrderCancelReason.CANCELLED_BY_USER);   // amend to 0 = cancel
            } else {
                orderOwner.onOrderAmended(orderId, order.getPrice(), newVolume);
            }
        }

        this.orderBook.printOrderBook();
    }

    public void amendPrice(String participantId, long orderId, long newPrice){
        System.out.println("[EXCHANGE] " + participantId + " AMEND PRICE orderId-" + orderId + " -> " + PriceConverter.convertToString(newPrice));

        Order order = this.orderBook.findOrder(orderId);

        if (order == null) {
            System.out.println("X_X rejected: orderId-" + orderId + " is not open (might be filled already)");
            sendReject(participantId, orderId, RejectReason.ORDER_NOT_OPEN);
            this.orderBook.printOrderBook();
            return;
        }

        if (!order.getParticipantId().equals(participantId)) {
            System.out.println("X_X rejected: orderId-" + orderId + " does not belong to " + participantId);
            sendReject(participantId, orderId, RejectReason.NOT_OWNER);
            this.orderBook.printOrderBook();
            return;
        }

        ExchangeConnection orderOwner = this.connectedParticipants.get(participantId);
        if (orderOwner != null) {
            orderOwner.onOrderAmended(orderId, newPrice, order.getRemainingVolume());
        }

        List<Trade> trades = this.orderBook.modifyExistingOrderPrice(orderId, newPrice);
        notifyAboutTrades(trades);

        this.orderBook.printOrderBook();
    }

    private void sendReject(String participantId, long orderId, RejectReason reason){
        ExchangeConnection requester = this.connectedParticipants.get(participantId);
        if (requester != null) {
            requester.onRequestReject(orderId, reason);
        }
    }

    private void notifyAboutTrades(List<Trade> trades){
        for (Trade trade : trades) {
            System.out.println(trade);
            sendTradeInfo(trade.getBuyParticipantId(), trade.getBuyOrderId(), trade, trade.getBuyRemaining());
            sendTradeInfo(trade.getSellParticipantId(), trade.getSellOrderId(), trade, trade.getSellRemaining());
        }
    }

    private void sendTradeInfo(String participantId, long orderId, Trade trade, long remainingVolume){
        ExchangeConnection connection = this.connectedParticipants.get(participantId);
        if (connection != null) {
            connection.onOrderFilled(orderId, trade.getTradeId(), trade.getPrice(), trade.getVolume(), remainingVolume);
        }
    }


}
