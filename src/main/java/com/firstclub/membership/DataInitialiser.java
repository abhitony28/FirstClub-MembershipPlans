package com.firstclub.membership;

import com.firstclub.membership.enums.Plan;
import com.firstclub.membership.enums.Tier;
import com.firstclub.membership.model.SubscriptionPlan;
import com.firstclub.membership.model.User;
import com.firstclub.membership.Repository.SubscriptionRepository;
import com.firstclub.membership.Repository.UserRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;

@Component
public class DataInitialiser {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;

    public DataInitialiser(UserRepository userRepository, SubscriptionRepository subscriptionRepository) {
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    public void initialiseData() {
        User user1 = new User("abhishek", "eda@gmai.com", 100, 1000, new HashSet<>());
        User user2 = new User("archit", "eddsada@gmai.com", 200, 2000, new HashSet<>());
        User user3 = new User("nikhil", "ednikhila@gmai.com", 300, 3000, new HashSet<>());
        userRepository.save(user1);
        userRepository.save(user2);
        userRepository.save(user3);

        //gold plans
        SubscriptionPlan s1 = new SubscriptionPlan(Tier.GOLD, Plan.MONTHLY,new BigDecimal(200),true);
        SubscriptionPlan s2 = new SubscriptionPlan(Tier.GOLD, Plan.QUARTERLY,new BigDecimal(400),true);
        SubscriptionPlan s3 = new SubscriptionPlan(Tier.GOLD, Plan.YEARLY,new BigDecimal(600),true);

        //silver plans
        SubscriptionPlan s4 = new SubscriptionPlan(Tier.SILVER, Plan.MONTHLY,new BigDecimal(100),true);
        SubscriptionPlan s5 = new SubscriptionPlan(Tier.SILVER, Plan.QUARTERLY,new BigDecimal(300),true);
        SubscriptionPlan s6 = new SubscriptionPlan(Tier.SILVER, Plan.YEARLY,new BigDecimal(500),true);

        SubscriptionPlan s7 = new SubscriptionPlan(Tier.PLATINUM, Plan.MONTHLY,new BigDecimal(300),true);
        SubscriptionPlan s8 = new SubscriptionPlan(Tier.PLATINUM, Plan.QUARTERLY,new BigDecimal(500),true);
        SubscriptionPlan s9 = new SubscriptionPlan(Tier.PLATINUM, Plan.YEARLY,new BigDecimal(700),true);

        subscriptionRepository.save(s1);subscriptionRepository.save(s2);subscriptionRepository.save(s3);
        subscriptionRepository.save(s4);subscriptionRepository.save(s5);subscriptionRepository.save(s6);
        subscriptionRepository.save(s7);subscriptionRepository.save(s8);subscriptionRepository.save(s9);

    }
}
