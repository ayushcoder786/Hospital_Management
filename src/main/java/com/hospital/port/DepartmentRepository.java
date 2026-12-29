package com.hospital.port;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Department;
import com.hospital.domain.value.DepartmentId;

import java.util.List;
import java.util.Optional;

/**
 * ISP + DIP Port for department persistence.
 */
@RoleContract(actor = "Hospital Administration")
public interface DepartmentRepository {
    void save(Department department);
    Optional<Department> findById(DepartmentId id);
    List<Department> findAll();
}
