package com.formai.repository;

import com.formai.model.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Integer> {
    List<Plan> findByEstadoPlanTrueOrderByPrecioMensualAsc();
    Optional<Plan> findByIdPlanAndEstadoPlanTrue(Integer idPlan);
}
