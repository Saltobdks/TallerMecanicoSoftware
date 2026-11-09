package mx.taller.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

interface VehicleAuditRepository extends JpaRepository<VehicleAudit, Long> {}
