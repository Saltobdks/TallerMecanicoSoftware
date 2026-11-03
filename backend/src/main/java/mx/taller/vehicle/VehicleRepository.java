package mx.taller.vehicle;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle,Long> {
  boolean existsByWorkshopIdAndPlaca(Long workshopId, String placa);
  boolean existsByVin(String vin);
  Optional<Vehicle> findByIdAndWorkshopId(Long id, Long workshopId);
  @Query("select v from Vehicle v join fetch v.customer where v.workshopId=:workshopId and (:placa is null or upper(v.placa) like upper(concat('%',:placa,'%'))) order by v.placa asc")
  List<Vehicle> findByWorkshop(@Param("workshopId") Long workshopId, @Param("placa") String placa);
}
