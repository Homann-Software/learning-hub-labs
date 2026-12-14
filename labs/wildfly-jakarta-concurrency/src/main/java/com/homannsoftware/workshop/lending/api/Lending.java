package com.homannsoftware.workshop.lending.api;

import java.util.List;
import com.homannsoftware.workshop.ReadDelay;

public interface Lending {
    record Entry(long equipmentId, String borrower, boolean active) {}
    List<Entry> history(ReadDelay delay) throws Exception;
}
