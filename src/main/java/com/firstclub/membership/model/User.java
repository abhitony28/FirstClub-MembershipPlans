package com.firstclub.membership.model;

import java.util.Set;

public class User {

    Integer id;
    String name;
    String email;
    Integer orderCount;
    Integer monthlyOrderValue;
    Set<String> cohorts;


    public User(String name, String email, Integer orderCount, Integer monthlyOrderValue, Set<String> cohorts) {
        this.name = name;
        this.email = email;
        this.orderCount = orderCount;
        this.monthlyOrderValue = monthlyOrderValue;
        this.cohorts = cohorts;
    }

    public Integer getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(Integer orderCount) {
        this.orderCount = orderCount;
    }

    public Integer getMonthlyOrderValue() {
        return monthlyOrderValue;
    }

    public void setMonthlyOrderValue(Integer monthlyOrderValue) {
        this.monthlyOrderValue = monthlyOrderValue;
    }

    public Set<String> getCohorts() {
        return cohorts;
    }

    public void setCohorts(Set<String> cohorts) {
        this.cohorts = cohorts;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
