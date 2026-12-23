package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.session.UserSession;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionService {

    private final Map<Long, UserSession> sessions =
            new ConcurrentHashMap<>();

    public UserSession getSession(Long userId) {
        return sessions.computeIfAbsent(
                userId,
                id -> new UserSession()
        );
    }

    public void clearSession(Long userId) {
        sessions.remove(userId);
    }
}