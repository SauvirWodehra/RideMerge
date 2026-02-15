package com.sauvir.Airport.service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;

@Component
public class MatchingLockRegistry {
    private final ConcurrentMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public ReentrantLock lockForKey(String key) {
        return locks.computeIfAbsent(key, ignored -> new ReentrantLock());
    }
}
