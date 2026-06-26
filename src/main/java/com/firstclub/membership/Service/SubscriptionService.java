package com.firstclub.membership.Service;

import com.firstclub.membership.model.SubscriptionPlan;
import com.firstclub.membership.Repository.SubscriptionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;

    public SubscriptionService(SubscriptionRepository subscriptionRepository) {
        this.subscriptionRepository = subscriptionRepository;
    }

    public Integer createSubscription(SubscriptionPlan subscriptionPlan) {
        if (subscriptionPlan.getIsActive() == null) {
            subscriptionPlan.setIsActive(true);
        }
        return subscriptionRepository.save(subscriptionPlan);
    }

    public List<SubscriptionPlan> getAllSubscriptions() {
        return subscriptionRepository.findAll();
    }

    public Optional<SubscriptionPlan> getSubscriptionById(Integer id) {
        return subscriptionRepository.findById(id);
    }

    public Optional<SubscriptionPlan> updateSubscription(Integer id, SubscriptionPlan subscriptionPlan) {
        return subscriptionRepository.update(id, subscriptionPlan);
    }

    public boolean deleteSubscription(Integer id) {
        return subscriptionRepository.deleteById(id);
    }
}
