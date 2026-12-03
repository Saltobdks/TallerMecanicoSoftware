package mx.taller.repairorder;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface LocalMailRepository extends JpaRepository<LocalMail,Long>{List<LocalMail> findByOrderIdOrderByCreatedAtDesc(Long orderId);}
