package mx.taller.vehicle;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/vehicles")
public class VehicleController {
  private final VehicleService service;
  public VehicleController(VehicleService service){this.service=service;}
  @PostMapping @ResponseStatus(HttpStatus.CREATED) public VehicleDtos.Result create(@Valid @RequestBody VehicleDtos.Create request,@RequestHeader(value="Authorization",required=false) String authorization){return service.create(request,authorization);}
  @GetMapping public List<VehicleDtos.Item> list(@RequestParam Long workshopId,@RequestParam(required=false) String placa,@RequestHeader(value="Authorization",required=false) String authorization){return service.list(workshopId,placa,authorization);}
  @GetMapping("/{id}") public VehicleDtos.Item get(@PathVariable Long id,@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return service.get(id,workshopId,authorization);}
  @PutMapping("/{id}") public VehicleDtos.Result update(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody VehicleDtos.Update request,@RequestHeader(value="Authorization",required=false) String authorization){return service.update(id,workshopId,request,authorization);}
  @PatchMapping("/{id}/status") public VehicleDtos.Result changeStatus(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody VehicleDtos.Status request,@RequestHeader(value="Authorization",required=false) String authorization){return service.changeStatus(id,workshopId,request,authorization);}
}
