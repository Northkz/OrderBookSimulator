package home.assignment.nurs.orderbook;

import home.assignment.nurs.utils.PriceConverter;

public final class Order {
    private final long orderId;
    private final String participantId;
    private final OrderSide side;
    private final OrderType type;
    private final long requestedVolume;
    private long price;
    private long remainingVolume;

    // NOTE: to provide O(1) on cancel, we use intrusive linked list (each order keeps next and prev node)
    Order prevOrderNode;
    Order nextOrderNode;
    PriceLevelList priceLvlList;


    public Order(long orderId, String participantId, OrderSide side, OrderType type, long price, long volume) {
        this.orderId = orderId;
        this.participantId = participantId;
        this.side = side;
        this.type = type;
        this.price = type == OrderType.MARKET ? 0 : price;
        this.requestedVolume = volume;
        this.remainingVolume = volume;
    }


    public long getOrderId() {
        return this.orderId;
    }

    public String getParticipantId() {
        return this.participantId;
    }

    public OrderSide getSide() {
        return this.side;
    }

    public OrderType getType() {
        return type;
    }

    public long getPrice() {
        return this.price;
    }

    public long getRemainingVolume() {
        return this.remainingVolume;
    }

    void setPrice(long price) {
        this.price = price;
    }

    void decreaseRemainingVolume(long volume) {
        this.remainingVolume -= volume;
        if (priceLvlList != null) {
            priceLvlList.decreaseTotalOrdersPrice(volume);
            if (isFilled()) {
                priceLvlList.removeOrder(this);
            }
        }
    }

    public boolean isFilled(){
        return this.remainingVolume == 0;
    }

    @Override
    public String toString() {
        String priceText = PriceConverter.convertToString(price);
        return "Order{Order-id=" + orderId + ", participant=" + participantId  + ", " + side + " " + remainingVolume + "/" + requestedVolume  + "@" + priceText + "}";
    }

}
