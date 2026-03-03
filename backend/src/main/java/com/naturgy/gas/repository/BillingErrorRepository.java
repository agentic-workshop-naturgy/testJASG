package com.naturgy.gas.repository;

import com.naturgy.gas.model.BillingError;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BillingErrorRepository extends JpaRepository<BillingError, Long> {

    List<BillingError> findByCupsAndPeriod(String cups, String period);

    List<BillingError> findByPeriod(String period);

    void deleteByCupsAndPeriod(String cups, String period);
}
