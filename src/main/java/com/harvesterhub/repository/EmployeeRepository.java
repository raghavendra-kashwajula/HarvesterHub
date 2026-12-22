package com.harvesterhub.repository;

import com.harvesterhub.entity.Employee;
import com.harvesterhub.entity.enums.EmployeeRoleType;
import com.harvesterhub.entity.enums.EmploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByBusinessIdOrderByFullNameAsc(Long businessId);
    List<Employee> findByBusinessIdAndRoleTypeAndStatusOrderByFullNameAsc(Long businessId, EmployeeRoleType roleType, EmploymentStatus status);
    Optional<Employee> findByIdAndBusinessId(Long id, Long businessId);
    List<Employee> findByUserId(Long userId);
    List<Employee> findByBusinessIdAndLicenseExpiryBetween(Long businessId, LocalDate from, LocalDate to);
}
