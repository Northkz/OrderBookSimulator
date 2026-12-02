package home.assignment.nurs.orderbook;

 final class PriceLevelList {

    private final long priceLvl;
    private long totalOrdersPrice;
    private Order tail;
    private Order head;

    PriceLevelList(long price) {
        this.priceLvl = price;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public long getPrice() {
        return priceLvl;
    }

    public long getTotalOrdersPrice() {
        return totalOrdersPrice;
    }

    public Order getHeadOrderOfPriceLevel(){
        return head;
    }

    void addOrder(Order order){
        order.priceLvlList = this;
        order.nextOrderNode = null;

        if (isEmpty()){
            order.prevOrderNode = null;
            head = order;
        } else {
            tail.nextOrderNode = order;
            order.prevOrderNode = tail;
        }
        tail = order;

        totalOrdersPrice += order.getRemainingVolume();
    }

    void removeOrder(Order order){
        if (order.priceLvlList != this) {
            return;
        }

        Order prev = order.prevOrderNode;
        Order next = order.nextOrderNode;

        if (prev != null) {
            prev.nextOrderNode = next;
        } else {
            head = next; // removing from the front of the list (FIFO)
        }

        if (next != null) {
            next.prevOrderNode = prev;
        } else {
            tail = prev;
        }

        order.prevOrderNode = null;
        order.nextOrderNode = null;
        order.priceLvlList = null;
        totalOrdersPrice -= order.getRemainingVolume();
    }

    void decreaseTotalOrdersPrice(long volume) {
        totalOrdersPrice -= volume;
    }

}
