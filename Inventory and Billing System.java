package palani;

import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.*;

public class project {
    private static final Scanner scanner = new Scanner(System.in);
    private static final Map<Integer, Product> products = new HashMap<>();
    private static final Map<Integer, Customer> customers = new HashMap<>();
    private static int nextProductId = 1;
    private static int nextCustomerId = 1;
    private static final DecimalFormat df = new DecimalFormat("0.00");

    public static void main(String[] args) {
        
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> addProduct();
                case "2" -> addCustomer();
                case "3" -> makePurchase();
                case "4" -> makeSale();
                case "5" -> displayProducts();
                case "6" -> {
                    System.out.println("Exiting. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option. Please enter 1-6.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== Inventory & Billing System ===");
        System.out.println("1. Add Product");
        System.out.println("2. Add Customer");
        System.out.println("3. Make a Purchase");
        System.out.println("4. Make a Sale");
        System.out.println("5. Display Products");
        System.out.println("6. Exit");
        System.out.print("Choose an option: ");
    }

    private static void addProduct() {
        System.out.println("\n-- Add Product --");
        System.out.print("Product name: ");
        String name = readNonEmptyString();
        System.out.print("Unit price (₹): ");
        double price = readPositiveDouble();
        System.out.print("Initial quantity (integer): ");
        int qty = readNonNegativeInt();
        System.out.println("Select tax category:");
        for (ProductTaxCategory cat : ProductTaxCategory.values()) {
            System.out.println((cat.ordinal()+1) + ". " + cat + " (" + cat.getTaxPercent() + "% )");
        }
        int catChoice;
        while (true) {
            System.out.print("Choice: ");
            catChoice = readInt();
            if (catChoice >= 1 && catChoice <= ProductTaxCategory.values().length) break;
            System.out.println("Invalid choice. Try again.");
        }
        ProductTaxCategory category = ProductTaxCategory.values()[catChoice-1];
        Product p = new Product(nextProductId++, name, price, qty, category);
        products.put(p.getId(), p);
        System.out.println("Product added: " + p);
    }

    private static void addCustomer() {
        System.out.println("\n-- Add Customer --");
        System.out.print("Customer name: ");
        String name = readNonEmptyString();
        System.out.print("Is premium customer? (y/n): ");
        boolean isPremium = readYesNo();
        Customer c;
        if (isPremium) {
            c = new PremiumCustomer(nextCustomerId++, name);
        } else {
            c = new Customer(nextCustomerId++, name);
        }
        customers.put(c.getId(), c);
        System.out.println("Customer added: " + c);
    }

    private static void makePurchase() {
        System.out.println("\n-- Make a Purchase (stock incoming) --");
        if (products.isEmpty()) {
            System.out.println("No products found. Add products first.");
            return;
        }
        Purchase purchase = new Purchase();
        while (true) {
            displayProducts();
            System.out.print("Enter product ID to purchase (or 0 to finish): ");
            int pid = readInt();
            if (pid == 0) break;
            Product p = products.get(pid);
            if (p == null) {
                System.out.println("Invalid product ID.");
                continue;
            }
            System.out.print("Enter quantity to add: ");
            int qty = readPositiveInt();
            System.out.print("Enter unit purchase price (₹): ");
            double up = readPositiveDouble();
            purchase.addDetail(new PurchaseDetail(p, qty, up));
        }
        if (purchase.getDetails().isEmpty()) {
            System.out.println("No items in purchase. Aborting.");
            return;
        }
        purchase.processPurchase();
        System.out.println("Purchase processed. Updated stock:");
        displayProducts();
    }

    private static void makeSale() {
        System.out.println("\n-- Make a Sale --");
        if (products.isEmpty()) {
            System.out.println("No products found. Add products first.");
            return;
        }
        if (customers.isEmpty()) {
            System.out.println("No customers found. Add customers first.");
            return;
        }
        System.out.println("Select customer by ID:");
        for (Customer c : customers.values()) System.out.println(c.shortString());
        Customer customer;
        while (true) {
            System.out.print("Customer ID: ");
            int cid = readInt();
            customer = customers.get(cid);
            if (customer != null) break;
            System.out.println("Invalid customer ID.");
        }
        Sale sale = new Sale(customer);
        while (true) {
            displayProducts();
            System.out.print("Enter product ID to sell (or 0 to finish): ");
            int pid = readInt();
            if (pid == 0) break;
            Product p = products.get(pid);
            if (p == null) {
                System.out.println("Invalid product ID.");
                continue;
            }
            System.out.print("Enter quantity to sell: ");
            int qty = readPositiveInt();
            sale.addDetail(new SaleDetail(p, qty, p.getPrice()));
        }
        if (sale.getDetails().isEmpty()) {
            System.out.println("No items in sale. Aborting.");
            return;
        }
        boolean success = sale.processSale();
        if (success) {
            sale.printBill();
            System.out.println("Updated stock after sale:");
            displayProducts();
            if (customer instanceof PremiumCustomer pc) {
                System.out.println("Updated reward points for " + pc.getName() + ": " + pc.getPoints());
            }
        } else {
            System.out.println("Sale failed due to insufficient stock.");
        }
    }

    private static void displayProducts() {
        System.out.println("\nID  Name                 Price(₹)  Qty  Tax%");
        System.out.println("------------------------------------------------");
        products.values().stream()
                .sorted(Comparator.comparingInt(Product::getId))
                .forEach(p -> System.out.printf("%-3d %-20s %8s %5d  %4.1f\n",
                        p.getId(), truncate(p.getName(),20), df.format(p.getPrice()), p.getQuantity(), p.getCategory().getTaxPercent()));
    }

    // Helper input methods
    private static String readNonEmptyString() {
        while (true) {
            String s = scanner.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.print("Input cannot be empty. Try again: ");
        }
    }
    private static boolean readYesNo() {
        while (true) {
            String s = scanner.nextLine().trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.print("Please enter y or n: ");
        }
    }
    private static double readPositiveDouble() {
        while (true) {
            try {
                String s = scanner.nextLine().trim();
                double v = Double.parseDouble(s);
                if (v > 0) return v;
            } catch (Exception ignored) {}
            System.out.print("Enter a positive number: ");
        }
    }
    private static int readNonNegativeInt() {
        while (true) {
            try {
                String s = scanner.nextLine().trim();
                int v = Integer.parseInt(s);
                if (v >= 0) return v;
            } catch (Exception ignored) {}
            System.out.print("Enter a non-negative integer: ");
        }
    }
    private static int readPositiveInt() {
        while (true) {
            try {
                String s = scanner.nextLine().trim();
                int v = Integer.parseInt(s);
                if (v > 0) return v;
            } catch (Exception ignored) {}
            System.out.print("Enter a positive integer: ");
        }
    }
    private static int readInt() {
        while (true) {
            try {
                String s = scanner.nextLine().trim();
                return Integer.parseInt(s);
            } catch (Exception ignored) {
                System.out.print("Enter a valid integer: ");
            }
        }
    }
    private static String truncate(String s, int len) {
        if (s.length() <= len) return s;
        return s.substring(0, len-3) + "...";
    }

}

// ProductTaxCategory enum
enum ProductTaxCategory {
    GENERAL(18), FOOD(5), LUXURY(28), ZERO(0);
    private final double taxPercent;
    ProductTaxCategory(double taxPercent) { this.taxPercent = taxPercent; }
    public double getTaxPercent() { return taxPercent; }
}

// Product class
class Product {
    private final int id;
    private String name;
    private double price;
    private int quantity;
    private ProductTaxCategory category;

    public Product(int id, String name, double price, int quantity, ProductTaxCategory category) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.category = category;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public ProductTaxCategory getCategory() { return category; }
    public void setCategory(ProductTaxCategory category) { this.category = category; }

    public void increaseStock(int qty) { this.quantity += qty; }
    public boolean decreaseStock(int qty) {
        if (qty <= quantity) {
            quantity -= qty;
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return String.format("[%d] %s (₹%s) Qty:%d Tax:%s%%", id, name, new DecimalFormat("0.00").format(price), quantity, category.getTaxPercent());
    }
}

// Customer base class
class Customer {
    private final int id;
    private final String name;

    public Customer(int id, String name) {
        this.id = id;
        this.name = name;
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public boolean isPremium() { return false; }
    public String shortString() { return String.format("%d - %s%s", id, name, isPremium() ? " (Premium)" : ""); }
    @Override
    public String toString() { return shortString(); }
}

// PremiumCustomer extends Customer
class PremiumCustomer extends Customer {
    private int points;

    public PremiumCustomer(int id, String name) {
        super(id, name);
        this.points = 0;
    }
    @Override
    public boolean isPremium() { return true; }
    public int getPoints() { return points; }

    public void earnPoints(double amountAfterDiscountBeforeTax) {
        int earned = (int) (amountAfterDiscountBeforeTax / 100);
        this.points += earned;
    }

    public double redeemIfApplicable() {
        if (points < 200) return 0.0;
        int hundreds = points / 100; 
        double discount = hundreds * 10.0; 
        int redeemedPoints = hundreds * 100;
        points -= redeemedPoints;
        return discount;
    }

    @Override
    public String toString() {
        return String.format("%d - %s (Premium) Points:%d", getId(), getName(), points);
    }
}

// PurchaseDetail
class PurchaseDetail {
    private final Product product;
    private final int quantity;
    private final double unitPrice;

    public PurchaseDetail(Product product, int quantity, double unitPrice) {
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
}

// Purchase
class Purchase {
    private static int nextId = 1;
    private final int id;
    private final LocalDateTime date;
    private final List<PurchaseDetail> details = new ArrayList<>();

    public Purchase() {
        this.id = nextId++;
        this.date = LocalDateTime.now();
    }
    public void addDetail(PurchaseDetail d) { details.add(d); }
    public List<PurchaseDetail> getDetails() { return details; }

    public void processPurchase() {
        double total = 0;
        for (PurchaseDetail d : details) {
            d.getProduct().increaseStock(d.getQuantity());
            total += d.getQuantity() * d.getUnitPrice();
        }
        System.out.println("Purchase ID: " + id + " Date: " + date);
        System.out.printf("Total Purchase Amount: ₹%s\n", new DecimalFormat("0.00").format(total));
    }
}

// SaleDetail
class SaleDetail {
    private final Product product;
    private final int quantity;
    private final double unitPrice; 

    public SaleDetail(Product product, int quantity, double unitPrice) {
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getLineAmountBeforeTax() { return unitPrice * quantity; }
    public double getTaxAmount() { return getLineAmountBeforeTax() * product.getCategory().getTaxPercent() / 100.0; }
}

// Sale
class Sale {
    private static int nextId = 1;
    private final int id;
    private final LocalDateTime date;
    private final List<SaleDetail> details = new ArrayList<>();
    private final Customer customer;

    public Sale(Customer customer) {
        this.id = nextId++;
        this.date = LocalDateTime.now();
        this.customer = customer;
    }
    public void addDetail(SaleDetail d) { details.add(d); }
    public List<SaleDetail> getDetails() { return details; }

    // Verify stock for all items
    private boolean verifyStock() {
        for (SaleDetail d : details) {
            if (d.getQuantity() > d.getProduct().getQuantity()) {
                System.out.println("Insufficient stock for product: " + d.getProduct().getName() + ". Requested: " + d.getQuantity() + ", Available: " + d.getProduct().getQuantity());
                return false;
            }
        }
        return true;
    }

    public boolean processSale() {
        if (!verifyStock()) return false;

        double subTotalBeforeTax = 0; // after item-level discounts (none here) before tax
        for (SaleDetail d : details) subTotalBeforeTax += d.getLineAmountBeforeTax();

        double discountFromPoints = 0.0;
        PremiumCustomer pc = null;
        if (customer instanceof PremiumCustomer) {
            pc = (PremiumCustomer) customer;
            discountFromPoints = pc.redeemIfApplicable();
            if (discountFromPoints > subTotalBeforeTax) {
                discountFromPoints = subTotalBeforeTax;
            }
        }

        double amountAfterDiscountBeforeTax = subTotalBeforeTax - discountFromPoints;
        if (amountAfterDiscountBeforeTax < 0) amountAfterDiscountBeforeTax = 0;

        double totalTax = 0;
        for (SaleDetail d : details) {
            double lineAmount = d.getLineAmountBeforeTax();
            double proportion = (subTotalBeforeTax == 0) ? 0 : (lineAmount / subTotalBeforeTax);
            double lineDiscountShare = discountFromPoints * proportion; // distribute discount proportionally
            double taxable = lineAmount - lineDiscountShare;
            double tax = taxable * d.getProduct().getCategory().getTaxPercent() / 100.0;
            totalTax += tax;
        }

        double totalAmount = amountAfterDiscountBeforeTax + totalTax;

        for (SaleDetail d : details) {
            d.getProduct().decreaseStock(d.getQuantity());
        }

        if (pc != null) {
            pc.earnPoints(amountAfterDiscountBeforeTax);
        }

        return true;
    }

    public void printBill() {
        System.out.println("\n===== SALE BILL =====");
        System.out.println("Sale ID: " + id + "  Date: " + date);
        System.out.println("Customer: " + customer.getName() + (customer.isPremium() ? " (Premium)" : ""));
        System.out.println("-------------------------------------------------------------");
        System.out.printf("%-4s %-20s %6s %8s %8s\n", "No", "Product", "Qty", "Unit(₹)", "Line(₹)");
        System.out.println("-------------------------------------------------------------");
        double subTotal = 0;
        int i = 1;
        for (SaleDetail d : details) {
            double line = d.getLineAmountBeforeTax();
            subTotal += line;
            System.out.printf("%-4d %-20s %6d %8s %8s\n", i++, d.getProduct().getName(), d.getQuantity(), new DecimalFormat("0.00").format(d.getUnitPrice()), new DecimalFormat("0.00").format(line));
        }
        System.out.println("-------------------------------------------------------------");

        double discountFromPoints = 0.0;
        PremiumCustomer pc = null;
        if (customer instanceof PremiumCustomer) {
            pc = (PremiumCustomer) customer;
           
        }

        double subtotalBeforeTax = 0;
        for (SaleDetail d : details) subtotalBeforeTax += d.getLineAmountBeforeTax();

    }
}
