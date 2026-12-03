package mx.taller.repairorder;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface OrderAuditRepository extends JpaRepository<OrderAudit,Long>{ List<OrderAudit> findByOrderIdOrderByFechaAsc(Long orderId); }
