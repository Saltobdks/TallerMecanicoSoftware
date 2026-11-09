package mx.taller.vehicle;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import mx.taller.customer.*;
import mx.taller.workshop.WorkshopRepository;

@Service
public class VehicleService {
  private final VehicleRepository vehicles; private final VehicleAuditRepository audits; private final CustomerRepository customers; private final CustomerWorkshopRepository customerWorkshops; private final WorkshopRepository workshops; private final AuthGuardService guard;
  public VehicleService(VehicleRepository vehicles, VehicleAuditRepository audits, CustomerRepository customers, CustomerWorkshopRepository customerWorkshops, WorkshopRepository workshops, AuthGuardService guard){this.vehicles=vehicles;this.audits=audits;this.customers=customers;this.customerWorkshops=customerWorkshops;this.workshops=workshops;this.guard=guard;}
  @Transactional public VehicleDtos.Result create(VehicleDtos.Create input,String authorization){
    guard.authorizeClientOperator(authorization); requireWorkshop(input.workshopId());
    Customer customer=customers.findById(input.customerId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cliente no encontrado."));
    if(!customerWorkshops.existsByCustomerIdAndWorkshopId(customer.getId(),input.workshopId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El cliente no pertenece al taller seleccionado.");
    String placa=input.placa().trim().toUpperCase(); if(vehicles.existsByWorkshopIdAndPlaca(input.workshopId(),placa)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe un vehículo con esa placa en el taller.");
    if(input.vin()!=null&&!input.vin().isBlank()&&vehicles.existsByVin(input.vin().trim().toUpperCase())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe un vehículo con ese VIN.");
    Vehicle vehicle=vehicles.save(new Vehicle(customer,input)); return new VehicleDtos.Result(vehicle.getId(),"Vehículo registrado correctamente.");
  }
  @Transactional(readOnly=true) public List<VehicleDtos.Item> list(Long workshopId,String placa,String authorization){guard.authorizeClientOperator(authorization);requireWorkshop(workshopId);return vehicles.findByWorkshop(workshopId,blank(placa)).stream().map(this::item).toList();}
  @Transactional(readOnly=true) public VehicleDtos.Item get(Long id,Long workshopId,String authorization){guard.authorizeClientOperator(authorization);requireWorkshop(workshopId);return item(vehicles.findByIdAndWorkshopId(id,workshopId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Vehículo no encontrado.")));}
  @Transactional public VehicleDtos.Result update(Long id,Long workshopId,VehicleDtos.Update input,String authorization){
    guard.authorizeClientOperator(authorization); requireWorkshop(workshopId); Vehicle vehicle=requireVehicle(id,workshopId); String placa=input.placa().trim().toUpperCase(); String vin=blank(input.vin());
    if(vehicles.existsByWorkshopIdAndPlacaAndIdNot(workshopId,placa,id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe un vehículo con esa placa en el taller.");
    if(vin!=null&&vehicles.existsByVinAndIdNot(vin.toUpperCase(),id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Ya existe un vehículo con ese VIN.");
    String previous=vehicle.auditSnapshot(); vehicle.apply(input); audits.save(new VehicleAudit(id,"ACTUALIZACION",guard.authenticatedEmail(authorization),previous,vehicle.auditSnapshot()));
    return new VehicleDtos.Result(id,"Vehículo actualizado correctamente.");
  }
  @Transactional public VehicleDtos.Result changeStatus(Long id,Long workshopId,VehicleDtos.Status input,String authorization){
    guard.authorizeClientOperator(authorization); requireWorkshop(workshopId); Vehicle vehicle=requireVehicle(id,workshopId); String previous=vehicle.auditSnapshot(); vehicle.setActive(input.active());
    audits.save(new VehicleAudit(id,input.active()?"ACTIVACION":"DESACTIVACION",guard.authenticatedEmail(authorization),previous,vehicle.auditSnapshot()));
    return new VehicleDtos.Result(id,input.active()?"Vehículo activado correctamente.":"Vehículo desactivado correctamente.");
  }
  private void requireWorkshop(Long id){if(!workshops.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Taller no encontrado.");}
  private Vehicle requireVehicle(Long id,Long workshopId){return vehicles.findByIdAndWorkshopId(id,workshopId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Vehículo no encontrado."));}
  private VehicleDtos.Item item(Vehicle v){return new VehicleDtos.Item(v.getId(),v.getWorkshopId(),v.getCustomer().getId(),v.getCustomer().getNombreCompleto(),v.getPlaca(),v.getVin(),v.getMarca(),v.getModelo(),v.getAnio(),v.getColor(),v.getEstatus());}
  private String blank(String value){return value==null||value.isBlank()?null:value.trim();}
}
