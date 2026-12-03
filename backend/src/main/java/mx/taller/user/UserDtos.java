package mx.taller.user;
import jakarta.validation.constraints.*;
public final class UserDtos {
  public record Create(@NotBlank @Size(max=100) String nombre,@NotBlank @Pattern(regexp="[a-zA-Z0-9._-]{3,50}") String username,@NotBlank @Email String email,@NotBlank @Size(min=10,max=72) String password,@NotNull Role role) {}
  public record Result(Long userId,String message) {}
  private UserDtos() {}
}
