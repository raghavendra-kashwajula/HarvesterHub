package com.harvesterhub.repository;

import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.enums.MachineStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MachineRepository extends JpaRepository<Machine, Long> {
    List<Machine> findByBusinessIdOrderByMachineNameAsc(Long businessId);
    List<Machine> findByBusinessIdAndCurrentStatus(Long businessId, MachineStatus status);
    List<Machine> findByAssignedDriverIdAndActiveTrue(Long driverId);
    boolean existsByBusinessIdAndRegistrationNumberIgnoreCase(Long businessId, String registrationNumber);
    boolean existsByBusinessIdAndRegistrationNumberIgnoreCaseAndIdNot(Long businessId, String registrationNumber, Long id);
    Optional<Machine> findByIdAndBusinessId(Long id, Long businessId);
    long countByBusinessIdAndActiveTrue(Long businessId);
    long countByBusinessIdAndActiveTrueAndCurrentStatus(Long businessId, MachineStatus status);
}
