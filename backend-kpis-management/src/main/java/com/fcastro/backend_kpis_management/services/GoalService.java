package com.fcastro.backend_kpis_management.services;

public interface GoalService {
    void updateGoal(Long storeId, Long adviserId, Double goalValue, int year, int month);

    void updateGoalsForAllActiveAdvisers(Long storeId, Double goalValue, int year, int month);
}
