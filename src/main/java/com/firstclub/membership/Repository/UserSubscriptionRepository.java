package com.firstclub.membership.Repository;

import com.firstclub.membership.model.UserSubscription;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class UserSubscriptionRepository {

    private final AtomicInteger counter = new AtomicInteger();
    private final Map<Integer, UserSubscription> subscriptions = new ConcurrentHashMap<>();

    public UserSubscription save(UserSubscription subscription) {
        if (subscription.getId() == null) {
            subscription.setId(counter.incrementAndGet());
        }
        subscriptions.put(subscription.getId(), subscription);
        return subscription;
    }

    public Optional<UserSubscription> findActiveByUserId(Integer userId) {
        return subscriptions.values().stream()
                .filter(s -> s.getUserId().equals(userId))
                .filter(s -> LocalDateTime.now().isBefore(s.getExpiredAt()))
                .findFirst();
    }

}
