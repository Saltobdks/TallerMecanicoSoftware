-- UC-CB-02. Hibernate puede crear el esquema en desarrollo; este script sirve para instalaciones MySQL/MariaDB controladas.
CREATE TABLE IF NOT EXISTS talleres (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, nombre VARCHAR(120) NOT NULL, razon_social VARCHAR(180) NOT NULL,
  rfc VARCHAR(13) NOT NULL, telefono VARCHAR(10) NOT NULL, email VARCHAR(180) NOT NULL, fotografia LONGTEXT,
  pais VARCHAR(60) NOT NULL DEFAULT 'México', calle VARCHAR(120) NOT NULL, numero VARCHAR(20) NOT NULL,
  colonia VARCHAR(120) NOT NULL, municipio VARCHAR(120) NOT NULL, estado VARCHAR(120) NOT NULL, codigo_postal CHAR(5) NOT NULL,
  CONSTRAINT uk_taller_rfc UNIQUE (rfc), CONSTRAINT uk_taller_email UNIQUE (email), CONSTRAINT uk_taller_telefono UNIQUE (telefono),
  INDEX idx_taller_ubicacion (estado, municipio, codigo_postal)
);
CREATE TABLE IF NOT EXISTS clientes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, nombre_completo VARCHAR(120) NOT NULL, contacto_alternativo VARCHAR(120) NOT NULL,
  edad INT NOT NULL, fecha_nacimiento DATE NOT NULL, telefono_personal VARCHAR(10) NOT NULL, telefono_trabajo VARCHAR(10),
  email VARCHAR(180) NOT NULL, email_trabajo VARCHAR(180), fotografia LONGTEXT, estatus VARCHAR(12) NOT NULL DEFAULT 'ACTIVO',
  pais VARCHAR(60) NOT NULL DEFAULT 'México', calle VARCHAR(120) NOT NULL, numero VARCHAR(20) NOT NULL,
  colonia VARCHAR(120) NOT NULL, municipio VARCHAR(120) NOT NULL, estado VARCHAR(120) NOT NULL, codigo_postal CHAR(5) NOT NULL,
  CONSTRAINT uk_cliente_email UNIQUE (email), CONSTRAINT uk_cliente_telefono UNIQUE (telefono_personal),
  INDEX idx_cliente_estatus_nombre (estatus, nombre_completo)
);
CREATE TABLE IF NOT EXISTS cliente_taller (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, customer_id BIGINT NOT NULL, workshop_id BIGINT NOT NULL,
  CONSTRAINT uk_cliente_taller UNIQUE (customer_id, workshop_id),
  CONSTRAINT fk_cliente_taller_cliente FOREIGN KEY (customer_id) REFERENCES clientes(id),
  CONSTRAINT fk_cliente_taller_taller FOREIGN KEY (workshop_id) REFERENCES talleres(id),
  INDEX idx_cliente_taller_taller (workshop_id, customer_id)
);
CREATE TABLE IF NOT EXISTS vehiculos (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, cliente_id BIGINT NOT NULL, taller_id BIGINT NOT NULL,
  placa VARCHAR(10) NOT NULL, vin VARCHAR(17), marca VARCHAR(60) NOT NULL, modelo VARCHAR(80) NOT NULL,
  anio INT NOT NULL, color VARCHAR(40), estatus VARCHAR(12) NOT NULL DEFAULT 'ACTIVO',
  CONSTRAINT uk_vehiculo_taller_placa UNIQUE (taller_id, placa), CONSTRAINT uk_vehiculo_vin UNIQUE (vin),
  CONSTRAINT fk_vehiculo_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
  CONSTRAINT fk_vehiculo_taller FOREIGN KEY (taller_id) REFERENCES talleres(id),
  INDEX idx_vehiculo_cliente (cliente_id)
);
CREATE TABLE IF NOT EXISTS vehiculo_auditoria (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, vehiculo_id BIGINT NOT NULL, accion VARCHAR(32) NOT NULL,
  actor_email VARCHAR(180) NOT NULL, estado_anterior LONGTEXT, estado_nuevo LONGTEXT NOT NULL,
  fecha TIMESTAMP(6) NOT NULL, CONSTRAINT fk_auditoria_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id),
  INDEX idx_auditoria_vehiculo_fecha (vehiculo_id, fecha)
);
CREATE TABLE IF NOT EXISTS ordenes_reparacion (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, taller_id BIGINT NOT NULL, cliente_id BIGINT NOT NULL, vehiculo_id BIGINT NOT NULL,
  folio VARCHAR(32) NOT NULL, estatus VARCHAR(20) NOT NULL, fecha_recepcion TIMESTAMP(6) NOT NULL,
  kilometraje INT, nivel_combustible VARCHAR(24), descripcion_falla VARCHAR(1500) NOT NULL, notas_recepcion VARCHAR(1500),
  responsable_id BIGINT, fecha_diagnostico TIMESTAMP(6), fecha_salida TIMESTAMP(6), motivo_cancelacion VARCHAR(500),
  CONSTRAINT uk_orden_folio UNIQUE (folio), CONSTRAINT fk_orden_taller FOREIGN KEY (taller_id) REFERENCES talleres(id),
  CONSTRAINT fk_orden_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id), CONSTRAINT fk_orden_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id),
  INDEX idx_orden_taller_fecha (taller_id, fecha_recepcion), INDEX idx_orden_responsable_estado (responsable_id, estatus)
);
CREATE TABLE IF NOT EXISTS orden_evidencias (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, orden_id BIGINT NOT NULL, imagen MEDIUMTEXT NOT NULL, creada_en TIMESTAMP(6) NOT NULL, creada_por VARCHAR(180) NOT NULL,
  CONSTRAINT fk_evidencia_orden FOREIGN KEY (orden_id) REFERENCES ordenes_reparacion(id), INDEX idx_evidencia_orden (orden_id)
);
CREATE TABLE IF NOT EXISTS orden_auditoria (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, orden_id BIGINT NOT NULL, accion VARCHAR(40) NOT NULL, actor_email VARCHAR(180) NOT NULL, detalle VARCHAR(1800), fecha TIMESTAMP(6) NOT NULL,
  CONSTRAINT fk_auditoria_orden FOREIGN KEY (orden_id) REFERENCES ordenes_reparacion(id), INDEX idx_auditoria_orden_fecha (orden_id, fecha)
);
CREATE TABLE IF NOT EXISTS cotizaciones (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, orden_id BIGINT NOT NULL, subtotal DECIMAL(14,2) NOT NULL, iva DECIMAL(14,2) NOT NULL, total DECIMAL(14,2) NOT NULL,
  observaciones VARCHAR(1000), diagnostico_tecnico VARCHAR(1500), creada_en TIMESTAMP(6) NOT NULL, creada_por VARCHAR(180) NOT NULL,
  CONSTRAINT fk_cotizacion_orden FOREIGN KEY (orden_id) REFERENCES ordenes_reparacion(id), INDEX idx_cotizacion_orden (orden_id)
);
CREATE TABLE IF NOT EXISTS cotizacion_conceptos (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, cotizacion_id BIGINT NOT NULL, tipo VARCHAR(20) NOT NULL, concepto VARCHAR(250) NOT NULL, cantidad DECIMAL(12,2) NOT NULL,
  precio_unitario DECIMAL(14,2) NOT NULL, importe DECIMAL(14,2) NOT NULL,
  CONSTRAINT fk_concepto_cotizacion FOREIGN KEY (cotizacion_id) REFERENCES cotizaciones(id)
);
