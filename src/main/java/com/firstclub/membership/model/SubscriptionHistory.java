package com.firstclub.membership.model;

import com.firstclub.membership.enums.SubscriptionAction;

import java.time.LocalDateTime;

public class SubscriptionHistory {

    private Integer id;
    private Integer userId;
    private Integer subscriptionPlanId;
    private Integer previousPlanId;
    private SubscriptionAction action;
    private String remarks;
    private LocalDateTime actionDate;

    public SubscriptionHistory() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getSubscriptionPlanId() {
        return subscriptionPlanId;
    }

    public void setSubscriptionPlanId(Integer subscriptionPlanId) {
        this.subscriptionPlanId = subscriptionPlanId;
    }

    public Integer getPreviousPlanId() {
        return previousPlanId;
    }

    public void setPreviousPlanId(Integer previousPlanId) {
        this.previousPlanId = previousPlanId;
    }

    public SubscriptionAction getAction() {
        return action;
    }

    public void setAction(SubscriptionAction action) {
        this.action = action;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getActionDate() {
        return actionDate;
    }

    public void setActionDate(LocalDateTime actionDate) {
        this.actionDate = actionDate;
    }
}
