package simu.model;

/**
 * Represents a drink product sold at the bar along with its stock and sales statistics.
 */
public class BarProduct {
    /** Product name. */
    private final String name;
    /** Initial stock count at simulation start. */
    private final int startStock;
    /** Relative demand weight used when visitors pick a drink. */
    private final int demandWeight;

    /** Current units available in stock. */
    private int stock;
    /** Total times visitors requested this product. */
    private int demand;
    /** Total units sold (including substitute sales). */
    private int sold;
    /** Units sold as a substitute when another drink was out of stock. */
    private int substituteSales;
    /** Times requested while out of stock. */
    private int unmet;
    /** Visitors who left without a drink after this product was out of stock. */
    private int lost;
    /** Number of completed restock deliveries. */
    private int deliveries;
    /** True while a restock delivery is on the way. */
    private boolean orderPending;

    /** Simulation time when the current stockout started, or -1 if in stock. */
    private double outOfStockSince = -1; // -1 = in stock
    /** Accumulated time spent out of stock from past stockouts. */
    private double outOfStockTime;
    /** Simulation time of the first stockout, or -1 if it has not run out. */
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

    /**
     * Increments the demand counter for this product by one.
     */
    void addDemand() {
        demand++;
    }

    /**
     * Sells one unit of this product and starts tracking stockout time if stock reaches zero.
     *
     * @param now current simulation time
     */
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

    /**
     * Increments the substitute sales counter by one.
     */
    void addSubstituteSale() {
        substituteSales++;
    }

    /**
     * Increments the unmet demand counter by one.
     */
    void addUnmet() {
        unmet++;
    }

    /**
     * Increments the lost sales counter by one.
     */
    void addLost() {
        lost++;
    }

    /**
     * Sets whether a restock order is currently pending for this product.
     *
     * @param pending true if an order is on the way
     */
    void setOrderPending(boolean pending) {
        orderPending = pending;
    }

    /**
     * Adds delivered stock, clears the pending order flag, and closes any active stockout period.
     *
     * @param amount number of units delivered
     * @param now current simulation time
     */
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
