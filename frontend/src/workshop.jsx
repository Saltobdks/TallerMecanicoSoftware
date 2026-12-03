import React, { useState } from "react";
import { createRoot } from "react-dom/client";
import { Building2, MapPin, ShieldCheck, Store } from "lucide-react";
import "./customer.css";
import PhotoUploadDialog from "./PhotoUploadDialog";
import AppShell from "./AppShell";

const API = "http://localhost:8080/api";
const empty = {
  nombre: "",
  razonSocial: "",
  rfc: "",
  telefono: "",
  email: "",
  fotografia: "",
  calle: "",
  numero: "",
  colonia: "",
  municipio: "",
  estado: "",
  codigoPostal: "",
};
async function readBody(response) {
  const text = await response.text();
  try {
    return text ? JSON.parse(text) : {};
  } catch {
    return { message: text };
  }
}
function responseError(response, body, fallback) {
  return response.status === 401 || response.status === 403
    ? "Tu sesión no tiene autorización. Inicia sesión con una cuenta Administrador o Superadmin."
    : body.detail || body.message || fallback;
}
function App() {
  const [data, setData] = useState(empty),
    [notice, setNotice] = useState(""),
    [sending, setSending] = useState(false),
    [colonias, setColonias] = useState([]),
    [manual, setManual] = useState(false);
  const set = (e) => setData({ ...data, [e.target.name]: e.target.value });
  const lookup = async (e) => {
    const codigoPostal = e.target.value.replace(/\D/g, "").slice(0, 5);
    setData({ ...data, codigoPostal });
    if (codigoPostal.length !== 5) return;
    try {
      const r = await fetch(`${API}/addresses/postal-codes/${codigoPostal}`, {
          headers: {
            Authorization: `Bearer ${localStorage.getItem("token") || ""}`,
          },
        }),
        a = await readBody(r);
      if (!r.ok) throw Error(responseError(r, a, "CP no encontrado"));
      setColonias(a.colonias);
      setManual(false);
      setData((old) => ({
        ...old,
        codigoPostal,
        estado: a.estado,
        municipio: a.municipio,
        colonia: a.colonias.length === 1 ? a.colonias[0] : "",
      }));
    } catch (err) {
      setColonias([]);
      setManual(true);
      setNotice(
        `${err.message}. Captura Estado, Municipio y Colonia manualmente.`,
      );
    }
  };
  const submit = async (e) => {
    e.preventDefault();
    setSending(true);
    setNotice("");
    try {
      const body = {
        ...data,
        address: {
          calle: data.calle,
          numero: data.numero,
          colonia: data.colonia,
          municipio: data.municipio,
          estado: data.estado,
          codigoPostal: data.codigoPostal,
        },
      };
      const r = await fetch(`${API}/workshops`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${localStorage.getItem("token") || ""}`,
          },
          body: JSON.stringify(body),
        }),
        result = await readBody(r);
      if (!r.ok)
        throw Error(responseError(r, result, "No se pudo guardar el taller."));
      setNotice(`✓ ${result.message}`);
      setData(empty);
      setColonias([]);
    } catch (err) {
      setNotice(
        err.message === "Failed to fetch"
          ? "No se pudo conectar al API."
          : err.message,
      );
    } finally {
      setSending(false);
    }
  };
  return (
    <main className="customer-page">
      <header>
        <a href="/" className="customer-brand">
          <Building2 /> A todo <span>gas</span>
        </a>
        <span>
          <ShieldCheck /> Sólo Superadmin y Administrador
        </span>
      </header>
      <section className="customer-card">
        <div className="customer-title">
          <div>
            <Store />
            <p>TALLERES</p>
          </div>
          <h1>Administrar taller</h1>
          <p>Los RFC, correos y teléfonos se validan como únicos.</p>
        </div>
        <form onSubmit={submit}>
          <fieldset>
            <legend>Datos del negocio</legend>
            <div className="form-grid">
              <Input
                label="Nombre del taller"
                name="nombre"
                value={data.nombre}
                onChange={set}
              />
              <Input
                label="Razón social"
                name="razonSocial"
                value={data.razonSocial}
                onChange={set}
              />
              <Input
                label="RFC"
                name="rfc"
                value={data.rfc}
                onChange={set}
                pattern="(?:[A-Za-zÑ&ñ]{3}|[A-Za-zÑ&ñ]{4})[0-9]{6}[A-Za-z0-9]{3}"
                hint="12 o 13 caracteres, incluida homoclave"
              />
              <Input
                label="Teléfono"
                name="telefono"
                value={data.telefono}
                onChange={set}
                pattern="[0-9]{10}"
                inputMode="numeric"
                hint="10 dígitos"
              />
              <Input
                label="Email de contacto"
                type="email"
                name="email"
                value={data.email}
                onChange={set}
              />
              <PhotoUploadDialog
                onPhotoChange={(fotografia) => setData({ ...data, fotografia })}
              />
            </div>
          </fieldset>
          <fieldset>
            <legend>
              <MapPin /> Dirección
            </legend>
            <div className="form-grid">
              <Input
                label="Código postal"
                name="codigoPostal"
                value={data.codigoPostal}
                onChange={lookup}
                pattern="[0-9]{5}"
                inputMode="numeric"
                hint="Autocompleta Estado y Municipio"
              />
              <Input label="País" value="México" readOnly />
              <Input
                label="Estado"
                name="estado"
                value={data.estado}
                onChange={set}
              />
              <Input
                label="Municipio / Localidad"
                name="municipio"
                value={data.municipio}
                onChange={set}
              />
              <label>
                Colonia
                <select
                  required
                  value={data.colonia}
                  onChange={(e) => {
                    if (e.target.value === "manual") {
                      setManual(true);
                      setData({ ...data, colonia: "" });
                    } else set(e);
                  }}
                  name="colonia"
                >
                  <option value="">Selecciona una colonia</option>
                  {colonias.map((x) => (
                    <option key={x}>{x}</option>
                  ))}
                  <option value="manual">Capturar manualmente</option>
                </select>
              </label>
              {manual && (
                <Input
                  label="Colonia manual"
                  name="colonia"
                  value={data.colonia}
                  onChange={set}
                />
              )}
              <Input
                label="Calle"
                name="calle"
                value={data.calle}
                onChange={set}
              />
              <Input
                label="Número"
                name="numero"
                value={data.numero}
                onChange={set}
              />
            </div>
          </fieldset>
          <button className="customer-submit" disabled={sending}>
            {sending ? "Guardando…" : "Guardar taller"}
          </button>
          {notice && <p className="customer-notice">{notice}</p>}
        </form>
      </section>
    </main>
  );
}
function Input({ label, hint, required = true, ...props }) {
  return (
    <label>
      {label}
      {hint && <small>{hint}</small>}
      <input required={required} {...props} />
    </label>
  );
}
createRoot(document.getElementById("root")).render(
  <AppShell active="workshops">
    <App />
  </AppShell>,
);
