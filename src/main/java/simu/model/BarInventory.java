package simu.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;

/**
 * Tracks the bar's drink products, stock levels, substitutions, and restocking.
 */
public class BarInventory {
    /** All drink products available at the bar. */
    private final List<BarProduct> products;
    /** Random number source returning values in [0, 1). */
    private final DoubleSupplier random;
    /** Stock level at or below which a restock order is triggered. */
    private final int orderLimit;
    /** Units delivered per restock order, or 0 if restocking is disabled. */
    private final int orderAmount; // 0 = no restocking
    /** Time delay between placing a restock order and receiving it. */
    private final double deliveryTime;
    /** Probability (0 to 1) that a visitor accepts a substitute drink when out of stock. */
    private final double substituteChance;

    /**
     * Creates a bar inventory with the given products and restock settings.
     *
     * @param products list of available bar products
     * @param random random number source returning values in [0, 1)
     * @param orderLimit stock threshold at or below which a restock order is triggered
     * @param orderAmount units added per delivery, or 0 to disable restocking
     * @param deliveryTime time it takes for a restock order to arrive
     * @param substituteChance probability (0 to 1) that a visitor takes another drink when out of stock
     */
    public BarInventory(List<BarProduct> products, DoubleSupplier random, int orderLimit,
            int orderAmount, double deliveryTime, double substituteChance) {
        if (products == null || products.isEmpty()) {
            throw new IllegalArgumentException("The bar needs at least one product.");
        }
        int totalWeight = 0;
        List<String> names = new ArrayList<>();
        for (BarProduct product : products) {
            totalWeight += product.getDemandWeight();
            if (names.contains(product.getName())) {
                throw new IllegalArgumentException("Same product twice: " + product.getName());
            }
            names.add(product.getName());
        }
        if (totalWeight <= 0) {
            throw new IllegalArgumentException("At least one product needs a demand weight above zero.");
        }
        if (orderLimit < 0 || orderAmount < 0 || deliveryTime <= 0) {
            throw new IllegalArgumentException("Invalid restock settings.");
        }
        if (substituteChance < 0 || substituteChance > 1) {
            throw new IllegalArgumentException("Substitute chance must be between 0 and 1.");
        }
        this.products = products;
        this.random = random;
        this.orderLimit = orderLimit;
        this.orderAmount = orderAmount;
        this.deliveryTime = deliveryTime;
        this.substituteChance = substituteChance;
    }

    /**
     * Builds a bar inventory from the festival configuration.
     *
     * @param config festival configuration
     * @param random random number source returning values in [0, 1)
     * @return configured bar inventory
     */
    public static BarInventory fromConfig(FestivalConfig config, DoubleSupplier random) {
        List<BarProduct> products = new ArrayList<>();
        for (String name : config.getStringList("bar.products")) {
            products.add(new BarProduct(
                    name,
                    config.getNonNegativeInt("bar.product." + name + ".stock"),
                    config.getNonNegativeInt("bar.product." + name + ".demandWeight")));
        }
        return new BarInventory(
                products,
                random,
                config.getNonNegativeInt("bar.restock.threshold"),
                config.getNonNegativeInt("bar.restock.amount"),
                config.getPositiveDouble("bar.restock.delay"),
                config.getProbability("bar.substitution.probability"));
    }

    /**
     * Picks a drink product weighted by demand and records demand for it.
     *
     * @return chosen bar product
     */
    public BarProduct chooseProduct() {
        int totalWeight = 0;
        for (BarProduct product : products) {
            totalWeight += product.getDemandWeight();
        }

        double number = random.getAsDouble() * totalWeight;
        BarProduct chosen = null;
        for (BarProduct product : products) {
            if (product.getDemandWeight() == 0) {
                continue;
            }
            chosen = product;
            number -= product.getDemandWeight();
            if (number < 0) {
                break;
            }
        }

        chosen.addDemand();
        return chosen;
    }

    /**
     * Serves the requested drink, or a substitute if it is out of stock and the visitor accepts one.
     *
     * @param wanted the drink the visitor originally wanted
     * @param now current simulation time
     * @return the product that was sold, or null if nothing was sold
     */
    public BarProduct serve(BarProduct wanted, double now) {
        if (wanted.getStock() > 0) {
            wanted.sellOne(now);
            return wanted;
        }

        wanted.addUnmet();

        if (random.getAsDouble() < substituteChance) {
            BarProduct other = chooseOther(wanted);
            if (other != null) {
                other.sellOne(now);
                other.addSubstituteSale();
                return other;
            }
        }

        wanted.addLost();
        return null;
    }

    /**
     * Picks an in-stock substitute product different from the wanted product, weighted by demand.
     *
     * @param wanted the unavailable product the visitor originally wanted
     * @return an in-stock substitute product, or null if everything else is out of stock
     */
    private BarProduct chooseOther(BarProduct wanted) {
        int totalWeight = 0;
        for (BarProduct product : products) {
            if (product != wanted && product.getStock() > 0) {
                totalWeight += product.getDemandWeight();
            }
        }

        if (totalWeight == 0) {
            for (BarProduct product : products) {
                if (product != wanted && product.getStock() > 0) {
                    return product;
                }
            }
            return null;
        }

        double number = random.getAsDouble() * totalWeight;
        BarProduct chosen = null;
        for (BarProduct product : products) {
            if (product == wanted || product.getStock() == 0 || product.getDemandWeight() == 0) {
                continue;
            }
            chosen = product;
            number -= product.getDemandWeight();
            if (number < 0) {
                break;
            }
        }
        return chosen;
    }

    /**
     * Checks whether a restock order should be placed for the given product.
     *
     * @param product product to check
     * @return true if restocking is enabled, no order is pending, and stock is at or below the threshold
     */
    public boolean needsOrder(BarProduct product) {
        return orderAmount > 0 && !product.isOrderPending() && product.getStock() <= orderLimit;
    }

    /**
     * Marks a restock order as pending for the given product.
     *
     * @param product product being ordered
     */
    public void makeOrder(BarProduct product) {
        product.setOrderPending(true);
    }

    /**
     * Delivers a restock order and adds the configured order amount to the product's stock.
     *
     * @param product product being delivered
     * @param now current simulation time
     */
    public void deliver(BarProduct product, double now) {
        product.addStock(orderAmount, now);
    }

    /**
     * Returns how many units are delivered per restock order.
     *
     * @return restock order amount
     */
    public int getOrderAmount() {
        return orderAmount;
    }

    /**
     * Returns how long a restock delivery takes to arrive.
     *
     * @return delivery delay time
     */
    public double getDeliveryTime() {
        return deliveryTime;
    }

    /**
     * Returns all products tracked by the bar.
     *
     * @return list of bar products
     */
    public List<BarProduct> getProducts() {
        return products;
    }

    /**
     * Returns the total drink demand across all products.
     *
     * @return total demand
     */
    public int getTotalDemand() {
        int total = 0;
        for (BarProduct product : products) {
            total += product.getDemand();
        }
        return total;
    }

    /**
     * Returns the total number of drinks sold across all products.
     *
     * @return total sold count
     */
    public int getTotalSold() {
        int total = 0;
        for (BarProduct product : products) {
            total += product.getSold();
        }
        return total;
    }

    /**
     * Returns the total number of lost drink sales across all products.
     *
     * @return total lost sales count
     */
    public int getTotalLost() {
        int total = 0;
        for (BarProduct product : products) {
            total += product.getLost();
        }
        return total;
    }

    /**
     * Builds snapshot info objects for every bar product at the given time.
     *
     * @param now current simulation time
     * @return list of product snapshots
     */
    public List<SimulationSnapshot.ProductInfo> getInfo(double now) {
        List<SimulationSnapshot.ProductInfo> info = new ArrayList<>();
        for (BarProduct product : products) {
            info.add(new SimulationSnapshot.ProductInfo(product.getName(), product.getStock(),
                    product.getStartStock(), product.getDemand(), product.getSold(), product.getUnmet(),
                    product.getLost(), product.getSubstituteSales(), product.getOutOfStockTime(now),
                    product.getFirstStockout(), product.getDeliveries(), product.isOrderPending()));
        }
        return info;
    }

    /**
     * Builds a short multi-line summary of bar totals, fill rate, and most wanted drink.
     *
     * @return formatted bar summary text
     */
    public String summary() {
        int demand = 0, sold = 0, unmet = 0, lost = 0, substituted = 0, left = 0, deliveries = 0;
        BarProduct mostWanted = null;
        for (BarProduct product : products) {
            demand += product.getDemand();
            sold += product.getSold();
            unmet += product.getUnmet();
            lost += product.getLost();
            substituted += product.getSubstituteSales();
            left += product.getStock();
            deliveries += product.getDeliveries();
            if (mostWanted == null || product.getDemand() > mostWanted.getDemand()) {
                mostWanted = product;
            }
        }

        StringBuilder text = new StringBuilder();
        text.append("Total: demand " + demand + ", sold " + sold + ", unmet " + unmet + ", lost " + lost
                + ", subst " + substituted + ", left " + left + ", deliveries " + deliveries + "\n");

        int served = sold + lost;
        if (served > 0) {
            text.append(String.format(Locale.ROOT, "Fill rate: %.1f %% of served visitors got a drink\n",
                    100.0 * sold / served));
        }
        if (demand > 0) {
            text.append(String.format(Locale.ROOT, "Most wanted: %s (%.1f %% of demand)\n",
                    mostWanted.getName(), 100.0 * mostWanted.getDemand() / demand));
        }
        text.append("Waiting for a drink: " + (demand - served) + "\n");
        return text.toString();
    }

    /**
     * Builds a full table report of bar inventory, demand, stockouts, and deliveries.
     *
     * @param now simulation end time
     * @return formatted bar report
     */
    public String report(double now) {
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "Bar inventory and demand (%.0f min)\n", now));
        text.append(String.format("%-10s %6s %5s %5s %5s %5s %6s %8s %9s %5s\n",
                "Product", "Demand", "Sold", "Unmet", "Lost", "Subst", "Left", "OOS min", "First out", "Deliv"));

        for (BarProduct product : products) {
            String stock = String.valueOf(product.getStock());
            if (product.isOrderPending()) {
                stock += "*";
            }
            String firstOut = "-";
            if (product.getFirstStockout() >= 0) {
                firstOut = String.format(Locale.ROOT, "%.0f", product.getFirstStockout());
            }

            text.append(String.format(Locale.ROOT, "%-10s %6d %5d %5d %5d %5d %6s %8.1f %9s %5d\n",
                    product.getName(), product.getDemand(), product.getSold(), product.getUnmet(),
                    product.getLost(), product.getSubstituteSales(), stock,
                    product.getOutOfStockTime(now), firstOut, product.getDeliveries()));
        }

        text.append(summary());
        text.append("Unmet = wanted product out of stock, Lost = left without a drink,\n");
        text.append("Subst = sold to someone who wanted another drink, Left = stock left\n");
        text.append("(* = restock order on its way), OOS min = minutes out of stock,\n");
        text.append("First out = time of the first stockout, Deliv = restock deliveries\n");
        return text.toString();
    }
}
