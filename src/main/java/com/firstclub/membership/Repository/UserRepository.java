package com.firstclub.membership.Repository;

import com.firstclub.membership.model.User;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class UserRepository {

    private final AtomicInteger userIdCounter = new AtomicInteger();
    private final Map<Integer, User> users = new ConcurrentHashMap<>();

    public Integer save(User user) {
        Integer newUserId = userIdCounter.incrementAndGet();
        user.setId(newUserId);
        users.put(newUserId, user);
        return newUserId;
    }

    public User update(User user) {
        users.put(user.getId(), user);
        return users.get(user.getId());
    }

    public User getUserById(Integer id) {
        return users.get(id);
    }

}
