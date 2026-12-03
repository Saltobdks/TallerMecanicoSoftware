package mx.taller.repairorder;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RepairOrderRepository extends JpaRepository<RepairOrder,Long> {
 Optional<RepairOrder> findByIdAndWorkshopId(Long id,Long workshopId);
 boolean existsByFolio(String folio);
 @Query(value="select o from RepairOrder o join fetch o.customer join fetch o.vehicle left join fetch o.assignee where o.workshopId=:workshopId and (:status is null or o.estatus=:status)",countQuery="select count(o) from RepairOrder o where o.workshopId=:workshopId and (:status is null or o.estatus=:status)")
 Page<RepairOrder> findPage(@Param("workshopId") Long workshopId,@Param("status") RepairOrderStatus status,Pageable pageable);
 @Query(value="select o from RepairOrder o join fetch o.customer join fetch o.vehicle left join fetch o.assignee where o.workshopId=:workshopId and o.assignee.id=:userId and (:status is null or o.estatus=:status)",countQuery="select count(o) from RepairOrder o where o.workshopId=:workshopId and o.assignee.id=:userId and (:status is null or o.estatus=:status)")
 Page<RepairOrder> findAssignedPage(@Param("workshopId") Long workshopId,@Param("userId") Long userId,@Param("status") RepairOrderStatus status,Pageable pageable);
}
