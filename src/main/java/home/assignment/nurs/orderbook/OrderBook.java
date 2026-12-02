package home.assignment.nurs.orderbook;

import home.assignment.nurs.utils.PriceConverter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;

public final class OrderBook {

    private final TreeMap<Long, PriceLevelList> buyOrdersMap = new TreeMap<>(Comparator.reverseOrder()); // top is hihg price orders
    private final TreeMap<Long, PriceLevelList> sellOrdersMap = new TreeMap<>(); // top is cheapest price orders
    private final HashMap<Long, Order> orderIdToOrderMap = new HashMap<>();


    private long availableTradeId = 1;

    public Order findOrder(long orderId){
        return this.orderIdToOrderMap.get(orderId);
    }


    private void removeIfEmptyPriceLevel(OrderSide side, PriceLevelList lvl) {
        if (lvl.isEmpty()) {
            if(side == OrderSide.BUY){
                this.buyOrdersMap.remove(lvl.getPrice());
            }
            else{
                this.sellOrdersMap.remove(lvl.getPrice());
            }
        }
    }

    private boolean isTradeAcceptable(Order order, long price) {
        if (order.getType() == OrderType.MARKET) { // all good
            return true;
        }
        if (order.getSide() == OrderSide.BUY) {
            // buy Q@P ready to trade with sell Q@P or cheaper
            return order.getPrice() >= price;
        }

        // sell Q@P ready to trade with buy at Q@P or higher
        return order.getPrice() <= price;
    }

    void addNewOrder(Order order){
        TreeMap<Long, PriceLevelList> priceToOrdersMap = order.getSide() == OrderSide.BUY ? this.buyOrdersMap : this.sellOrdersMap;


        PriceLevelList lvl = priceToOrdersMap.computeIfAbsent(order.getPrice(), PriceLevelList::new);
        lvl.addOrder(order);

        this.orderIdToOrderMap.put(order.getOrderId(), order);
    }

    public Order cancelOrder(long orderId){
        Order order = this.orderIdToOrderMap.remove(orderId);
        if (order == null) {
            return null;
        }

        PriceLevelList lvl = order.priceLvlList;
        lvl.removeOrder(order);
        removeIfEmptyPriceLevel(order.getSide(), lvl);

        return order;
    }

    public List<Trade> placeOrder(Order order){
        List<Trade> trades = new ArrayList<>();
        matchOrder(order, trades);

        // NOTE: since for MARKET type orders need liquidity, and if we do not have it,
        // we simply drop them and return to participant cancel message on remaining not filled order
        if (order.getType() == OrderType.LIMIT && !order.isFilled()) {
            addNewOrder(order);
        }
        return trades;
    }

    private void matchOrder(Order inputOrder, List<Trade> trades){
        TreeMap<Long, PriceLevelList> targetTradeSideMap = inputOrder.getSide() == OrderSide.BUY ? this.sellOrdersMap : this.buyOrdersMap;

        while (!inputOrder.isFilled() && !targetTradeSideMap.isEmpty()) {
            PriceLevelList bestPriceLvl = targetTradeSideMap.firstEntry().getValue();
            if (!isTradeAcceptable(inputOrder, bestPriceLvl.getPrice())) {
                break;
            }

            Order headOrder = bestPriceLvl.getHeadOrderOfPriceLevel();
            long count = Math.min(inputOrder.getRemainingVolume(), headOrder.getRemainingVolume());

            inputOrder.decreaseRemainingVolume(count);
            headOrder.decreaseRemainingVolume(count);

            if (headOrder.isFilled()) {
                this.orderIdToOrderMap.remove(headOrder.getOrderId());
            }

            Order buyer = inputOrder.getSide() == OrderSide.BUY ? inputOrder : headOrder;
            Order seller = inputOrder.getSide() == OrderSide.BUY ? headOrder : inputOrder;

            trades.add(new Trade(this.availableTradeId++, bestPriceLvl.getPrice(), count,
                    buyer.getOrderId(), buyer.getParticipantId(), buyer.getRemainingVolume(),
                    seller.getOrderId(), seller.getParticipantId(), seller.getRemainingVolume()));

            // if filled, we are remving price list for cleaning
            removeIfEmptyPriceLevel(headOrder.getSide(), bestPriceLvl);
        }
    }


    public boolean decreaseExistingOrderVolume(long orderId, long newVolume){
        Order order = this.orderIdToOrderMap.get(orderId);

        if (order == null) {
            return false;
        }

        if (newVolume < 0 || newVolume >= order.getRemainingVolume()) {
            return false;
        }

        PriceLevelList lvl = order.priceLvlList;
        order.decreaseRemainingVolume(order.getRemainingVolume() - newVolume);

        if (order.isFilled()) {
            this.orderIdToOrderMap.remove(orderId);
            removeIfEmptyPriceLevel(order.getSide(), lvl);
        }


        return true;
    }


    public List<Trade> modifyExistingOrderPrice(long orderId, long newPrice){
        Order order = cancelOrder(orderId);

        if (order == null) {
            return new ArrayList<>();
        }

        order.setPrice(newPrice);
        return placeOrder(order);
    }


    // ========================  print related methods ==============================
    public void printOrderBook(){
        System.out.println("============== ORDER BOOK STATE (Below) ==============\n");
        System.out.println("============== ASK Orders ==============");
        System.out.println("Price | Volume | Order List (priority left to right)");
        if (this.sellOrdersMap.isEmpty()) {
            System.out.println("ASK (0 available)");
        } else {
            for (PriceLevelList lvl : this.sellOrdersMap.descendingMap().values()) {
                printPriceLevelList(lvl);
            }
        }


        System.out.println("============== Bid Orders ===================");
        System.out.println("Price | Volume | Order List (priority left to right)");
        if (this.buyOrdersMap.isEmpty()) {
            System.out.println("BID (0 available)");
        } else {
            for (PriceLevelList lvl : this.buyOrdersMap.values()) {
                printPriceLevelList(lvl);
            }
        }
        System.out.println("===========================================\n");
    }

    private void printPriceLevelList(PriceLevelList lvl){
        StringBuilder orders = new StringBuilder();

        for (Order ordr= lvl.getHeadOrderOfPriceLevel(); ordr != null; ordr = ordr.nextOrderNode) {
            int len = orders.length();

            if (len > 0) {
                orders.append("  |  ");
            }
            orders.append(ordr);
        }

        System.out.println(PriceConverter.convertToString(lvl.getPrice())  + "  " + lvl.getTotalOrdersPrice() + " [" + orders + "]");
    }







}
