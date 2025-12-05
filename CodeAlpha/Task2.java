
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;

public class Task2 {

    private static final Scanner SC = new Scanner(System.in);

    public static void main(String[] args) {
        Market market = new Market();
        market.addStock(new Stock("AAPL", "Apple Inc.", 190.00));
        market.addStock(new Stock("GOOGL", "Alphabet Inc.", 135.00));
        market.addStock(new Stock("AMZN", "Amazon.com, Inc.", 145.00));
        market.addStock(new Stock("MSFT", "Microsoft Corp.", 370.00));
        market.addStock(new Stock("TSLA", "Tesla, Inc.", 240.00));

        Portfolio portfolio = new Portfolio(10_000.00);
        portfolio.snapshot("Initial");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            switch (choice) {
                case 1 -> market.display();
                case 2 -> {
                    market.updatePrices();
                    System.out.println("Market prices updated.");
                }
                case 3 -> doBuy(market, portfolio);
                case 4 -> doSell(market, portfolio);
                case 5 -> displayPortfolio(market, portfolio);
                case 6 -> displayTransactions(portfolio);
                case 7 -> displayPerformance(portfolio);
                case 0 -> {
                    System.out.println("Exiting. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option. Try again.");
            }
            System.out.println();
        }
    }

    private static void printMenu() {
        System.out.println("==== Stock Trading Platform ====");
        System.out.println("1. Show market data");
        System.out.println("2. Update market prices");
        System.out.println("3. Buy stock");
        System.out.println("4. Sell stock");
        System.out.println("5. View portfolio");
        System.out.println("6. View transaction history");
        System.out.println("7. View performance snapshots");
        System.out.println("0. Exit");
    }

    private static void doBuy(Market market, Portfolio portfolio) {
        market.display();
        System.out.print("Enter symbol to BUY: ");
        String sym = readLine().toUpperCase().trim();
        Stock stock = market.getStock(sym);
        if (stock == null) {
            System.out.println("Unknown symbol.");
            return;
        }
        int qty = readBoundedInt("Quantity to buy: ", 1, 1_000_000);
        double price = stock.getPrice();
        boolean ok = portfolio.buy(stock.getSymbol(), qty, price);
        if (ok) {
            System.out.printf("Bought %d %s @ %.2f (cost=%.2f)\n", qty, sym, price, qty * price);
            portfolio.snapshot("BUY " + sym + " x" + qty);
        } else {
            System.out.println("Insufficient cash.");
        }
    }

    private static void doSell(Market market, Portfolio portfolio) {
        displayPortfolio(market, portfolio);
        System.out.print("Enter symbol to SELL: ");
        String sym = readLine().toUpperCase().trim();
        Stock stock = market.getStock(sym);
        if (stock == null) {
            System.out.println("Unknown symbol.");
            return;
        }
        int maxQty = portfolio.getQuantity(sym);
        if (maxQty <= 0) {
            System.out.println("You don't own this stock.");
            return;
        }
        int qty = readBoundedInt("Quantity to sell (max " + maxQty + "): ", 1, maxQty);
        double price = stock.getPrice();
        portfolio.sell(stock.getSymbol(), qty, price);
        System.out.printf("Sold %d %s @ %.2f (proceeds=%.2f)\n", qty, sym, price, qty * price);
        portfolio.snapshot("SELL " + sym + " x" + qty);
    }

    private static void displayPortfolio(Market market, Portfolio p) {
        System.out.println("==== Portfolio ====");
        System.out.printf("Cash: %.2f\n", p.getCash());
        if (p.getHoldings().isEmpty()) {
            System.out.println("No holdings.");
        } else {
            double holdingsVal = 0.0;
            for (Map.Entry<String, Integer> e : p.getHoldings().entrySet()) {
                String sym = e.getKey();
                int qty = e.getValue();
                Stock s = market.getStock(sym);
                double price = s != null ? s.getPrice() : 0.0;
                double val = qty * price;
                holdingsVal += val;
                System.out.printf("- %s: qty=%d, price=%.2f, value=%.2f\n", sym, qty, price, val);
            }
            System.out.printf("Holdings value: %.2f\n", holdingsVal);
            System.out.printf("Total value: %.2f\n", holdingsVal + p.getCash());
        }
    }

    private static void displayTransactions(Portfolio p) {
        System.out.println("==== Transactions ====");
        if (p.getTransactions().isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : p.getTransactions()) {
            System.out.println(t);
        }
    }

    private static void displayPerformance(Portfolio p) {
        System.out.println("==== Performance Snapshots ====");
        if (p.getSnapshots().isEmpty()) {
            System.out.println("No snapshots.");
            return;
        }
        for (Snapshot s : p.getSnapshots()) {
            System.out.printf("%s | label=%s | total=%.2f | cash=%.2f | holdings=%.2f\n",
                    s.timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    s.label, s.totalValue, s.cash, s.holdingsValue);
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SC.nextLine();
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    private static int readBoundedInt(String prompt, int min, int max) {
        while (true) {
            int v = readInt(prompt);
            if (v < min || v > max) {
                System.out.println("Enter a value between " + min + " and " + max + ".");
                continue;
            }
            return v;
        }
    }

    private static String readLine() {
        return SC.nextLine();
    }
}

class Stock {
    private final String symbol;
    private final String name;
    private double price;

    Stock(String symbol, String name, double price) {
        this.symbol = symbol.toUpperCase();
        this.name = name;
        this.price = price;
    }

    String getSymbol() { return symbol; }
    String getName() { return name; }
    double getPrice() { return price; }
    void setPrice(double price) { this.price = Math.max(0.01, price); }
}

class Market {
    private final Map<String, Stock> stocks = new HashMap<>();
    private final Random rnd = new Random();

    void addStock(Stock s) { stocks.put(s.getSymbol(), s); }
    Stock getStock(String symbol) { return stocks.get(symbol.toUpperCase()); }

    void display() {
        System.out.println("==== Market ====");
        if (stocks.isEmpty()) {
            System.out.println("No stocks available.");
            return;
        }
        for (Stock s : stocks.values()) {
            System.out.printf("%s (%s): %.2f\n", s.getSymbol(), s.getName(), s.getPrice());
        }
    }

    void updatePrices() {
        for (Stock s : stocks.values()) {
            double p = s.getPrice();
            // Random walk: +/- up to 2%
            double changePct = (rnd.nextDouble() * 4.0 - 2.0) / 100.0;
            s.setPrice(p * (1.0 + changePct));
        }
    }
}

class Portfolio {
    private double cash;
    private final Map<String, Integer> holdings = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Snapshot> snapshots = new ArrayList<>();

    Portfolio(double initialCash) { this.cash = initialCash; }

    double getCash() { return cash; }
    Map<String, Integer> getHoldings() { return holdings; }
    List<Transaction> getTransactions() { return transactions; }
    List<Snapshot> getSnapshots() { return snapshots; }

    int getQuantity(String symbol) { return holdings.getOrDefault(symbol.toUpperCase(), 0); }

    boolean buy(String symbol, int quantity, double price) {
        double cost = quantity * price;
        if (cost > cash) return false;
        cash -= cost;
        holdings.put(symbol.toUpperCase(), getQuantity(symbol) + quantity);
        transactions.add(Transaction.buy(symbol, quantity, price));
        return true;
    }

    void sell(String symbol, int quantity, double price) {
        symbol = symbol.toUpperCase();
        int current = getQuantity(symbol);
        if (quantity > current) throw new IllegalArgumentException("Not enough shares");
        cash += quantity * price;
        int left = current - quantity;
        if (left == 0) holdings.remove(symbol);
        else holdings.put(symbol, left);
        transactions.add(Transaction.sell(symbol, quantity, price));
    }

    void snapshot(String label) {
        double holdingsVal = 0.0;
        Map<String, Double> lastPrice = new HashMap<>();
        for (Transaction t : transactions) lastPrice.put(t.symbol, t.price);
        for (Map.Entry<String, Integer> e : holdings.entrySet()) {
            double p = lastPrice.getOrDefault(e.getKey(), 0.0);
            holdingsVal += e.getValue() * p;
        }
        snapshots.add(new Snapshot(label, cash, holdingsVal));
    }
}

class Transaction {
    enum Type { BUY, SELL }
    final Type type;
    final String symbol;
    final int quantity;
    final double price;
    final LocalDateTime time;

    private Transaction(Type type, String symbol, int quantity, double price) {
        this.type = type;
        this.symbol = symbol.toUpperCase();
        this.quantity = quantity;
        this.price = price;
        this.time = LocalDateTime.now();
    }

    static Transaction buy(String symbol, int quantity, double price) {
        return new Transaction(Type.BUY, symbol, quantity, price);
    }

    static Transaction sell(String symbol, int quantity, double price) {
        return new Transaction(Type.SELL, symbol, quantity, price);
    }

    @Override public String toString() {
        return String.format("%s | %s x%d @ %.2f", time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), symbol, quantity, price) +
                " | " + type;
    }
}

class Snapshot {
    final LocalDateTime timestamp = LocalDateTime.now();
    final String label;
    final double cash;
    final double holdingsValue;
    final double totalValue;

    Snapshot(String label, double cash, double holdingsValue) {
        this.label = label;
        this.cash = cash;
        this.holdingsValue = holdingsValue;
        this.totalValue = cash + holdingsValue;
    }
}
