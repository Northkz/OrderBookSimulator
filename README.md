# Order Book Simulator (Java)

Author: KAMBAR Nursultan

## Assumptions and limitations
- One exchange, one symbol, and one process with no network connection.
- All input instructions are valid (no negative price, volume)
- Participant names are converted to upper case, so `nursultan` and `NURSULTAN` are the same participant.
- Nothing is persisted. The book exists only while the program runs.

## 1. Functionality

### Exchange
- Place order: `LIMIT` or `MARKET`, `BUY` or `SELL`. The exchange gives every order a unique order id and returns it.
- Cancel order: removes the remaining quantity of an open order from the book.
- Amend price: moves an open order to a new price. It may trade straight away if the new price crosses the book.
- Amend quantity down: lowers the remaining quantity of an open order. Amending to `0` cancels it.
- Matching uses price-time priority: best price first, then oldest order first at the same price.
  - The trade price is the price of the resting order.
  - One order can trade across several price levels, and orders can be partially filled.
  - Whatever is left of a `LIMIT` order after matching rests in the book.
  - Whatever is left of a `MARKET` order is cancelled, with reason `NO_LIQUIDITY`.
- After each instruction the exchange prints the trades and the full order book (asks above bids).
- Print order book: `BOOK` command let's user see the state of the order book (was added for personal/debugging purpose)


### Market participants
- Each participant connects to the exchange and gets messages back through the `ExchangeConnection` callback interface:
  `onOrderAccepted`, `onOrderFilled` (partial or full), `onOrderCancelled`, `onOrderAmended`, `onRequestReject`.
- For each message the participant updates its own open-order records and prints them
  (order id, side, remaining volume, price, filled volume).

### Extra input validations and logs (beyond the assignment)
The assignment says every instruction is valid. I still reject a few requests that would otherwise corrupt state:
cancelling or amending an order that is no longer open, an order that belongs to another participant,
and a quantity amend that does not go down. This was added during the testing of the project, purely for debugging purposes.

## 2. Design

### Project structure
- `src/main/java/home/assignment/nurs/`
  - `Main.java`: reads console input, parses commands, creates participants
  - `orderbook/`: the matching engine and book state, with no messaging
    - `OrderBook.java`: bid and ask sides, matching, cancel and amend
    - `PriceLevelList.java`: the FIFO queue of orders at one price
    - `Order.java`: one order, plus its links to the previous and next order at the same price
    - `Trade.java`: one execution between a buy order and a sell order
    - `OrderSide.java`, `OrderType.java`: enums
  - `exchange/`: order ids, routing instructions to the book, and publishing messages
    - `Exchange.java`: the only entry point participants use
    - `ExchangeConnection.java`: the callback interface for messages from the exchange to participants
    - `OrderCancelReason.java`, `RejectReason.java`: enums
  - `participant/`: the participant side
    - `MarketParticipant.java`: sends instructions and handles the exchange's messages
    - `ParticipantOpenOrder.java`: the participant's own record of one open order
  - `utils/`
    - `PriceConverter.java`: converts between decimal prices and integer ticks
- `build.gradle`, `settings.gradle`, `gradlew`: the Gradle build
- `run_orderbook_simulator.sh`: builds and starts the simulator

### Key data structures
- Bids: `TreeMap<Long, PriceLevelList>` sorted in reverse, so `firstEntry()` is always the highest bid.
  Finding, adding or removing a price level costs O(log P), where P is the number of price levels.
- Asks: `TreeMap<Long, PriceLevelList>` in natural order, so `firstEntry()` is always the lowest ask.
- Price level (`PriceLevelList`): an intrusive doubly linked list. Each `Order` holds its own `prev` and `next`
  pointers and a reference to its level. This gives time priority (FIFO), and an order in the middle of the
  queue can be removed in O(1) because prev and next order nodes information are already stored in each order node.
- `HashMap<Long, Order>`: maps an order id to its order, so cancel and amend find the order in O(1).
- `HashMap<String, ExchangeConnection>` in the exchange: sends each callback to the right participant.
- `LinkedHashMap<Long, ParticipantOpenOrder>` in each participant: its open orders, which keep insertion order
  so they print oldest first.

### Time complexity
- Place an order that doesn't match: O(log P), where P is the number of price levels.
- Each fill while matching: O(1), plus O(log P) when a price level becomes empty and is removed
- Cancel: O(1) to find and unlink the order, plus O(log P) if its level becomes empty
- Amend quantity down: O(1). The order keeps its place in the queue.
- Amend price: a cancel followed by a new placement, so the order loses time priority


### Possible enhancements
- **O(1) insert into an existing price level.**
  Placing a limit order currently costs O(log P) (P = number of price levels), because the price level is looked up in the `TreeMap`.
  This could be O(1) when the price level already exists: keep an extra `HashMap<Long, PriceLevelList>` (price -> level) and look the level up there instead of in the `TreeMap`.
  *Why not implemented:* the `TreeMap` and the `HashMap` would then have to stay in sync on every change (level created, level removed).
  If an update fails halfway (e.g. an error after one map is updated but before the other), the order book becomes inconsistent, which is a serious risk for an exchange.
  I kept the simpler single-map version, but the change itself is small and easy to implement.
- **No autoboxing.**
  `TreeMap<Long, ...>` and `HashMap<Long, ...>` box every `long` key into a `Long` object, which creates garbage and slows things down.
  Primitive collections (e.g. fastutil or Eclipse Collections) would avoid this.
  *Why not implemented:* it adds an external dependency and extra complexity, and I was advised that it is unnecessary for this project.
- **Low-latency garbage collector.**
  The project runs with the JVM's default GC (G1), which can pause the application for longer during garbage collection.
  A low-pause collector such as ZGC (`-XX:+UseZGC`, available in Java 17) would keep these pauses short, which matters for matching latency.
  *Why not implemented:* choosing and tuning a GC properly needs benchmarking and adds complexity, which is out of scope for this project.
  Switching itself is easy: one JVM flag, e.g. `applicationDefaultJvmArgs = ['-XX:+UseZGC']` in `build.gradle`.


## 3. Build and run

Requirements: JDK 17+. 
```bash
# build
./gradlew build

# run (option A: helper script)
./run_orderbook_simulator.sh

# run (option B: Gradle)
./gradlew run --console=plain
```

In IntelliJ: open the folder as a Gradle project and run `home.assignment.nurs.Main`.

### Commands (case-insensitive)
```
<participant-name> BUY|SELL LIMIT <quantity> <price>
<participant-name> BUY|SELL MARKET <quantity>
<participant-name> CANCEL <orderId>
<participant-name> AMEND_P <orderId> <newPrice>
<participant-name> AMEND_Q <orderId> <newQuantity>
BOOK      print the order book
EXIT      quit
```

### Example: one buy order crosses with two ask levels
```
nursultan SELL LIMIT 300 10.2
jc   SELL LIMIT 200 10.1
nurs BUY  LIMIT 400 10.2
```
Output for the last command (shortened):
```
===============Order Book Simulator Rules ============
Supported command: BUY,  SELL, CANCEL, AMEND_P (price amend), AMEND_Q (volume amend)
Supported order types: MARKET, LIMIT

Input format for 'BUY/SELL': <participantName> <BUY/SELL> <orderType> <volume> <price>
Input format for 'CANCEL':  <participantName> CANCEL <orderId>
Input format for 'AMEND_P':  <participantName> AMEND_P <orderId> <New Price>
Input format for 'AMEND_Q':  <participantName> AMEND_Q <orderId> <New Volume>

Type commands like: Nursultan BUY LIMIT 200 10.3

if you want to see order book, type 'BOOK'
if you want to stop, type 'EXIT' keyword

NOTE: inputs are not case sensitive
NOTE: in the order book, volume is shown as remaining/requested format e.g. 200/300 = 200 still open out of 300 placed
===============Order Book Simulator Start ============
nursultan SELL LIMIT 300 10.2
[EXCHANGE] NURSULTAN PLACE SELL LIMIT 300@10.2
[NURSULTAN] <- ACK orderId-1 SELL LIMIT 300@10.2
[NURSULTAN] Open orders:
[NURSULTAN]      orderId-1 SELL 300 @ 10.2 (filled 0)
============== ORDER BOOK STATE (Below) ==============

============== ASK Orders ==============
Price | Volume | Order List (priority left to right)
10.2  300 [Order{Order-id=1, participant=NURSULTAN, SELL 300/300@10.2}]
============== Bid Orders ===================
Price | Volume | Order List (priority left to right)
BID (0 available)
===========================================

jc   SELL LIMIT 200 10.1
[EXCHANGE] JC PLACE SELL LIMIT 200@10.1
[JC] <- ACK orderId-2 SELL LIMIT 200@10.1
[JC] Open orders:
[JC]      orderId-2 SELL 200 @ 10.1 (filled 0)
============== ORDER BOOK STATE (Below) ==============

============== ASK Orders ==============
Price | Volume | Order List (priority left to right)
10.2  300 [Order{Order-id=1, participant=NURSULTAN, SELL 300/300@10.2}]
10.1  200 [Order{Order-id=2, participant=JC, SELL 200/200@10.1}]
============== Bid Orders ===================
Price | Volume | Order List (priority left to right)
BID (0 available)
===========================================

nurs BUY  LIMIT 400 10.2
[EXCHANGE] NURS PLACE BUY LIMIT 400@10.2
[NURS] <- ACK orderId-3 BUY LIMIT 400@10.2
[NURS] Open orders:
[NURS]      orderId-3 BUY 400 @ 10.2 (filled 0)
TRADE tradeId-1: 200@10.1  buy orderId-3 (participantId: NURS)  sell orderId-2 (participantId: JC)
[NURS] <- PARTIAL FILL orderId-3 200 @ 10.1, remaining 200
[NURS] Open orders:
[NURS]      orderId-3 BUY 200 @ 10.2 (filled 200)
[JC] <- FULL FILL orderId-2 200 @ 10.1, remaining 0
[JC] open orders: none
TRADE tradeId-2: 200@10.2  buy orderId-3 (participantId: NURS)  sell orderId-1 (participantId: NURSULTAN)
[NURS] <- FULL FILL orderId-3 200 @ 10.2, remaining 0
[NURS] open orders: none
[NURSULTAN] <- PARTIAL FILL orderId-1 200 @ 10.2, remaining 100
[NURSULTAN] Open orders:
[NURSULTAN]      orderId-1 SELL 100 @ 10.2 (filled 200)
============== ORDER BOOK STATE (Below) ==============

============== ASK Orders ==============
Price | Volume | Order List (priority left to right)
10.2  100 [Order{Order-id=1, participant=NURSULTAN, SELL 100/300@10.2}]
============== Bid Orders ===================
Price | Volume | Order List (priority left to right)
BID (0 available)
===========================================
```