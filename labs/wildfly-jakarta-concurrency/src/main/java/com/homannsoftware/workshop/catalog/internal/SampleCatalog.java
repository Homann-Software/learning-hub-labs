package com.homannsoftware.workshop.catalog.internal;

import com.homannsoftware.workshop.catalog.api.EquipmentCatalog;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import com.homannsoftware.workshop.ReadDelay;

@ApplicationScoped
public class SampleCatalog implements EquipmentCatalog {
    public List<Item> items(ReadDelay delay) throws Exception {
        delay.simulateRead();
        return List.of(new Item(1, "Cordless drill", true),
                       new Item(2, "Digital multimeter", false),
                       new Item(3, "Orbital sander", true));
    }
}
