package mx.taller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import mx.taller.user.*;

@org.springframework.context.annotation.Configuration
public class Bootstrap {
  @Bean
  CommandLineRunner seed(UserRepository users, PasswordEncoder encoder,
      @Value("${app.superadmin-email}") String email,
      @Value("${app.superadmin-password}") String password,
      @Value("${app.dev-admin-enabled:false}") boolean devAdminEnabled,
      @Value("${app.dev-admin-email:}") String devAdminEmail,
      @Value("${app.dev-admin-password:}") String devAdminPassword) {
    return args -> {
      if (users.findByEmail(email.toLowerCase()).isEmpty()) {
        User user = new User();
        user.setNombre("Superadministrador"); user.setUsername("superadmin"); user.setEmail(email);
        user.setPassword(encoder.encode(password)); user.setRole(Role.SUPERADMIN); users.save(user);
      }
      if (devAdminEnabled && !devAdminEmail.isBlank() && !devAdminPassword.isBlank()
          && users.findByUsername("admin").isEmpty()) {
        User user = new User();
        user.setNombre("Administrador"); user.setUsername("admin"); user.setEmail(devAdminEmail);
        user.setPassword(encoder.encode(devAdminPassword)); user.setRole(Role.ADMINISTRADOR); users.save(user);
      }
    };
  }
}
