package com.firstclub.membership.Service;

import com.firstclub.membership.dto.ModifySubscriptionRequest;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.dto.*;
import com.firstclub.membership.dto.UserSubscriptionResponse;
import com.firstclub.membership.enums.SubscriptionAction;
import com.firstclub.membership.enums.Tier;
import com.firstclub.membership.exception.*;
import com.firstclub.membership.model.SubscriptionHistory;
import com.firstclub.membership.model.SubscriptionPlan;
import com.firstclub.membership.model.User;
import com.firstclub.membership.model.UserSubscription;
import com.firstclub.membership.Repository.SubscriptionHistoryRepository;
import com.firstclub.membership.Repository.SubscriptionRepository;
import com.firstclub.membership.Repository.UserRepository;
import com.firstclub.membership.Repository.UserSubscriptionRepository;
import com.firstclub.membership.tier.Qualifier;
import com.firstclub.membership.tier.TierEvaluationContext;
import com.firstclub.membership.tier.TierQualifierFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class UserSubscriptionService {

    private final UserSubscriptionRepository userSubscriptionRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionHistoryRepository subscriptionHistoryRepository;
    private final UserRepository userRepository;
    private final TierQualifierFactory tierQualifierFactory;
    private final ConcurrentMap<Integer, Object> userLocks = new ConcurrentHashMap<>();

    public UserSubscriptionService(UserSubscriptionRepository userSubscriptionRepository,
                                   SubscriptionRepository subscriptionRepository,
                                   SubscriptionHistoryRepository subscriptionHistoryRepository,
                                   UserRepository userRepository,
                                   TierQualifierFactory tierQualifierFactory) {
        this.userSubscriptionRepository = userSubscriptionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionHistoryRepository = subscriptionHistoryRepository;
        this.userRepository = userRepository;
        this.tierQualifierFactory = tierQualifierFactory;
    }

    public UserSubscriptionResponse getCurrentSubscription(Integer userId) {
        UserSubscription subscription = userSubscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new NoActiveSubscriptionException(
                        "No active subscription found for user " + userId));
        return toResponse(subscription);
    }

    public List<SubscriptionPlanResponse> getEligibleSubscriptionPlans(Integer userId) {
        User user = userRepository.getUserById(userId);
        if (user == null) {
            throw new NoUserFoundException("user : " + userId + " not found !!");
        }

        TierEvaluationContext context = new TierEvaluationContext(user);
        List<SubscriptionPlanResponse> plans = new ArrayList<>();
        for (Tier tier : Tier.values()) {
            Qualifier qualifier = tierQualifierFactory.getQualifier(tier);
            if (qualifier.isQualified(context)) {
                subscriptionRepository.findAllByTier(tier).stream()
                        .map(this::toPlanResponse)
                        .forEach(plans::add);
            }
        }
        return plans;
    }

    public boolean isUserEligibleForPlan(SubscriptionPlan plan, Integer userId) {
        User user = userRepository.getUserById(userId);
        TierEvaluationContext context = new TierEvaluationContext(user);
        Qualifier qualifier = tierQualifierFactory.getQualifier(plan.getTier());
        return qualifier.isQualified(context);

    }

    public UserSubscriptionResponse subscribe(Integer userId, SubscribeRequest request) {
        userSubscriptionRepository.findActiveByUserId(userId).ifPresent(s -> {
            throw new ActiveSubscriptionExistsException(
                    "User " + userId + " already has an active subscription");
        });

        SubscriptionPlan plan = getActivePlan(request.getSubscriptionPlanId());
        synchronized (userLocks.computeIfAbsent(userId, k -> new Object())) {
            if (!isUserEligibleForPlan(plan, userId)) {
                throw new NewPlanNotEligibleException("plan : " + plan.getTier().name() + " " + plan.getPlan().name() + " not eligible");
            }

            LocalDateTime now = LocalDateTime.now();
            UserSubscription subscription = new UserSubscription();
            subscription.setUserId(userId);
            subscription.setSubscriptionPlanId(plan.getId());
            subscription.setStartDate(now);
            subscription.setExpiredAt(now.plusDays(plan.getPlan().getDays()));
            subscription.setCreatedAt(now);
            subscription.setUpdatedAt(now);
            UserSubscription saved = userSubscriptionRepository.save(subscription);
            return toResponse(saved);
        }
    }

    public UserSubscriptionResponse cancelSubscription(Integer userId) {
        UserSubscription subscription = userSubscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new NoActiveSubscriptionException(
                        "No active subscription found for user " + userId));

        LocalDateTime now = LocalDateTime.now();
        subscription.setCancelledAt(now);
        subscription.setUpdatedAt(now);
        userSubscriptionRepository.save(subscription);

        SubscriptionPlan plan = subscriptionRepository.findById(subscription.getSubscriptionPlanId()).orElse(null);
        String remarks = plan != null
                ? "Cancelled " + plan.getTier() + " " + plan.getPlan()
                : "Cancelled subscription";
        recordHistory(userId, subscription.getSubscriptionPlanId(), null, SubscriptionAction.CANCELLED, remarks);

        return toResponse(subscription);
    }

    public UserSubscriptionResponse modifySubscription(Integer userId, ModifySubscriptionRequest request) {
        User user = userRepository.getUserById(userId);
        if (user == null) {
            throw new NoUserFoundException("No user found against user id : " + userId);
        }

        UserSubscription subscription = userSubscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new NoActiveSubscriptionException(
                        "No active subscription found for user " + userId));


        SubscriptionPlan currentPlan = getActivePlan(subscription.getSubscriptionPlanId());
        SubscriptionPlan newPlan = getActivePlan(request.getNewSubscriptionPlanId());

        if (currentPlan.getId().equals(newPlan.getId())) {
            throw new IllegalArgumentException("New plan must be different from the current plan");
        }

        Tier newTier = newPlan.getTier();
        if (currentPlan.getTier() != newPlan.getTier()) {
            Qualifier qualifier = tierQualifierFactory.getQualifier(newTier);
            TierEvaluationContext context = new TierEvaluationContext(user);
            if (!qualifier.isQualified(context)) {
                throw new NewPlanNotEligibleException("Plan " + newPlan.getTier().name() + " " + newPlan.getPlan().name().toLowerCase() + " not eligible");
            }
        }

        Integer previousPlanId = currentPlan.getId();
        LocalDateTime now = LocalDateTime.now();
        subscription.setSubscriptionPlanId(newPlan.getId());
        subscription.setExpiredAt(now.plusDays(newPlan.getPlan().getDays()));
        subscription.setUpdatedAt(now);
        userSubscriptionRepository.save(subscription);
        SubscriptionAction action = resolveModifyAction(currentPlan, newPlan);
        String remarks = "Modified from " + currentPlan.getTier() + " " + currentPlan.getPlan()
                + " to " + newPlan.getTier() + " " + newPlan.getPlan();
        recordHistory(userId, newPlan.getId(), previousPlanId, action, remarks);


        return toResponse(subscription);
    }

    public List<SubscriptionHistoryResponse> getSubscriptionHistory(Integer userId) {
        return subscriptionHistoryRepository.findByUserId(userId).stream()
                .map(this::toHistoryResponse)
                .toList();
    }

    private SubscriptionAction resolveModifyAction(SubscriptionPlan currentPlan, SubscriptionPlan newPlan) {
        if (newPlan.getTier().isHigherThan(currentPlan.getTier())) {
            return SubscriptionAction.TIER_UPGRADED;
        }
        if (newPlan.getTier().isLowerThan(currentPlan.getTier())) {
            return SubscriptionAction.TIER_DOWNGRADED;
        }
        if (newPlan.getPlan().getDays() > currentPlan.getPlan().getDays()) {
            return SubscriptionAction.PLAN_UPGRADED;
        }
        return SubscriptionAction.PLAN_DOWNGRADED;
    }

    private SubscriptionPlan getActivePlan(Integer planId) {
        SubscriptionPlan plan = subscriptionRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found: " + planId));
        if (Boolean.FALSE.equals(plan.getIsActive())) {
            throw new IllegalArgumentException("Subscription plan is inactive: " + planId);
        }
        return plan;
    }

    private void recordHistory(Integer userId, Integer planId, Integer previousPlanId,
                               SubscriptionAction action, String remarks) {
        SubscriptionHistory history = new SubscriptionHistory();
        history.setUserId(userId);
        history.setSubscriptionPlanId(planId);
        history.setPreviousPlanId(previousPlanId);
        history.setAction(action);
        history.setRemarks(remarks);
        history.setActionDate(LocalDateTime.now());
        subscriptionHistoryRepository.save(history);
    }

    private UserSubscriptionResponse toResponse(UserSubscription subscription) {
        SubscriptionPlan plan = subscriptionRepository.findById(subscription.getSubscriptionPlanId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subscription plan not found: " + subscription.getSubscriptionPlanId()));

        UserSubscriptionResponse response = new UserSubscriptionResponse();
        response.setUserSubscriptionId(subscription.getId());
        response.setUserId(subscription.getUserId());
        response.setSubscriptionPlanId(plan.getId());
        response.setTier(plan.getTier());
        response.setPlan(plan.getPlan());
        response.setAmount(plan.getAmount());
        response.setStartDate(subscription.getStartDate());
        response.setEndDate(subscription.getExpiredAt());
        return response;
    }

    private SubscriptionPlanResponse toPlanResponse(SubscriptionPlan plan) {
        return new SubscriptionPlanResponse(plan.getId(), plan.getTier(), plan.getPlan(), plan.getAmount());
    }

    private SubscriptionHistoryResponse toHistoryResponse(SubscriptionHistory history) {
        return new SubscriptionHistoryResponse(
                history.getId(),
                history.getUserId(),
                history.getSubscriptionPlanId(),
                history.getPreviousPlanId(),
                history.getAction(),
                history.getRemarks(),
                history.getActionDate());
    }
}
