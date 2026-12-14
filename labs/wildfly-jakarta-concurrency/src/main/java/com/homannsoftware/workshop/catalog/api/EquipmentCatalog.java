package com.homannsoftware.workshop.catalog.api;

import java.util.List;
import com.homannsoftware.workshop.ReadDelay;

public interface EquipmentCatalog {
    record Item(long id, String name, boolean available) {}
    List<Item> items(ReadDelay delay) throws Exception;
}
