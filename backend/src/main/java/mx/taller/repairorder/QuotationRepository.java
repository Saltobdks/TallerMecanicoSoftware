package mx.taller.repairorder;
import java.util.*; import org.springframework.data.jpa.repository.*;
public interface QuotationRepository extends JpaRepository<Quotation,Long>{ @EntityGraph(attributePaths="items") List<Quotation> findByOrderIdOrderByCreatedAtDesc(Long orderId); @EntityGraph(attributePaths="items") Optional<Quotation> findByIdAndOrderId(Long id,Long orderId); }
