package lk.acpt.pos.sukiri_pos.seed;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.config.AppProperties;
import lk.acpt.pos.sukiri_pos.entity.Category;
import lk.acpt.pos.sukiri_pos.entity.DiningTable;
import lk.acpt.pos.sukiri_pos.entity.Ingredient;
import lk.acpt.pos.sukiri_pos.entity.Item;
import lk.acpt.pos.sukiri_pos.entity.Setting;
import lk.acpt.pos.sukiri_pos.entity.StockMovement;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lk.acpt.pos.sukiri_pos.entity.enums.Unit;
import lk.acpt.pos.sukiri_pos.repository.CategoryRepository;
import lk.acpt.pos.sukiri_pos.repository.DiningTableRepository;
import lk.acpt.pos.sukiri_pos.repository.IngredientRepository;
import lk.acpt.pos.sukiri_pos.repository.ItemRepository;
import lk.acpt.pos.sukiri_pos.repository.SettingRepository;
import lk.acpt.pos.sukiri_pos.repository.StockMovementRepository;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Creates the default admin and settings when the database is empty (spec §3, §4.11), plus
 * development sample data (spec §10) when app.seed.sample-data=true. Each part only runs when
 * its table is empty, so restarting never duplicates data.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    public static final String SAMPLE_CASHIER_PASSWORD = "cashier123";

    private final UserRepository userRepository;
    private final SettingRepository settingRepository;
    private final CategoryRepository categoryRepository;
    private final ItemRepository itemRepository;
    private final DiningTableRepository tableRepository;
    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository movementRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(String... args) {
        boolean sample = appProperties.getSeed().isSampleData();
        seedUsers(sample);
        seedSettings(sample);
        if (sample) {
            seedMenu();
            seedTables();
            seedIngredients();
        }
    }

    private void seedUsers(boolean sample) {
        if (userRepository.count() > 0) {
            return;
        }
        createUser("admin", "Administrator", Role.ADMIN, DEFAULT_ADMIN_PASSWORD, true);
        log.warn("Created default admin user 'admin' with password '{}'. It must be changed on first login.",
                DEFAULT_ADMIN_PASSWORD);
        if (sample) {
            createUser("cashier1", "Sample Cashier", Role.CASHIER, SAMPLE_CASHIER_PASSWORD, false);
            log.info("Created sample cashier 'cashier1' / '{}'", SAMPLE_CASHIER_PASSWORD);
        }
    }

    private void createUser(String username, String fullName, Role role, String password, boolean mustChange) {
        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setActive(true);
        user.setMustChangePassword(mustChange);
        userRepository.save(user);
    }

    private void seedSettings(boolean sample) {
        if (settingRepository.count() > 0) {
            return;
        }
        Setting s = new Setting();
        s.setHotelName("Sukiri Hotel");
        s.setTaxName("VAT");
        s.setBillFooter("Thank you! Come again.");
        if (sample) {
            s.setAddress("No. 12, Main Street, Galle");
            s.setPhone("091 222 3344");
            s.setTaxRate(new BigDecimal("18.00"));
            s.setServiceChargeRate(new BigDecimal("10.00"));
            s.setDefaultDeliveryFee(new BigDecimal("250.00"));
        } else {
            s.setTaxRate(new BigDecimal("0.00"));
            s.setServiceChargeRate(new BigDecimal("0.00"));
            s.setDefaultDeliveryFee(new BigDecimal("0.00"));
        }
        settingRepository.save(s);
    }

    private void seedMenu() {
        if (categoryRepository.count() > 0) {
            return;
        }
        Map<String, Category> categories = new HashMap<>();
        List<String> names = List.of("Kottu", "Fried Rice", "Noodles", "Rice & Curry", "Short Eats", "Beverages",
                "Desserts");
        for (int i = 0; i < names.size(); i++) {
            Category c = new Category();
            c.setName(names.get(i));
            c.setDisplayOrder(i + 1);
            c.setActive(true);
            categories.put(names.get(i), categoryRepository.save(c));
        }
        // code, name, category, price, cost (spec §10; prices are examples only)
        Object[][] items = {
                { "KT-VEG", "Vegetable Kottu", "Kottu", "650.00", "300.00" },
                { "KT-EGG", "Egg Kottu", "Kottu", "750.00", "360.00" },
                { "KT-CHK", "Chicken Kottu", "Kottu", "950.00", "480.00" },
                { "KT-CHS", "Cheese Kottu", "Kottu", "1200.00", "620.00" },
                { "FR-EGG", "Egg Fried Rice", "Fried Rice", "800.00", "380.00" },
                { "FR-CHK", "Chicken Fried Rice", "Fried Rice", "1000.00", "500.00" },
                { "FR-MIX", "Mixed Fried Rice", "Fried Rice", "1350.00", "700.00" },
                { "ND-CHK", "Chicken Noodles", "Noodles", "900.00", "450.00" },
                { "RC-CHK", "Chicken Rice & Curry", "Rice & Curry", "550.00", "260.00" },
                { "SE-RTI", "Egg Roti", "Short Eats", "150.00", "60.00" },
                { "BV-LIM", "Lime Juice", "Beverages", "250.00", "80.00" },
                { "BV-TEA", "Plain Tea", "Beverages", "100.00", "30.00" },
                { "DS-WTL", "Watalappan", "Desserts", "300.00", "120.00" },
        };
        for (Object[] row : items) {
            Item item = new Item();
            item.setCode((String) row[0]);
            item.setName((String) row[1]);
            item.setCategory(categories.get((String) row[2]));
            item.setSellingPrice(new BigDecimal((String) row[3]));
            item.setCostPrice(new BigDecimal((String) row[4]));
            item.setAvailable(true);
            item.setActive(true);
            itemRepository.save(item);
        }
        log.info("Seeded {} categories and {} sample menu items", names.size(), items.length);
    }

    private void seedIngredients() {
        if (ingredientRepository.count() > 0) {
            return;
        }
        User admin = userRepository.findByUsername("admin").orElse(null);
        if (admin == null) {
            return;
        }
        // name, unit, current qty, reorder level, unit cost, supplier (spec §10). Chicken is LOW
        // as in acceptance scenario 8, Cheese is LOW and Limes are OUT so the report has data.
        Object[][] rows = {
                { "Godamba roti", Unit.PCS, "120", "50", "35.00", "Galle Roti Centre" },
                { "Chicken", Unit.KG, "2", "5", "1450.00", "Crysbro Galle" },
                { "Eggs", Unit.PCS, "150", "60", "52.00", "Local farm" },
                { "Basmati rice", Unit.KG, "25", "10", "780.00", "Lanka Wholesale" },
                { "Cheese", Unit.KG, "1.5", "2", "3200.00", "Lanka Wholesale" },
                { "Vegetable oil", Unit.L, "12", "5", "980.00", "Lanka Wholesale" },
                { "Leeks", Unit.KG, "4", "3", "420.00", "Galle Market" },
                { "Carrots", Unit.KG, "6", "3", "380.00", "Galle Market" },
                { "Limes", Unit.PCS, "0", "40", "15.00", "Galle Market" },
                { "Sugar", Unit.KG, "15", "5", "290.00", "Lanka Wholesale" },
        };
        for (Object[] row : rows) {
            Ingredient ingredient = new Ingredient();
            ingredient.setName((String) row[0]);
            ingredient.setUnit((Unit) row[1]);
            BigDecimal qty = new BigDecimal((String) row[2]).setScale(3);
            ingredient.setCurrentQuantity(qty);
            ingredient.setReorderLevel(new BigDecimal((String) row[3]).setScale(3));
            ingredient.setUnitCost(new BigDecimal((String) row[4]));
            ingredient.setSupplier((String) row[5]);
            ingredient.setActive(true);
            ingredientRepository.save(ingredient);
            if (qty.signum() > 0) {
                StockMovement opening = new StockMovement();
                opening.setIngredient(ingredient);
                opening.setType(MovementType.ADJUSTMENT);
                opening.setQuantityChange(qty);
                opening.setQuantityAfter(qty);
                opening.setNote("Opening stock");
                opening.setCreatedBy(admin);
                movementRepository.save(opening);
            }
        }
        log.info("Seeded {} sample ingredients", rows.length);
    }

    private void seedTables() {
        if (tableRepository.count() > 0) {
            return;
        }
        for (int i = 1; i <= 10; i++) {
            DiningTable t = new DiningTable();
            t.setName("T" + i);
            t.setActive(true);
            tableRepository.save(t);
        }
    }
}
