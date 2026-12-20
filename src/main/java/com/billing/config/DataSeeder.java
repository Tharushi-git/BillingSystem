package com.billing.config;

import com.billing.model.Company;
import com.billing.model.Product;
import com.billing.repository.ProductRepository;
import com.billing.service.CompanyService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * On the first start after this update it creates the company and adds a ready-made grocery
 * catalogue. Items that already exist (matched by name) keep their price and stock and only
 * receive a category and emoji. It runs once, so items you later delete are not brought back.
 */
@Component
@ConditionalOnExpression("'${billing.site:all}' != 'customer'")   // the customer website never writes sample data
public class DataSeeder implements CommandLineRunner {

    private record Sample(String name, String category, String icon, String price, int stock) { }

    private static final List<Sample> SAMPLES = List.of(
            new Sample("Rice 1kg", "Rice & Grains", "🍚", "250.00", 50),
            new Sample("Samba Rice 1kg", "Rice & Grains", "🍚", "290.00", 40),
            new Sample("Wheat Flour 1kg", "Rice & Grains", "🌾", "230.00", 40),

            new Sample("Sugar 1kg", "Pantry", "🍬", "260.00", 40),
            new Sample("Salt 400g", "Pantry", "🧂", "90.00", 60),
            new Sample("Coconut Oil 1L", "Pantry", "🛢️", "780.00", 25),
            new Sample("Dhal 500g", "Pantry", "🥣", "320.00", 40),
            new Sample("Tea 200g", "Pantry", "🍵", "650.00", 30),

            new Sample("Milk 1L", "Dairy & Eggs", "🥛", "180.00", 30),
            new Sample("Eggs (10)", "Dairy & Eggs", "🥚", "360.00", 40),
            new Sample("Cheese 200g", "Dairy & Eggs", "🧀", "650.00", 15),
            new Sample("Ice Cream Cup", "Dairy & Eggs", "🍦", "150.00", 30),

            new Sample("Bread", "Bakery", "🍞", "120.00", 20),
            new Sample("Cake Slice", "Bakery", "🍰", "200.00", 15),

            new Sample("Banana 1kg", "Fruits", "🍌", "300.00", 30),
            new Sample("Apple 1kg", "Fruits", "🍎", "900.00", 25),
            new Sample("Orange 1kg", "Fruits", "🍊", "700.00", 25),
            new Sample("Pineapple", "Fruits", "🍍", "250.00", 15),

            new Sample("Tomato 1kg", "Vegetables", "🍅", "400.00", 40),
            new Sample("Carrot 1kg", "Vegetables", "🥕", "450.00", 30),
            new Sample("Potato 1kg", "Vegetables", "🥔", "380.00", 50),
            new Sample("Big Onion 1kg", "Vegetables", "🧅", "330.00", 50),
            new Sample("Green Chilli 100g", "Vegetables", "🌶️", "120.00", 30),
            new Sample("Coconut", "Vegetables", "🥥", "110.00", 40),

            new Sample("Chicken 1kg", "Meat & Fish", "🍗", "1350.00", 20),
            new Sample("Fish 1kg", "Meat & Fish", "🐟", "1200.00", 15),

            new Sample("Drinking Water 1L", "Beverages", "💧", "100.00", 80),
            new Sample("Orange Juice 1L", "Beverages", "🧃", "450.00", 25),
            new Sample("Soft Drink 1.5L", "Beverages", "🥤", "380.00", 40),

            new Sample("Biscuits Pack", "Snacks", "🍪", "150.00", 60),
            new Sample("Chocolate Bar", "Snacks", "🍫", "250.00", 40),
            new Sample("Potato Chips", "Snacks", "🍟", "220.00", 40),

            new Sample("Soap Bar", "Household", "🧼", "120.00", 50),
            new Sample("Detergent 1kg", "Household", "🧴", "550.00", 25),
            new Sample("Toothpaste", "Household", "🦷", "260.00", 30),
            new Sample("Toilet Roll", "Household", "🧻", "90.00", 60)
    );

    private final ProductRepository products;
    private final CompanyService companyService;
    private final boolean enabled;

    public DataSeeder(ProductRepository products, CompanyService companyService,
                      @Value("${billing.seed-sample-data:true}") boolean enabled) {
        this.products = products;
        this.companyService = companyService;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        Company company = companyService.get();   // creates the company on the very first start
        if (!enabled || Boolean.TRUE.equals(company.getSampleItemsAdded())) {
            return;
        }
        for (Sample sample : SAMPLES) {
            Product product = products.findFirstByNameIgnoreCase(sample.name()).orElse(null);
            if (product == null) {
                product = new Product(sample.name(), new BigDecimal(sample.price()), sample.stock());
            }
            if (product.getCategory() == null) {
                product.setCategory(sample.category());
            }
            if (product.getIcon() == null) {
                product.setIcon(sample.icon());
            }
            products.save(product);
        }
        companyService.markSampleItemsAdded();
    }
}
