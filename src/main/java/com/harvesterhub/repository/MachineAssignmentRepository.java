package com.harvesterhub.repository;

import com.harvesterhub.entity.MachineAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MachineAssignmentRepository extends JpaRepository<MachineAssignment, Long> {
    List<MachineAssignment> findByMachineIdOrderByAssignedFromDesc(Long machineId);
    List<MachineAssignment> findByDriverIdOrderByAssignedFromDesc(Long driverId);
    List<MachineAssignment> findByMachineIdAndActiveTrue(Long machineId);
}
