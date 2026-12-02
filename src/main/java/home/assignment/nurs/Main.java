package home.assignment.nurs;

import home.assignment.nurs.exchange.Exchange;
import home.assignment.nurs.participant.MarketParticipant;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class Main {

    private static final Exchange exchange = new Exchange();
    private static final Map<String, MarketParticipant> participants = new HashMap<>();

    public static void main(String[] args) throws IOException {
        System.out.println("===============Order Book Simulator Rules ============");
        System.out.println("Supported command: BUY,  SELL, CANCEL, AMEND_P (price amend), AMEND_Q (volume amend)");
        System.out.println("Supported order types: MARKET, LIMIT\n");
        System.out.println("Input format for 'BUY/SELL': <participantName> <BUY/SELL> <orderType> <volume> <price>");
        System.out.println("Input format for 'CANCEL':  <participantName> CANCEL <orderId>");
        System.out.println("Input format for 'AMEND_P':  <participantName> AMEND_P <orderId> <New Price>");
        System.out.println("Input format for 'AMEND_Q':  <participantName> AMEND_Q <orderId> <New Volume>\n");

        System.out.println("Type commands like: Nursultan BUY LIMIT 200 10.3\n");

        System.out.println("if you want to see order book, type 'BOOK'");
        System.out.println("if you want to stop, type 'EXIT' keyword\n");
        System.out.println("NOTE: inputs are not case sensitive");
        System.out.println("NOTE: in the order book, volume is shown as remaining/requested format e.g. 200/300 = 200 still open out of 300 placed");


        System.out.println("===============Order Book Simulator Start ============");
        BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = userInput.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.equalsIgnoreCase("EXIT")) {
                break;
            }

            try {
                execute(line);
            } catch (RuntimeException e) {
                System.out.println("Please type in correct commands: " + e.getMessage());
            }
        }
    }
    private static String findInputKey(String[] words, int index, String what) {
        if (index >= words.length) {
            throw new IllegalArgumentException("missing " + what);
        }
        return words[index];
    }

    private static void execute(String line) {
        String[] words = line.split("\\s+");

        if (words[0].equalsIgnoreCase("BOOK")) {
            exchange.printOrderBook();
            return;
        }

        String name = words[0];
        String action = findInputKey(words, 1, "action").toUpperCase();

        switch (action) {
            case "BUY", "SELL" -> placeOrder(name, action, words);
            case "CANCEL" -> {
                long orderId = Long.parseLong(findInputKey(words, 2, "order id"));
                participantOf(name).cancel(orderId);
            }
            case "AMEND_Q" -> {
                long orderId = Long.parseLong(findInputKey(words, 2, "order id"));
                long newVolume = Long.parseLong(findInputKey(words, 3, "new volume"));
                participantOf(name).amendVolume(orderId, newVolume);
            }
            case "AMEND_P" -> {
                long orderId = Long.parseLong(findInputKey(words, 2, "order id"));
                double newPrice = Double.parseDouble(findInputKey(words, 3, "new price"));
                participantOf(name).amendPrice(orderId, newPrice);
            }
            default -> throw new IllegalArgumentException("unknown action " + action);
        }
    }

    private static MarketParticipant participantOf(String name) {
        return participants.computeIfAbsent(name.toUpperCase(), n -> new MarketParticipant(n, exchange));
    }



    private static void placeOrder(String name, String action, String[] words) {
        boolean isBuy = action.equals("BUY");
        String type = findInputKey(words, 2, "order type (LIMIT or MARKET)").toUpperCase();
        long volume = Long.parseLong(findInputKey(words, 3, "volume"));

        switch (type) {
            case "LIMIT" -> {
                double price = Double.parseDouble(findInputKey(words, 4, "price"));
                MarketParticipant participant = participantOf(name);
                if (isBuy) {
                    participant.buyLimit(volume, price);
                } else {
                    participant.sellLimit(volume, price);
                }
            }
            case "MARKET" -> {
                MarketParticipant participant = participantOf(name);
                if (isBuy) {
                    participant.buyMarket(volume);
                } else {
                    participant.sellMarket(volume);
                }
            }
            default -> {
                throw new IllegalArgumentException("unknown order type: " + type);
            }
        }
    }

}
