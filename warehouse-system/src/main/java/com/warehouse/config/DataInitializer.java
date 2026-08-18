package com.warehouse.config;

import com.warehouse.entity.InventoryItem;
import com.warehouse.entity.Truck;
import com.warehouse.entity.User;
import com.warehouse.enums.Role;
import com.warehouse.repository.InventoryItemRepository;
import com.warehouse.repository.TruckRepository;
import com.warehouse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final InventoryItemRepository itemRepository;
    private final TruckRepository truckRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedItems();
        seedTrucks();
    }

    private void seedUsers() {
        if (userRepository.count() > 0) return;

        userRepository.save(User.builder()
                .username("admin").email("admin@warehouse.com")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.SYSTEM_ADMIN).enabled(true).build());

        userRepository.save(User.builder()
                .username("manager").email("manager@warehouse.com")
                .password(passwordEncoder.encode("manager123"))
                .role(Role.WAREHOUSE_MANAGER).enabled(true).build());

        userRepository.save(User.builder()
                .username("client").email("client@warehouse.com")
                .password(passwordEncoder.encode("client123"))
                .role(Role.CLIENT).enabled(true).build());

        log.info("Seeded default users: admin/admin123, manager/manager123, client/client123");
    }

    private void seedItems() {
        if (itemRepository.count() > 0) return;

        itemRepository.save(InventoryItem.builder()
                .name("Steel Bolt Box").quantity(500).unitPrice(new BigDecimal("2.50"))
                .length(new BigDecimal("0.3")).width(new BigDecimal("0.2")).height(new BigDecimal("0.2"))
                .build());

        itemRepository.save(InventoryItem.builder()
                .name("Wooden Pallet").quantity(200).unitPrice(new BigDecimal("15.00"))
                .length(new BigDecimal("1.2")).width(new BigDecimal("1.0")).height(new BigDecimal("0.15"))
                .build());

        log.info("Seeded demo inventory items");
    }

    private void seedTrucks() {
        if (truckRepository.count() > 0) return;

        truckRepository.save(Truck.builder()
                .chassisNumber("CH-0001").licensePlate("AB-123-CD")
                .containerVolume(new BigDecimal("30.0")).build());

        truckRepository.save(Truck.builder()
                .chassisNumber("CH-0002").licensePlate("EF-456-GH")
                .containerVolume(new BigDecimal("45.0")).build());

        log.info("Seeded demo trucks");
    }
}
