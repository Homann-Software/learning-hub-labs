package com.homannsoftware.workshop.lending.internal;

import com.homannsoftware.workshop.lending.api.Lending;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import com.homannsoftware.workshop.ReadDelay;

@ApplicationScoped
public class SampleLending implements Lending {
    public List<Entry> history(ReadDelay delay) throws Exception {
        delay.simulateRead();
        return List.of(new Entry(2, "Sam", true), new Entry(1, "Jo", false));
    }
}
