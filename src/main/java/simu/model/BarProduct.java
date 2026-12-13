package simu.model;

/**
 * Represents a drink product sold at the bar along with its stock and sales statistics.
 */
public class BarProduct {
    private final String name;
    private final int startStock;
    private final int demandWeight;

    private int stock;
    private int demand;
    private int sold;
    private int substituteSales;
    private int unmet;
    private int lost;
    private int deliveries;
    private boolean orderPending;

    private double outOfStockSince = -1; // -1 = in stock
    private double outOfStockTime;
    private double firstStockout = -1; // -1 = has not run out

    /**
     * Creates a new bar product.
     *
     * @param name product name
     * @param startStock initial stock count
     * @param demandWeight relative weight for how often visitors choose this product
     */
    public BarProduct(String name, int startStock, int demandWeight) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (startStock < 0 || demandWeight < 0) {
            throw new IllegalArgumentException("Stock and demand weight of " + name + " cannot be negative.");
        }
        this.name = name;
        this.startStock = startStock;
        this.demandWeight = demandWeight;
        this.stock = startStock;

        if (startStock == 0) {
            outOfStockSince = 0;
            firstStockout = 0;
        }
    }

    /**
     * Returns the product name.
     *
     * @return product name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the starting stock at the beginning of the simulation.
     *
     * @return initial stock count
     */
    public int getStartStock() {
        return startStock;
    }

    /**
     * Returns the relative demand weight of this product.
     *
     * @return demand weight
     */
    public int getDemandWeight() {
        return demandWeight;
    }

    /**
     * Returns the current stock level.
     *
     * @return current units in stock
     */
    public int getStock() {
        return stock;
    }

    /**
     * Returns how many visitors wanted this product.
     *
     * @return total demand count
     */
    public int getDemand() {
        return demand;
    }

    /**
     * Returns how many units of this product were sold.
     *
     * @return total sold count
     */
    public int getSold() {
        return sold;
    }

    /**
     * Returns how many times this product was sold as a substitute for another drink.
     *
     * @return substitute sales count
     */
    public int getSubstituteSales() {
        return substituteSales;
    }

    /**
     * Returns how many times a visitor wanted this product while it was out of stock.
     *
     * @return unmet demand count
     */
    public int getUnmet() {
        return unmet;
    }

    /**
     * Returns how many visitors left without a drink after this product was out of stock.
     *
     * @return lost sales count
     */
    public int getLost() {
        return lost;
    }

    /**
     * Returns how many restock deliveries this product has received.
     *
     * @return delivery count
     */
    public int getDeliveries() {
        return deliveries;
    }

    /**
     * Checks whether a restock order is currently on the way for this product.
     *
     * @return true if an order is pending
     */
    public boolean isOrderPending() {
        return orderPending;
    }

    /**
     * Returns the simulation time when this product first ran out of stock, or -1 if it never ran out.
     *
     * @return first stockout time, or -1
     */
    public double getFirstStockout() {
        return firstStockout;
    }

    /**
     * Returns the total time this product has spent out of stock up to the given time.
     *
     * @param now current simulation time
     * @return total out-of-stock time
     */
    public double getOutOfStockTime(double now) {
        if (outOfStockSince >= 0) {
            return outOfStockTime + (now - outOfStockSince);
        }
        return outOfStockTime;
    }

    void addDemand() {
        demand++;
    }

    void sellOne(double now) {
        if (stock == 0) {
            throw new IllegalStateException(name + " is out of stock.");
        }
        stock--;
        sold++;
        if (stock == 0) {
            outOfStockSince = now;
            if (firstStockout < 0) {
                firstStockout = now;
            }
        }
    }

    void addSubstituteSale() {
        substituteSales++;
    }

    void addUnmet() {
        unmet++;
    }

    void addLost() {
        lost++;
    }

    void setOrderPending(boolean pending) {
        orderPending = pending;
    }

    void addStock(int amount, double now) {
        orderPending = false;
        stock += amount;
        deliveries++;
        if (outOfStockSince >= 0 && stock > 0) {
            outOfStockTime += now - outOfStockSince;
            outOfStockSince = -1;
        }
    }
}
