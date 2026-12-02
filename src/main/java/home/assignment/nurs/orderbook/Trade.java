package home.assignment.nurs.orderbook;

import home.assignment.nurs.utils.PriceConverter;

public final class Trade {
    private final long tradeId;
    private final long price;
    private final long volume;
    private final long sellOrderId;
    private final String sellParticipantId;
    private final long sellRemaining;
    private final long buyOrderId;
    private final String buyParticipantId;
    private final long buyRemaining;

    public Trade(long tradeId, long price, long volume,
                 long buyOrderId, String buyParticipantId, long buyRemaining,
                 long sellOrderId, String sellParticipantId, long sellRemaining) {
        this.tradeId = tradeId;
        this.price = price;
        this.volume = volume;
        this.buyOrderId = buyOrderId;
        this.buyParticipantId = buyParticipantId;
        this.buyRemaining = buyRemaining;
        this.sellOrderId = sellOrderId;
        this.sellParticipantId = sellParticipantId;
        this.sellRemaining = sellRemaining;
    }

    @Override
    public String toString() {
        return "TRADE tradeId-" + tradeId + ": " + volume + "@" + PriceConverter.convertToString(price) + "  buy orderId-" + buyOrderId + " (participantId: " + buyParticipantId + ")"
                + "  sell orderId-" + sellOrderId + " (participantId: " + sellParticipantId + ")";
    }

    public long getTradeId() {
        return tradeId;
    }

    public long getPrice() {
        return price;
    }

    public long getVolume() {
        return volume;
    }

    public long getBuyOrderId() {
        return buyOrderId;
    }

    public String getBuyParticipantId() {
        return buyParticipantId;
    }

    public long getBuyRemaining() {
        return buyRemaining;
    }

    public long getSellOrderId() {
        return sellOrderId;
    }

    public String getSellParticipantId() {
        return sellParticipantId;
    }

    public long getSellRemaining() {
        return sellRemaining;
    }

}
