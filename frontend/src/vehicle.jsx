import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import { CarFront, Pencil, Power, Search, ShieldCheck, X } from "lucide-react";
import "./customer.css";
import AppShell from "./AppShell";

const API = "http://localhost:8080/api";
const empty = {
  workshopId: "",
  customerId: "",
  placa: "",
  vin: "",
  marca: "",
  modelo: "",
  anio: "",
  color: "",
};
const headers = () => ({
  Authorization: `Bearer ${localStorage.getItem("token") || ""}`,
});
async function body(response) {
  const text = await response.text();
  try {
    return text ? JSON.parse(text) : {};
  } catch {
    return { message: text };
  }
}
function Field({ label, hint, required = true, ...props }) {
  return (
    <label>
      {label}
      {hint && <small>{hint}</small>}
      <input required={required} {...props} />
    </label>
  );
}

function VehiclePage() {
  const [data, setData] = useState(empty),
    [workshops, setWorkshops] = useState([]),
    [customers, setCustomers] = useState([]),
    [vehicles, setVehicles] = useState([]),
    [notice, setNotice] = useState(""),
    [filter, setFilter] = useState(""),
    [sending, setSending] = useState(false),
    [editing, setEditing] = useState(null);
  const loadWorkshops = () =>
    fetch(`${API}/workshops`, { headers: headers() })
      .then(body)
      .then((value) => setWorkshops(Array.isArray(value) ? value : []))
      .catch(() => setWorkshops([]));
  const loadCustomers = (workshopId) => {
    if (!workshopId) {
      setCustomers([]);
      return;
    }
    fetch(
      `${API}/customers?workshopId=${workshopId}&page=0&size=10&direction=ASC`,
      { headers: headers() },
    )
      .then(body)
      .then((value) => setCustomers(value.content || []))
      .catch(() => setCustomers([]));
  };
  const loadVehicles = (workshopId, plate = filter) => {
    if (!workshopId) {
      setVehicles([]);
      return;
    }
    const query = new URLSearchParams({ workshopId });
    if (plate.trim()) query.set("placa", plate.trim());
    fetch(`${API}/vehicles?${query}`, { headers: headers() })
      .then(body)
      .then((value) => setVehicles(Array.isArray(value) ? value : []))
      .catch(() => setVehicles([]));
  };
  useEffect(loadWorkshops, []);
  const selectWorkshop = (e) => {
    const workshopId = e.target.value;
    setData((current) => ({ ...current, workshopId, customerId: "" }));
    loadCustomers(workshopId);
    loadVehicles(workshopId);
  };
  const cancelEdit = () => {
    setEditing(null);
    setData((current) => ({ ...empty, workshopId: current.workshopId }));
    setNotice("");
  };
  const startEdit = (vehicle) => {
    setEditing(vehicle.id);
    setNotice("");
    setData({
      workshopId: String(vehicle.workshopId),
      customerId: String(vehicle.customerId),
      placa: vehicle.placa,
      vin: vehicle.vin || "",
      marca: vehicle.marca,
      modelo: vehicle.modelo,
      anio: String(vehicle.anio),
      color: vehicle.color || "",
    });
    loadCustomers(vehicle.workshopId);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };
  const submit = async (e) => {
    e.preventDefault();
    setSending(true);
    setNotice("");
    const payload = {
      placa: data.placa.toUpperCase(),
      vin: data.vin.toUpperCase() || null,
      marca: data.marca,
      modelo: data.modelo,
      anio: Number(data.anio),
      color: data.color || null,
    };
    try {
      let response;
      if (editing) {
        response = await fetch(
          `${API}/vehicles/${editing}?workshopId=${data.workshopId}`,
          {
            method: "PUT",
            headers: { ...headers(), "Content-Type": "application/json" },
            body: JSON.stringify(payload),
          },
        );
      } else {
        response = await fetch(`${API}/vehicles`, {
          method: "POST",
          headers: { ...headers(), "Content-Type": "application/json" },
          body: JSON.stringify({
            ...payload,
            workshopId: Number(data.workshopId),
            customerId: Number(data.customerId),
          }),
        });
      }
      const result = await body(response);
      if (!response.ok)
        throw Error(
          result.detail ||
            result.message ||
            "No fue posible guardar el vehículo.",
        );
      setNotice(
        `✓ ${result.message}${editing ? "" : ` Folio: ${result.vehicleId}`}`,
      );
      const workshopId = data.workshopId;
      setEditing(null);
      setData({ ...empty, workshopId });
      loadCustomers(workshopId);
      loadVehicles(workshopId);
    } catch (error) {
      setNotice(
        error.message === "Failed to fetch"
          ? "No se pudo conectar al API."
          : error.message,
      );
    } finally {
      setSending(false);
    }
  };
  const changeStatus = async (vehicle) => {
    const active = vehicle.estatus !== "ACTIVO";
    const action = active ? "activar" : "desactivar";
    if (!window.confirm(`¿Confirmas ${action} el vehículo ${vehicle.placa}?`))
      return;
    setNotice("");
    try {
      const response = await fetch(
        `${API}/vehicles/${vehicle.id}/status?workshopId=${vehicle.workshopId}`,
        {
          method: "PATCH",
          headers: { ...headers(), "Content-Type": "application/json" },
          body: JSON.stringify({ active }),
        },
      );
      const result = await body(response);
      if (!response.ok)
        throw Error(
          result.detail ||
            result.message ||
            "No fue posible cambiar el estado.",
        );
      setNotice(`✓ ${result.message}`);
      loadVehicles(vehicle.workshopId);
    } catch (error) {
      setNotice(
        error.message === "Failed to fetch"
          ? "No se pudo conectar al API."
          : error.message,
      );
    }
  };
  return (
    <main className="customer-page">
      <header>
        <span className="customer-brand">
          <CarFront /> A todo <span>gas</span>
        </span>
        <span>
          <ShieldCheck /> Vehículos por cliente y taller
        </span>
      </header>
      <section className="customer-card">
        <div className="customer-title">
          <div>
            <CarFront />
            <p>{editing ? "UC-CV-08" : "UC-CV-07"}</p>
          </div>
          <h1>{editing ? "Actualizar vehículo" : "Registrar vehículo"}</h1>
          <p>
            {editing
              ? "Edita la ficha actual; el cliente y taller se conservan para proteger su historial."
              : "Asocia el vehículo a un cliente y a una sucursal existente."}
          </p>
        </div>
        <form onSubmit={submit}>
          <div className="form-grid">
            <label>
              Taller
              <select
                required
                value={data.workshopId}
                onChange={selectWorkshop}
                disabled={Boolean(editing)}
              >
                <option value="">Selecciona un taller</option>
                {workshops.map((w) => (
                  <option key={w.id} value={w.id}>
                    {w.nombre}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Cliente
              <select
                required
                value={data.customerId}
                onChange={(e) =>
                  setData({ ...data, customerId: e.target.value })
                }
                disabled={!data.workshopId || Boolean(editing)}
              >
                <option value="">Selecciona un cliente</option>
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombreCompleto} · {c.telefonoPersonal}
                  </option>
                ))}
              </select>
            </label>
            <Field
              label="Placa"
              name="placa"
              pattern="[A-Za-z0-9-]{5,10}"
              hint="5 a 10 caracteres"
              value={data.placa}
              onChange={(e) =>
                setData({ ...data, placa: e.target.value.toUpperCase() })
              }
            />
            <Field
              label="VIN / serie"
              name="vin"
              required={false}
              pattern="[A-HJ-NPR-Za-hj-npr-z0-9]{17}"
              hint="17 caracteres; opcional"
              value={data.vin}
              onChange={(e) =>
                setData({ ...data, vin: e.target.value.toUpperCase() })
              }
            />
            <Field
              label="Marca"
              name="marca"
              value={data.marca}
              onChange={(e) => setData({ ...data, marca: e.target.value })}
            />
            <Field
              label="Modelo"
              name="modelo"
              value={data.modelo}
              onChange={(e) => setData({ ...data, modelo: e.target.value })}
            />
            <Field
              label="Año"
              name="anio"
              type="number"
              min="1900"
              max="2100"
              value={data.anio}
              onChange={(e) => setData({ ...data, anio: e.target.value })}
            />
            <Field
              label="Color"
              name="color"
              required={false}
              value={data.color}
              onChange={(e) => setData({ ...data, color: e.target.value })}
            />
          </div>
          <div className="form-actions">
            <button className="customer-submit" disabled={sending}>
              {sending
                ? editing
                  ? "Guardando…"
                  : "Registrando…"
                : editing
                  ? "Guardar cambios"
                  : "Registrar vehículo"}
            </button>
            {editing && (
              <button
                type="button"
                className="customer-secondary"
                onClick={cancelEdit}
              >
                <X /> Cancelar edición
              </button>
            )}
          </div>
          {notice && <p className="customer-notice">{notice}</p>}
        </form>
      </section>
      <section className="customer-card customer-table">
        <div className="customer-title">
          <div>
            <Search />
            <p>CONSULTA Y CONTROL</p>
          </div>
          <h2>Vehículos registrados</h2>
          <p>
            Consulta la ficha, edítala y cambia el estado sin borrar el
            historial.
          </p>
        </div>
        <div className="form-grid">
          <label>
            Taller
            <select
              value={data.workshopId}
              onChange={selectWorkshop}
              disabled={Boolean(editing)}
            >
              <option value="">Selecciona un taller</option>
              {workshops.map((w) => (
                <option key={w.id} value={w.id}>
                  {w.nombre}
                </option>
              ))}
            </select>
          </label>
          <label>
            Buscar placa
            <input
              value={filter}
              onChange={(e) => setFilter(e.target.value.toUpperCase())}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  loadVehicles(data.workshopId, e.currentTarget.value);
                }
              }}
              placeholder="Ej. ABC-123"
            />
          </label>
        </div>
        <button
          type="button"
          className="customer-submit"
          disabled={!data.workshopId || Boolean(editing)}
          onClick={() => loadVehicles(data.workshopId)}
        >
          Consultar
        </button>
        {data.workshopId && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Placa</th>
                  <th>Vehículo</th>
                  <th>Año</th>
                  <th>Cliente</th>
                  <th>VIN</th>
                  <th>Estado</th>
                  <th>Acciones</th>
                </tr>
              </thead>
              <tbody>
                {vehicles.length ? (
                  vehicles.map((v) => (
                    <tr key={v.id}>
                      <td>{v.placa}</td>
                      <td>
                        {v.marca} {v.modelo}
                      </td>
                      <td>{v.anio}</td>
                      <td>{v.cliente}</td>
                      <td>{v.vin || "—"}</td>
                      <td>
                        <span
                          className={`status-badge ${v.estatus === "ACTIVO" ? "status-active" : "status-inactive"}`}
                        >
                          {v.estatus === "ACTIVO" ? "Activo" : "Desactivado"}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="icon-action"
                            onClick={() => startEdit(v)}
                            title={`Editar ${v.placa}`}
                          >
                            <Pencil /> Editar
                          </button>
                          <button
                            type="button"
                            className={`status-toggle ${v.estatus === "ACTIVO" ? "status-toggle-active" : "status-toggle-inactive"}`}
                            onClick={() => changeStatus(v)}
                          >
                            <Power />{" "}
                            {v.estatus === "ACTIVO" ? "Desactivar" : "Activar"}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan="7">No hay vehículos para este filtro.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </main>
  );
}
createRoot(document.getElementById("root")).render(
  <AppShell active="vehicles">
    <VehiclePage />
  </AppShell>,
);
