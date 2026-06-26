package com.firstclub.membership.Repository;

import com.firstclub.membership.enums.Tier;
import com.firstclub.membership.model.SubscriptionPlan;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class SubscriptionRepository {

    private final AtomicInteger subscriptionCounter = new AtomicInteger();
    private final Map<Integer, SubscriptionPlan> subscriptionPlanMap = new ConcurrentHashMap<>();

    public Integer save(SubscriptionPlan subscriptionPlan) {
        Integer subscriptionId = subscriptionCounter.incrementAndGet();
        subscriptionPlan.setId(subscriptionId);
        subscriptionPlanMap.put(subscriptionId, subscriptionPlan);
        return subscriptionId;
    }

    public List<SubscriptionPlan> findAll() {

        return new ArrayList<>(subscriptionPlanMap.values().stream().filter(c -> c.getIsActive() == true).toList());
    }

    public List<SubscriptionPlan> findAllByTier(Tier tier) {
        return subscriptionPlanMap.values().stream().filter(c -> c.getTier() == tier).toList();
    }
    public Optional<SubscriptionPlan> findById(Integer id) {
        return Optional.ofNullable(subscriptionPlanMap.get(id));
    }

    public Optional<SubscriptionPlan> update(Integer id, SubscriptionPlan subscriptionPlan) {
        if (!subscriptionPlanMap.containsKey(id)) {
            return Optional.empty();
        }
        subscriptionPlan.setId(id);
        subscriptionPlanMap.put(id, subscriptionPlan);
        return Optional.of(subscriptionPlan);
    }

    public boolean deleteById(Integer id) {
        return subscriptionPlanMap.remove(id) != null;
    }
}
