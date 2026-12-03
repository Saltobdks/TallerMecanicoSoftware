package mx.taller.repairorder;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface OrderEvidenceRepository extends JpaRepository<OrderEvidence,Long>{ List<OrderEvidence> findByOrderIdOrderByCreatedAtAsc(Long orderId); }
