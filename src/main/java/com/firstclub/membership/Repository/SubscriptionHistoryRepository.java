package com.firstclub.membership.Repository;

import com.firstclub.membership.model.SubscriptionHistory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class SubscriptionHistoryRepository {

    private final AtomicInteger counter = new AtomicInteger();
    private final Map<Integer, SubscriptionHistory> historyMap = new ConcurrentHashMap<>();

    public void save(SubscriptionHistory history) {
        history.setId(counter.incrementAndGet());
        historyMap.put(history.getId(), history);
    }

    public List<SubscriptionHistory> findByUserId(Integer userId) {
        List<SubscriptionHistory> history = new ArrayList<>();
        for (SubscriptionHistory entry : historyMap.values()) {
            if (entry.getUserId().equals(userId)) {
                history.add(entry);
            }
        }
        history.sort(Comparator.comparing(SubscriptionHistory::getActionDate).reversed());
        return history;
    }
}
