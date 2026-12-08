package com.autolos.funding.repository;

import com.autolos.contracts.enums.TitlePerfectionStatus;
import com.autolos.funding.domain.VehicleTitleRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleTitleRepository extends MongoRepository<VehicleTitleRecord, String> {

    Optional<VehicleTitleRecord> findByLoanId(String loanId);

    Optional<VehicleTitleRecord> findByVin(String vin);

    List<VehicleTitleRecord> findByDealerId(String dealerId);

    // Find non-perfected titles that exceeded their 30-day perfection window
    List<VehicleTitleRecord> findByStatusInAndPerfectionDeadlineBefore(
            List<TitlePerfectionStatus> statuses,
            LocalDate thresholdDate
    );

    // Find overdue titles that exceeded the 60-day buyback recourse cutoff
    List<VehicleTitleRecord> findByStatusAndBuybackRecourseDeadlineBefore(
            TitlePerfectionStatus status,
            LocalDate thresholdDate
    );
}