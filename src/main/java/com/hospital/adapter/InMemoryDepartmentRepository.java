package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Department;
import com.hospital.domain.value.DepartmentId;
import com.hospital.port.DepartmentRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryDepartmentRepository implements DepartmentRepository {
    private final Map<DepartmentId, Department> store = new HashMap<>();

    @Override
    public void save(Department department) {
        Contracts.requireNonNull(department, "department");
        store.put(department.getId(), department);
    }

    @Override
    public Optional<Department> findById(DepartmentId id) {
        Contracts.requireNonNull(id, "departmentId");
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Department> findAll() {
        return List.copyOf(store.values());
    }
}
