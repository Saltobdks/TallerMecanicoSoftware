package mx.taller.repairorder;
import java.util.*; import org.springframework.data.jpa.repository.*;
public interface TechnicalChecklistRepository extends JpaRepository<TechnicalChecklist,Long>{@EntityGraph(attributePaths="items") List<TechnicalChecklist> findByOrderIdOrderByCreatedAtDesc(Long orderId);}
