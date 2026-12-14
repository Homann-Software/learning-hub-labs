package com.homannsoftware.workshop;

@FunctionalInterface
public interface ReadDelay {
    void simulateRead() throws Exception;
}
