package com.vms.backend.repository;

import com.vms.backend.entity.Driver;
import com.vms.backend.entity.DriverStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class DriverSpecification {

    private DriverSpecification() {
    }

    public static Specification<Driver> withFilter(String q, DriverStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (q != null && !q.trim().isEmpty()) {
                String searchPattern = "%" + q.trim().toLowerCase() + "%";
                Predicate fullNameMatch = cb.like(cb.lower(root.get("fullName")), searchPattern);
                Predicate phoneMatch = cb.like(cb.lower(root.get("phone")), searchPattern);
                Predicate licenseNumberMatch = cb.like(cb.lower(root.get("licenseNumber")), searchPattern);

                predicates.add(cb.or(fullNameMatch, phoneMatch, licenseNumberMatch));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
