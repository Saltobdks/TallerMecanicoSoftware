package mx.taller.vehicle;

import jakarta.validation.constraints.*;

public final class VehicleDtos {
  public record Create(@NotNull @Positive Long customerId, @NotNull @Positive Long workshopId,
      @NotBlank @Pattern(regexp="[A-Za-z0-9-]{5,10}") String placa,
      @Pattern(regexp="[A-HJ-NPR-Z0-9]{17}", message="El VIN debe tener 17 caracteres válidos") String vin,
      @NotBlank @Size(max=60) String marca, @NotBlank @Size(max=80) String modelo,
      @NotNull @Min(1900) @Max(2100) Integer anio, @Size(max=40) String color) {}
  public record Update(@NotBlank @Pattern(regexp="[A-Za-z0-9-]{5,10}") String placa,
      @Pattern(regexp="[A-HJ-NPR-Z0-9]{17}", message="El VIN debe tener 17 caracteres válidos") String vin,
      @NotBlank @Size(max=60) String marca, @NotBlank @Size(max=80) String modelo,
      @NotNull @Min(1900) @Max(2100) Integer anio, @Size(max=40) String color) {}
  public record Status(@NotNull Boolean active) {}
  public record Result(Long vehicleId, String message) {}
  public record Item(Long id, Long workshopId, Long customerId, String cliente, String placa, String vin, String marca, String modelo, Integer anio, String color, VehicleStatus estatus) {}
  private VehicleDtos() {}
}
