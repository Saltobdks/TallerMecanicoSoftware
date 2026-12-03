import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import {
  ClipboardList,
  FileText,
  Send,
  Download,
  Plus,
  X,
  FileX2,
  ListChecks,
} from "lucide-react";
import AppShell from "./AppShell";
import { currentSession } from "./session";
import "./customer.css";
const API = "http://localhost:8080/api";
const empty = {
  workshopId: "",
  customerId: "",
  vehicleId: "",
  odometer: "",
  fuelLevel: "",
  complaint: "",
  receptionNotes: "",
  evidence: [],
};
const rights = {
  reception: [
    "SUPERADMIN",
    "ADMINISTRADOR",
    "GERENTE",
    "ASESOR_SERVICIO",
    "SECRETARIA",
  ],
  advisor: ["SUPERADMIN", "ADMINISTRADOR", "GERENTE", "ASESOR_SERVICIO"],
  admin: ["SUPERADMIN", "ADMINISTRADOR"],
  technician: ["MECANICO"],
};
const auth = () => ({
  Authorization: `Bearer ${localStorage.getItem("token") || ""}`,
});
async function parse(r) {
  const text = await r.text();
  try {
    return text ? JSON.parse(text) : {};
  } catch {
    return { message: text };
  }
}
const msg = (x) =>
  x.detail || x.message || "No fue posible completar la operación.";
function Field({ label, ...props }) {
  return (
    <label>
      {label}
      <input {...props} />
    </label>
  );
}
function QuoteForm({ complaint, save, close }) {
  const [technicalDiagnosis, setDiagnosis] = useState(""),
    [notes, setNotes] = useState(""),
    [items, setItems] = useState([
      { type: "PIEZA", description: "", quantity: 1, unitPrice: "" },
    ]);
  const edit = (i, key, value) =>
    setItems(
      items.map((item, index) =>
        index === i ? { ...item, [key]: value } : item,
      ),
    );
  const total = items.reduce(
    (sum, item) =>
      sum + Number(item.quantity || 0) * Number(item.unitPrice || 0),
    0,
  );
  return (
    <form
      className="quote-form"
      onSubmit={(e) => {
        e.preventDefault();
        save({
          technicalDiagnosis,
          notes,
          items: items.map((item) => ({
            ...item,
            quantity: Number(item.quantity),
            unitPrice: Number(item.unitPrice),
          })),
        });
      }}
    >
      <h3>Cotización para el cliente</h3>
      <p className="quote-complaint">
        <b>Falla reportada:</b> {complaint}
      </p>
      <label>
        Diagnóstico técnico
        <textarea
          required
          maxLength="1500"
          value={technicalDiagnosis}
          placeholder="Ej. Pastillas delanteras desgastadas; se recomienda reemplazo."
          onChange={(e) => setDiagnosis(e.target.value)}
        />
      </label>
      <h4>Conceptos cotizados</h4>
      {items.map((item, index) => (
        <div className="quote-line" key={index}>
          <select
            value={item.type}
            onChange={(e) => edit(index, "type", e.target.value)}
          >
            <option value="PIEZA">Pieza de reemplazo</option>
            <option value="MANO_DE_OBRA">Mano de obra</option>
            <option value="SERVICIO">Servicio</option>
          </select>
          <input
            required
            placeholder="Ej. Pastillas de freno delanteras"
            value={item.description}
            onChange={(e) => edit(index, "description", e.target.value)}
          />
          <input
            required
            type="number"
            min="0.01"
            step="0.01"
            placeholder="Cant."
            value={item.quantity}
            onChange={(e) => edit(index, "quantity", e.target.value)}
          />
          <input
            required
            type="number"
            min="0"
            step="0.01"
            placeholder="Precio"
            value={item.unitPrice}
            onChange={(e) => edit(index, "unitPrice", e.target.value)}
          />
          {items.length > 1 && (
            <button
              type="button"
              className="customer-secondary"
              onClick={() => setItems(items.filter((_, i) => i !== index))}
            >
              Quitar
            </button>
          )}
        </div>
      ))}
      <div className="form-actions">
        <button
          type="button"
          className="customer-secondary"
          onClick={() =>
            setItems([
              ...items,
              { type: "PIEZA", description: "", quantity: 1, unitPrice: "" },
            ])
          }
        >
          <Plus /> Agregar concepto
        </button>
        <b className="quote-total">Subtotal: ${total.toFixed(2)}</b>
      </div>
      <label>
        Notas para el cliente
        <textarea
          maxLength="1000"
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
        />
      </label>
      <div className="form-actions">
        <button className="customer-submit">Guardar cotización</button>
        <button type="button" className="customer-secondary" onClick={close}>
          Cancelar
        </button>
      </div>
    </form>
  );
}
const checkpoints = ["Frenos", "Bolsas de aire", "Niveles de aceite", "Luces", "Rotación de llantas", "Filtro de aire", "Batería", "Refrigerante", "Suspensión", "Escáner básico"];
function ChecklistForm({ save, close }) {
  const [items, setItems] = useState(checkpoints.map((checkpoint) => ({ checkpoint, result: "CORRECTO", finding: "Sin anomalías detectadas.", recommendation: "", evidence: "" })));
  const update = (index, key, value) => setItems(items.map((item, i) => i === index ? { ...item, [key]: value } : item));
  const image = (index, file) => {
    if (!file) return;
    if (!["image/jpeg", "image/png"].includes(file.type) || file.size > 3 * 1024 * 1024) return window.alert("La evidencia debe ser JPG/PNG y máximo 3 MB.");
    const reader = new FileReader(); reader.onload = () => update(index, "evidence", reader.result); reader.readAsDataURL(file);
  };
  return <form className="quote-form" onSubmit={(event) => { event.preventDefault(); save({ items }); }}>
    <h3><ListChecks /> Checklist técnico</h3><p className="quote-complaint">Completa inspección, hallazgos y servicios recomendados.</p>
    {items.map((item, index) => <div className="checklist-line" key={item.checkpoint}>
      <b>{item.checkpoint}</b><select value={item.result} onChange={(e) => update(index, "result", e.target.value)}><option value="CORRECTO">Correcto</option><option value="ATENCION">Requiere atención</option><option value="NO_APLICA">No aplica</option></select>
      <textarea required maxLength="1000" value={item.finding} placeholder="Hallazgo" onChange={(e) => update(index, "finding", e.target.value)} />
      <textarea maxLength="1000" value={item.recommendation} placeholder="Servicio recomendado" onChange={(e) => update(index, "recommendation", e.target.value)} />
      <label>Evidencia JPG/PNG<input type="file" accept="image/jpeg,image/png" onChange={(e) => image(index, e.target.files?.[0])} /></label>{item.evidence && <small>✓ Imagen lista</small>}
    </div>)}
    <div className="form-actions"><button className="customer-submit">Guardar checklist</button><button type="button" className="customer-secondary" onClick={close}>Cancelar</button></div>
  </form>;
}
function Orders() {
  const session = currentSession(),
    [form, setForm] = useState(empty),
    [workshops, setWorkshops] = useState([]),
    [customers, setCustomers] = useState([]),
    [vehicles, setVehicles] = useState([]),
    [orders, setOrders] = useState([]),
    [selected, setSelected] = useState(null),
    [assignees, setAssignees] = useState([]),
    [notice, setNotice] = useState(""),
    [page, setPage] = useState(0),
    [pages, setPages] = useState(0),
    [status, setStatus] = useState(""),
    [quoteOpen, setQuoteOpen] = useState(false),
    [checklistOpen, setChecklistOpen] = useState(false);
  const can = (key) => rights[key].includes(session?.role);
  useEffect(() => {
    fetch(`${API}/workshops`, { headers: auth() })
      .then(parse)
      .then((data) => setWorkshops(Array.isArray(data) ? data : []));
  }, []);
  const list = async (target) => {
    if (!form.workshopId) {
      setNotice("Selecciona un taller antes de consultar.");
      return;
    }
    try {
      const q = new URLSearchParams({
        workshopId: form.workshopId,
        page: String(target ?? page),
        size: "10",
      });
      if (status) q.set("status", status);
      const r = await fetch(`${API}/repair-orders?${q}`, { headers: auth() }),
        data = await parse(r);
      if (!r.ok) throw Error(msg(data));
      setOrders(data.content || []);
      setPage(data.page || 0);
      setPages(data.totalPages || 0);
      setNotice(
        (data.content || []).length
          ? `✓ ${data.totalElements} orden(es) encontrada(s).`
          : "No hay órdenes con los filtros seleccionados.",
      );
    } catch (e) {
      setNotice(e.message);
    }
  };
  const workshop = async (id) => {
    setForm({ ...empty, workshopId: id });
    setOrders([]);
    if (!id) return;
    const r = await fetch(
        `${API}/customers?workshopId=${id}&page=0&size=10&direction=ASC`,
        { headers: auth() },
      ),
      data = await parse(r);
    setCustomers(data.content || []);
  };
  const customer = async (id) => {
    setForm((data) => ({ ...data, customerId: id, vehicleId: "" }));
    if (!id) return;
    const r = await fetch(`${API}/vehicles?workshopId=${form.workshopId}`, {
        headers: auth(),
      }),
      data = await parse(r);
    setVehicles(
      (Array.isArray(data) ? data : []).filter(
        (v) => String(v.customerId) === id && v.estatus === "ACTIVO",
      ),
    );
  };
  const open = async (order) => {
    try {
      const r = await fetch(
          `${API}/repair-orders/${order.id}?workshopId=${form.workshopId}`,
          { headers: auth() },
        ),
        data = await parse(r);
      if (!r.ok) throw Error(msg(data));
      setSelected(data);
      setQuoteOpen(false);
      setChecklistOpen(false);
      if (can("advisor")) {
        const a = await fetch(
            `${API}/repair-orders/assignees?workshopId=${form.workshopId}`,
            { headers: auth() },
          ),
          users = await parse(a);
        if (a.ok) setAssignees(users);
      }
    } catch (e) {
      setNotice(e.message);
    }
  };
  const action = async (path, method = "PATCH", body) => {
    try {
      const r = await fetch(
          `${API}/repair-orders/${selected.id}/${path}?workshopId=${form.workshopId}`,
          {
            method,
            headers: { ...auth(), "Content-Type": "application/json" },
            body: body ? JSON.stringify(body) : undefined,
          },
        ),
        data = await parse(r);
      if (!r.ok) throw Error(msg(data));
      setNotice(`✓ ${data.message}`);
      await open(selected);
      list();
      return true;
    } catch (e) {
      setNotice(e.message);
      return false;
    }
  };
  const evidence = async (files) => {
    const fs = [...files];
    if (!fs.length) return;
    const bad = fs.find(
      (f) =>
        !["image/jpeg", "image/png"].includes(f.type) ||
        f.size > 3 * 1024 * 1024,
    );
    if (bad)
      return setNotice(
        "Cada evidencia debe ser JPG o PNG y pesar como máximo 3 MB.",
      );
    try {
      const images = await Promise.all(
        fs.map(
          (f) =>
            new Promise((ok, fail) => {
              const reader = new FileReader();
              reader.onload = () => ok(reader.result);
              reader.onerror = fail;
              reader.readAsDataURL(f);
            }),
        ),
      );
      if (selected) {
        for (const image of images)
          if (!(await action("evidence", "POST", { image }))) return;
      } else
        setForm((data) => ({
          ...data,
          evidence: [...data.evidence, ...images].slice(0, 4),
        }));
    } catch {
      setNotice("No fue posible leer la imagen seleccionada.");
    }
  };
  const create = async (e) => {
    e.preventDefault();
    try {
      const r = await fetch(`${API}/repair-orders`, {
          method: "POST",
          headers: { ...auth(), "Content-Type": "application/json" },
          body: JSON.stringify({
            ...form,
            workshopId: Number(form.workshopId),
            customerId: Number(form.customerId),
            vehicleId: Number(form.vehicleId),
            odometer: Number(form.odometer),
            evidence: form.evidence.map((image) => ({ image })),
          }),
        }),
        data = await parse(r);
      if (!r.ok) throw Error(msg(data));
      setNotice(`✓ ${data.message} Folio: ${data.folio}`);
      setForm({ ...empty, workshopId: form.workshopId });
      list(0);
    } catch (e) {
      setNotice(e.message);
    }
  };
  const pdf = async (kind = "quotation", quotationId = "") => {
    // Abrimos la pestaña durante el clic; así no se bloquea al terminar fetch.
    const viewer = window.open("", "_blank");
    try {
      const r = await fetch(
        `${API}/repair-orders/${selected.id}/${kind}.pdf?workshopId=${form.workshopId}${quotationId ? `&quotationId=${quotationId}` : ""}`,
        { headers: auth() },
      );
      if (!r.ok) throw Error(msg(await parse(r)));
      const url = URL.createObjectURL(await r.blob());
      if (viewer) {
        viewer.location.href = url;
      } else {
        // Alternativa si el navegador bloquea pestañas nuevas: se muestra aquí.
        window.location.assign(url);
      }
      window.setTimeout(() => URL.revokeObjectURL(url), 60000);
      setNotice("✓ Se abrió el PDF. Usa el icono de descarga del visor para guardarlo.");
    } catch (e) {
      viewer?.close();
      setNotice(e.message);
    }
  };
  return (
    <main className="customer-page">
      <header>
        <span className="customer-brand">
          <ClipboardList />
          A todo <span>gas</span>
        </span>
        <span>Fase 2 · Órdenes de reparación</span>
      </header>
      <section className="customer-card">
        <div className="customer-title">
          <div>
            <ClipboardList />
            <p>UC-OR-01</p>
          </div>
          <h1>Órdenes de reparación</h1>
          <p>Recepción, diagnóstico y cotización del vehículo.</p>
        </div>
        <div className="form-grid">
          <label>
            Taller
            <select
              value={form.workshopId}
              onChange={(e) => workshop(e.target.value)}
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
            Estado
            <select value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">Todos</option>
              <option value="RECIBIDA">Recibida</option>
              <option value="EN_DIAGNOSTICO">En diagnóstico</option>
              <option value="TERMINADA">Terminada</option>
              <option value="CANCELADA">Cancelada</option>
            </select>
          </label>
        </div>
        <div className="form-actions">
          <button
            type="button"
            className="customer-submit"
            disabled={!form.workshopId}
            onClick={() => list(0)}
          >
            Consultar órdenes
          </button>
        </div>
        {can("reception") && (
          <form onSubmit={create}>
            <fieldset>
              <legend>Registrar recepción</legend>
              <div className="form-grid">
                <label>
                  Cliente
                  <select
                    required
                    value={form.customerId}
                    onChange={(e) => customer(e.target.value)}
                  >
                    <option value="">Selecciona un cliente</option>
                    {customers.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.nombreCompleto}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Vehículo
                  <select
                    required
                    value={form.vehicleId}
                    onChange={(e) =>
                      setForm({ ...form, vehicleId: e.target.value })
                    }
                  >
                    <option value="">Selecciona un vehículo activo</option>
                    {vehicles.map((v) => (
                      <option key={v.id} value={v.id}>
                        {v.placa} · {v.marca} {v.modelo}
                      </option>
                    ))}
                  </select>
                </label>
                <Field
                  required
                  label="Kilometraje"
                  type="number"
                  min="0"
                  value={form.odometer}
                  onChange={(e) =>
                    setForm({ ...form, odometer: e.target.value })
                  }
                />
                <Field
                  label="Combustible"
                  value={form.fuelLevel}
                  onChange={(e) =>
                    setForm({ ...form, fuelLevel: e.target.value })
                  }
                />
                <label>
                  Falla reportada
                  <textarea
                    required
                    value={form.complaint}
                    onChange={(e) =>
                      setForm({ ...form, complaint: e.target.value })
                    }
                  />
                </label>
                <label>
                  Notas de recepción
                  <textarea
                    value={form.receptionNotes}
                    onChange={(e) =>
                      setForm({ ...form, receptionNotes: e.target.value })
                    }
                  />
                </label>
                <label className="evidence-picker">
                  Evidencia de recepción (JPG o PNG, máximo 3 MB por imagen)
                  <input
                    type="file"
                    accept="image/jpeg,image/png"
                    multiple
                    onChange={(e) => evidence(e.target.files)}
                  />
                  <small>{form.evidence.length}/4 imágenes seleccionadas</small>
                </label>
              </div>
              <button className="customer-submit">Registrar orden</button>
            </fieldset>
          </form>
        )}
        {notice && <p className="customer-notice">{notice}</p>}
      </section>
      <section className="customer-card customer-table">
        <div className="customer-title">
          <div>
            <FileText />
            <p>SEGUIMIENTO</p>
          </div>
          <h2>Órdenes del taller</h2>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Folio</th>
                <th>Cliente / vehículo</th>
                <th>Estado</th>
                <th>Responsable</th>
                <th>Falla</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {orders.length ? (
                orders.map((order) => (
                  <tr key={order.id}>
                    <td>{order.folio}</td>
                    <td>
                      {order.customer}
                      <br />
                      <small>
                        {order.plate} · {order.vehicle}
                      </small>
                    </td>
                    <td>
                      <span
                        className={`status-badge ${order.status === "CANCELADA" ? "status-inactive" : "status-active"}`}
                      >
                        {order.status.replace("_", " ")}
                      </span>
                    </td>
                    <td>{order.assignee || "Sin asignar"}</td>
                    <td>{order.complaint}</td>
                    <td>
                      <button
                        className="icon-action"
                        onClick={() => open(order)}
                      >
                        Ver
                      </button>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="6">
                    Selecciona un taller y consulta las órdenes.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        {pages > 1 && (
          <div className="form-actions">
            <button
              className="customer-secondary"
              disabled={page === 0}
              onClick={() => list(page - 1)}
            >
              Anterior
            </button>
            <span>
              Página {page + 1} de {pages}
            </span>
            <button
              className="customer-secondary"
              disabled={page + 1 >= pages}
              onClick={() => list(page + 1)}
            >
              Siguiente
            </button>
          </div>
        )}
      </section>
      {selected && (
        <section className="photo-backdrop">
          <div className="photo-dialog order-dialog">
            <button className="photo-close" onClick={() => setSelected(null)}>
              <X />
            </button>
            <h2>{selected.folio}</h2>
            <p>
              {selected.customer.name} · {selected.vehicle.plate} ·{" "}
              {selected.status.replace("_", " ")}
            </p>
            <p className="quote-complaint">
              <b>Falla reportada:</b> {selected.complaint}
            </p>
            {can("reception") && !["CANCELADA", "TERMINADA"].includes(selected.status) && (
              <label className="evidence-picker">
                Adjuntar evidencia (JPG o PNG, máximo 3 MB)
                <input
                  type="file"
                  accept="image/jpeg,image/png"
                  multiple
                  onChange={(e) => evidence(e.target.files)}
                />
              </label>
            )}
            {selected.evidence?.length > 0 && (
              <div className="evidence-grid">
                <h3>Evidencia adjunta</h3>
                <div>
                  {selected.evidence.map((item, index) => (
                    <a
                      key={item.id}
                      href={item.image}
                      download={`evidencia-${selected.folio}-${index + 1}.jpg`}
                      title="Abrir o descargar evidencia"
                    >
                      <img
                        src={item.image}
                        alt={`Evidencia ${index + 1} de la orden`}
                      />
                    </a>
                  ))}
                </div>
              </div>
            )}
            {can("advisor") && !["CANCELADA", "TERMINADA"].includes(selected.status) && (
              <div className="form-actions order-actions">
                <select
                  value={selected.assignee?.id || ""}
                  onChange={(e) =>
                    e.target.value &&
                    action("assignee", "PATCH", {
                      assigneeId: Number(e.target.value),
                    })
                  }
                >
                  <option value="">Asignar técnico</option>
                  {assignees.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.name}
                    </option>
                  ))}
                </select>
                <button
                  className="icon-action"
                  disabled={
                    !selected.assignee || selected.status === "EN_DIAGNOSTICO"
                  }
                  onClick={() => action("diagnosis")}
                >
                  <Send /> Entregar a diagnóstico
                </button>
              </div>
            )}
            {["EN_DIAGNOSTICO", "TERMINADA"].includes(selected.status) && (
              <div className="form-actions">
                {can("technician") && selected.status === "EN_DIAGNOSTICO" && <button type="button" className="icon-action" onClick={() => setChecklistOpen(true)}><ListChecks /> Completar checklist</button>}
                {selected.checklists?.length > 0 && <button type="button" className="icon-action" onClick={() => pdf("checklist")}><Download /> PDF checklist</button>}
                {selected.status === "EN_DIAGNOSTICO" && <button type="button" className="icon-action" onClick={() => setQuoteOpen(true)}><Plus /> Registrar cotización</button>}
                {selected.quotations?.length > 0 && <button type="button" className="icon-action" onClick={() => pdf("quotation", selected.quotations[0].id)}><Download /> PDF cotización</button>}
              </div>
            )}
            {checklistOpen && <ChecklistForm save={async (data) => { if (await action("checklist", "POST", data)) setChecklistOpen(false); }} close={() => setChecklistOpen(false)} />}
            {quoteOpen && (
              <QuoteForm
                complaint={selected.complaint}
                save={async (data) => {
                  if (await action("quotation", "POST", data))
                    setQuoteOpen(false);
                }}
                close={() => setQuoteOpen(false)}
              />
            )}{" "}
            {selected.quotations?.length > 0 && <section className="quote-history"><h3>Cotizaciones y respuesta del cliente</h3>{selected.quotations.map((quotation) => <article key={quotation.id}><b>Versión {quotation.version} · ${quotation.total}</b><span className="status-badge">{quotation.decision}</span><button type="button" className="icon-action" onClick={() => pdf("quotation", quotation.id)}><Download /> PDF</button>{can("technician") && quotation.decision === "PENDIENTE" && <><button type="button" className="customer-secondary" onClick={() => action(`quotations/${quotation.id}/decision`, "PATCH", { decision: "AUTORIZADA", channel: window.prompt("Canal externo (teléfono, WhatsApp, presencial):", "Teléfono") || "Teléfono", note: window.prompt("Nota opcional:") || "" })}>Autorizar</button><button type="button" className="customer-secondary" onClick={() => action(`quotations/${quotation.id}/decision`, "PATCH", { decision: "RECHAZADA", channel: window.prompt("Canal externo (teléfono, WhatsApp, presencial):", "Teléfono") || "Teléfono", note: window.prompt("Motivo o nota:") || "" })}>Rechazar</button></>} {quotation.decision !== "PENDIENTE" && <small>{quotation.decisionChannel} · {quotation.decisionNote || "Sin nota"}</small>}</article>)}</section>}
            {selected.localMail?.length > 0 && <section className="quote-history"><h3>Avisos enviados al cliente (buzón local)</h3>{selected.localMail.map((mail) => <article key={mail.id}><b>{mail.subject}</b><small>Para: {mail.recipient} · Adjuntos: {mail.attachments}</small><p>{mail.body}</p></article>)}</section>}
            {can("admin") && !["CANCELADA", "TERMINADA"].includes(selected.status) && (
              <button
                className="status-toggle status-toggle-active"
                onClick={() => {
                  const reason = window.prompt(
                    "Motivo obligatorio de cancelación:",
                  );
                  if (reason) action("cancel", "PATCH", { reason });
                }}
              >
                <FileX2 /> Cancelar orden
              </button>
            )}
            <h3>Auditoría</h3>
            <ul className="order-history">
              {selected.audit.map((a) => (
                <li key={a.id}>
                  <b>{a.action}</b> · {a.detail}
                </li>
              ))}
            </ul>
          </div>
        </section>
      )}
    </main>
  );
}
createRoot(document.getElementById("root")).render(
  <AppShell active="orders">
    <Orders />
  </AppShell>,
);
