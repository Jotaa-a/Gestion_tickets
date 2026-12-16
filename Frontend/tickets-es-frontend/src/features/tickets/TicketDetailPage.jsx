import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, Send, Download, Paperclip, Upload } from 'lucide-react';
import { ticketService, ESTADOS_TICKET } from './ticketService';
import { areaService } from '../areas/areaService';
import { useAuth } from '../../auth/AuthContext';
import TicketQuickActions from './TicketQuickActions';

function leerTexto(valor, fallback = '—') {
  if (valor === null || valor === undefined) return fallback;
  if (typeof valor === 'string' || typeof valor === 'number') return String(valor);
  if (typeof valor === 'object') {
    return (
      valor.nombre ??
      valor.usuarioNombre ??
      valor.titulo ??
      valor.email ??
      valor.codigo ??
      fallback
    );
  }
  return fallback;
}

const BADGE_ESTADO = {
  PENDIENTE: 'bg-amber-50 text-amber-800 border-amber-200',
  ASIGNADO: 'bg-sky-50 text-sky-800 border-sky-200',
  EN_PROGRESO: 'bg-blue-50 text-blue-900 border-blue-200',
  RESUELTO: 'bg-[#8CC63F]/25 text-emerald-950 border-[#8CC63F]/60',
  CERRADO: 'bg-slate-100 text-slate-700 border-slate-200',
  CANCELADO: 'bg-rose-50 text-rose-700 border-rose-200',
};

export default function TicketDetailPage() {
  const { id } = useParams();
  const { user, isAdmin } = useAuth();

  const [ticket, setTicket] = useState(null);
  const [comentarios, setComentarios] = useState([]);
  const [adjuntos, setAdjuntos] = useState([]);
  const [miembros, setMiembros] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [actionError, setActionError] = useState(null);
  const [actionMessage, setActionMessage] = useState('');

  // Flujo guiado / cambio de estado
  const [notaEstado, setNotaEstado] = useState('');
  const [cambiandoEstado, setCambiandoEstado] = useState(false);

  // AsignarTicketRequest
  const [asignadoId, setAsignadoId] = useState('');
  const [fechaProgramada, setFechaProgramada] = useState(() =>
    new Date().toISOString().slice(0, 10)
  );
  const [horaProgramada, setHoraProgramada] = useState('09:00');
  const [duracionMinutos, setDuracionMinutos] = useState(60);
  const [instrucciones, setInstrucciones] = useState('');
  const [guardandoAsignacion, setGuardandoAsignacion] = useState(false);

  // ReasignarTicketRequest
  const [nuevoEncargado, setNuevoEncargado] = useState('');
  const [motivoReasignacion, setMotivoReasignacion] = useState('');
  const [guardandoReasignacion, setGuardandoReasignacion] = useState(false);

  // Comentarios y adjuntos
  const [comentarioTexto, setComentarioTexto] = useState('');
  const [enviandoComentario, setEnviandoComentario] = useState(false);
  const [subiendoAdjunto, setSubiendoAdjunto] = useState(false);

  const cargarTodo = async () => {
    setLoading(true);
    setError(null);
    try {
      const detalle = await ticketService.obtenerPorId(id);
      setTicket(detalle);

      try {
        const comms = await ticketService.listarComentarios(id);
        setComentarios(comms);
      } catch {
        setComentarios([]);
      }

      try {
        const files = await ticketService.listarAdjuntos(id);
        setAdjuntos(files);
      } catch {
        setAdjuntos(Array.isArray(detalle?.adjuntos) ? detalle.adjuntos : []);
      }

      try {
        const listaMiembros = await areaService.listarMiembros();
        setMiembros(listaMiembros);
      } catch {
        setMiembros([]);
      }
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarTodo();
  }, [id]);

  // Variables derivadas declaradas antes de las reglas de permisos y visibilidad
  const areaTicketId = ticket?.area?.id ?? ticket?.areaId ?? null;
  const estadoActual = ticket?.estado ?? 'PENDIENTE';

  const esEncargadoArea = miembros.some((m) => {
    const mAreaId = m.area?.id ?? m.areaId;
    const mUserId = m.usuario?.id ?? m.usuarioId;
    const rolArea = String(m.rolArea ?? m.rol ?? '').toUpperCase();
    const esEncargado =
      m.esEncargado === true || m.encargado === true || rolArea === 'ENCARGADO';

    return (
      user?.id != null &&
      areaTicketId != null &&
      Number(mUserId) === Number(user.id) &&
      Number(mAreaId) === Number(areaTicketId) &&
      esEncargado
    );
  });

  const puedeGestionarAsignacion = Boolean(isAdmin) || esEncargadoArea;
  const mostrarAsignar = puedeGestionarAsignacion && estadoActual === 'PENDIENTE';
  const mostrarReasignar =
    puedeGestionarAsignacion && ['ASIGNADO', 'EN_PROGRESO'].includes(estadoActual);

  const asignadoUsuarioId = ticket?.asignadoA?.id ?? null;
  const esAsignado =
    user?.id != null &&
    asignadoUsuarioId != null &&
    Number(user.id) === Number(asignadoUsuarioId);
  const puedeOperarFlujo = esAsignado || Boolean(isAdmin);

  // Identifica si el ticket fue creado por el usuario autenticado
  const creadorId =
    ticket?.solicitante?.id ??
    ticket?.solicitanteId ??
    ticket?.creadoPor?.id ??
    ticket?.creadoPorId ??
    null;
  const esCreadoPorMi =
    user?.id != null && creadorId != null && Number(creadorId) === Number(user.id);

  // Filtrar miembros del área del ticket si viene area.id
  const miembrosFiltrados = areaTicketId
    ? miembros.filter((m) => (m.area?.id ?? m.areaId) === areaTicketId)
    : miembros;
  const opcionesMiembros = miembrosFiltrados.length > 0 ? miembrosFiltrados : miembros;

  const avanzarEstado = async (estadoDestino, etiquetaAccion) => {
    setActionError(null);
    setActionMessage('');
    setCambiandoEstado(true);
    try {
      const actualizado = await ticketService.cambiarEstado(id, {
        estado: estadoDestino,
        comentario: notaEstado.trim() || null,
      });
      setTicket(actualizado);
      setNotaEstado('');
      setActionMessage(`Estado actualizado a ${estadoDestino} (${etiquetaAccion}).`);
    } catch (err) {
      setActionError(err);
    } finally {
      setCambiandoEstado(false);
    }
  };

  const handleAsignar = async (e) => {
    e.preventDefault();
    if (!asignadoId) return;
    setActionError(null);
    setActionMessage('');
    setGuardandoAsignacion(true);
    try {
      const actualizado = await ticketService.asignar(id, {
        asignadoId: Number(asignadoId),
        fechaProgramada,
        horaProgramada,
        duracionMinutos: Number(duracionMinutos),
        instrucciones: instrucciones.trim() || null,
      });
      setTicket(actualizado);
      setInstrucciones('');
      setActionMessage('Ticket asignado correctamente.');
    } catch (err) {
      setActionError(err);
    } finally {
      setGuardandoAsignacion(false);
    }
  };

  const handleReasignar = async (e) => {
    e.preventDefault();
    if (!nuevoEncargado) return;
    setActionError(null);
    setActionMessage('');
    setGuardandoReasignacion(true);
    try {
      const actualizado = await ticketService.reasignar(id, {
        nuevoEncargado: Number(nuevoEncargado),
        motivo: motivoReasignacion.trim() || null,
      });
      setTicket(actualizado);
      setMotivoReasignacion('');
      setActionMessage('Ticket reasignado correctamente.');
    } catch (err) {
      setActionError(err);
    } finally {
      setGuardandoReasignacion(false);
    }
  };

  const handleAgregarComentario = async (e) => {
    e.preventDefault();
    if (!comentarioTexto.trim()) return;
    setActionError(null);
    setActionMessage('');
    setEnviandoComentario(true);
    try {
      await ticketService.agregarComentario(id, { contenido: comentarioTexto.trim() });
      setComentarioTexto('');
      const comms = await ticketService.listarComentarios(id);
      setComentarios(comms);
      setActionMessage('Comentario agregado.');
    } catch (err) {
      setActionError(err);
    } finally {
      setEnviandoComentario(false);
    }
  };

  const handleSubirAdjunto = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setActionError(null);
    setActionMessage('');
    setSubiendoAdjunto(true);
    try {
      await ticketService.subirAdjunto(id, file);
      const files = await ticketService.listarAdjuntos(id);
      setAdjuntos(files);
      setActionMessage('Archivo adjunto subido correctamente.');
    } catch (err) {
      setActionError(err);
    } finally {
      setSubiendoAdjunto(false);
      e.target.value = '';
    }
  };

  const handleDescargar = async (adj) => {
    setActionError(null);
    try {
      const adjId = adj.id ?? adj.adjuntoId;
      const nombre =
        adj.nombreOriginal ?? adj.nombreArchivo ?? adj.nombre ?? `adjunto-${adjId}`;
      await ticketService.descargarAdjunto(id, adjId, nombre);
    } catch (err) {
      setActionError(err);
    }
  };

  if (loading) {
    return (
      <div className="bg-white border border-slate-200 rounded-xl p-8 text-center text-sm text-slate-500">
        Cargando detalle del ticket #{id}...
      </div>
    );
  }

  if (error) {
    return (
      <div className="space-y-4">
        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-xs font-medium text-[#0B3B70] hover:underline"
        >
          <ArrowLeft className="w-4 h-4" />
          Volver al Dashboard
        </Link>
        <div className="p-5 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-sm">
          <p className="font-bold">{error.title}</p>
          <p className="mt-1">{error.detail}</p>
        </div>
      </div>
    );
  }

  if (!ticket) return null;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-xs font-semibold text-[#0B3B70] hover:underline"
        >
          <ArrowLeft className="w-4 h-4" />
          Volver a la lista
        </Link>
        <span className="text-xs font-mono text-slate-500">
          {leerTexto(ticket.codigo, `#${ticket.id}`)}
        </span>
      </div>

      {actionMessage && (
        <div className="p-3 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium">
          {actionMessage}
        </div>
      )}

      {actionError && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs">
          <p className="font-bold">{actionError.title}</p>
          <p className="mt-1">{actionError.detail}</p>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Columna izquierda (2/3): Detalle, adjuntos y comentarios */}
        <div className="lg:col-span-2 space-y-6">
          <div className="bg-white border border-slate-200 rounded-xl p-6 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-xl font-bold text-[#0B3B70]">
                  {leerTexto(ticket.titulo ?? ticket.asunto, `Ticket #${ticket.id}`)}
                </h1>
                {esCreadoPorMi && (
                  <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-indigo-50 text-indigo-700 border border-indigo-200">
                    Creado por mí
                  </span>
                )}
              </div>
              <span
                className={`px-3 py-1 rounded-full text-xs font-semibold border ${
                  BADGE_ESTADO[estadoActual] ??
                  'bg-blue-50 text-[#0B3B70] border-blue-200'
                }`}
              >
                {leerTexto(estadoActual)}
              </span>
            </div>

            <p className="text-sm text-slate-700 whitespace-pre-line">
              {leerTexto(ticket.descripcion, 'Sin descripción.')}
            </p>

            {/* Adjuntos */}
            <div className="pt-4 border-t border-slate-100 space-y-2">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500 flex items-center gap-1.5">
                  <Paperclip className="w-3.5 h-3.5" />
                  Archivos adjuntos ({adjuntos.length})
                </h3>
                <label className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium text-[#0B3B70] bg-blue-50 hover:bg-blue-100 cursor-pointer">
                  <Upload className="w-3.5 h-3.5" />
                  {subiendoAdjunto ? 'Subiendo...' : 'Subir archivo'}
                  <input
                    type="file"
                    disabled={subiendoAdjunto}
                    onChange={handleSubirAdjunto}
                    className="hidden"
                  />
                </label>
              </div>

              {adjuntos.length > 0 && (
                <div className="flex flex-wrap gap-2">
                  {adjuntos.map((adj, idx) => {
                    const adjId = adj.id ?? adj.adjuntoId ?? idx;
                    const nombre =
                      adj.nombreOriginal ??
                      adj.nombreArchivo ??
                      adj.nombre ??
                      `Adjunto ${idx + 1}`;
                    return (
                      <button
                        key={adjId}
                        type="button"
                        onClick={() => handleDescargar(adj)}
                        className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-50 hover:bg-slate-100 border border-slate-200 text-xs text-slate-800 cursor-pointer"
                      >
                        <Download className="w-3.5 h-3.5 text-[#0B3B70]" />
                        <span>{nombre}</span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          </div>

          {/* Comentarios */}
          <div className="bg-white border border-slate-200 rounded-xl p-6 space-y-4">
            <h2 className="text-sm font-bold text-[#0B3B70] uppercase tracking-wide">
              Comentarios ({comentarios.length})
            </h2>

            {comentarios.length === 0 ? (
              <p className="text-xs text-slate-500">Aún no hay comentarios en este ticket.</p>
            ) : (
              <div className="space-y-3">
                {comentarios.map((c, i) => (
                  <div
                    key={c.id ?? i}
                    className="p-3 rounded-lg bg-slate-50 border border-slate-200/80 text-sm"
                  >
                    <div className="flex items-center justify-between text-xs text-slate-500 mb-1">
                      <span className="font-semibold text-slate-700">
                        {leerTexto(c.autor ?? c.usuario ?? c.autorNombre, 'Usuario')}
                      </span>
                      <span>{leerTexto(c.fechaCreacion ?? c.creadoEn, '')}</span>
                    </div>
                    <p className="text-slate-800 text-xs whitespace-pre-line">
                      {leerTexto(c.contenido ?? c.mensaje ?? c.texto, '')}
                    </p>
                  </div>
                ))}
              </div>
            )}

            <form
              onSubmit={handleAgregarComentario}
              className="pt-3 border-t border-slate-100 flex gap-2"
            >
              <input
                type="text"
                value={comentarioTexto}
                onChange={(e) => setComentarioTexto(e.target.value)}
                placeholder="Escribe un comentario..."
                className="flex-1 px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
              />
              <button
                type="submit"
                disabled={enviandoComentario}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
              >
                <Send className="w-3.5 h-3.5" />
                Enviar
              </button>
            </form>
          </div>
        </div>

        {/* Columna derecha (1/3): Información, Flujo guiado, Asignar y Reasignar */}
        <div className="space-y-5">
          {/* Información del ticket */}
          <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-2.5 text-xs">
            <h2 className="text-sm font-bold text-[#0B3B70]">Información del Ticket</h2>

            <div className="flex justify-between py-1.5 border-b border-slate-100">
              <span className="text-slate-500">Código</span>
              <span className="font-mono font-medium text-slate-800">
                {leerTexto(ticket.codigo, `#${ticket.id}`)}
              </span>
            </div>

            <div className="flex justify-between py-1.5 border-b border-slate-100">
              <span className="text-slate-500">Área</span>
              <span className="font-medium text-slate-800">
                {leerTexto(ticket.areaNombre ?? ticket.area)}
              </span>
            </div>

            <div className="flex justify-between py-1.5 border-b border-slate-100">
              <span className="text-slate-500">Prioridad</span>
              <span className="font-medium text-slate-800">
                {leerTexto(ticket.prioridad)}
              </span>
            </div>

            <div className="flex justify-between py-1.5 border-b border-slate-100">
              <span className="text-slate-500">Solicitante</span>
              <span className="font-medium text-slate-800">
                {leerTexto(ticket.solicitanteNombre ?? ticket.solicitante)}
              </span>
            </div>

            <div className="flex justify-between py-1.5 border-b border-slate-100">
              <span className="text-slate-500">Asignado a</span>
              <span className="font-medium text-slate-800">
                {leerTexto(ticket.asignadoA, 'Sin asignar')}
              </span>
            </div>

            {ticket.fechaProgramada && (
              <div className="flex justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Programación</span>
                <span className="font-medium text-slate-800">
                  {leerTexto(ticket.fechaProgramada)} {leerTexto(ticket.horaProgramada, '')}
                </span>
              </div>
            )}

            {ticket.instrucciones && (
              <div className="pt-1.5">
                <span className="text-slate-500 block mb-1">Instrucciones</span>
                <p className="text-slate-700 bg-slate-50 p-2.5 rounded-lg border border-slate-200/70">
                  {leerTexto(ticket.instrucciones)}
                </p>
              </div>
            )}
          </div>

          {/* Flujo guiado del responsable asignado */}
          <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3">
            <h2 className="text-sm font-bold text-[#0B3B70]">Flujo de Ejecución</h2>
            <p className="text-xs text-slate-500">
              Estado actual: <strong className="text-slate-800">{estadoActual}</strong>
            </p>

            <TicketQuickActions
              ticket={{
                ...ticket,
                encargadoId:
                  ticket?.asignadoA?.id ?? ticket?.encargadoId ?? ticket?.assignedToId,
              }}
              user={user}
              isAdmin={isAdmin}
              onChangeEstado={(ticketId, nuevoEstado) =>
                avanzarEstado(nuevoEstado, 'Acción rápida')
              }
              loading={cambiandoEstado}
            />

            {!puedeOperarFlujo ? (
              <p className="text-xs text-slate-500 bg-slate-50 p-3 rounded-lg border border-slate-200">
                Solo el usuario asignado o un administrador puede avanzar el estado de este ticket.
              </p>
            ) : (
              <>
                <input
                  type="text"
                  maxLength={2000}
                  value={notaEstado}
                  onChange={(e) => setNotaEstado(e.target.value)}
                  placeholder="Nota opcional del avance..."
                  className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
                />

                {estadoActual === 'ASIGNADO' && (
                  <button
                    type="button"
                    disabled={cambiandoEstado}
                    onClick={() => avanzarEstado('EN_PROGRESO', 'Iniciar trabajo')}
                    className="w-full py-2 px-4 rounded-lg bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
                  >
                    {cambiandoEstado ? 'Actualizando...' : 'Iniciar ticket (En progreso)'}
                  </button>
                )}

                {estadoActual === 'EN_PROGRESO' && (
                  <button
                    type="button"
                    disabled={cambiandoEstado}
                    onClick={() => avanzarEstado('RESUELTO', 'Marcar resuelto')}
                    className="w-full py-2 px-4 rounded-lg bg-[#8CC63F] hover:bg-lime-600 disabled:opacity-60 text-slate-950 text-xs font-semibold cursor-pointer"
                  >
                    {cambiandoEstado ? 'Actualizando...' : 'Marcar como resuelto'}
                  </button>
                )}

                {!['ASIGNADO', 'EN_PROGRESO'].includes(estadoActual) && (
                  <p className="text-xs text-slate-500">
                    No hay acciones de avance disponibles en estado {estadoActual} (
                    {ESTADOS_TICKET.join(' / ')}).
                  </p>
                )}
              </>
            )}
          </div>

          {/* Asignar Ticket: solo cuando está PENDIENTE y tiene permiso */}
          {mostrarAsignar && (
            <form
              onSubmit={handleAsignar}
              className="bg-white border border-slate-200 rounded-xl p-5 space-y-3"
            >
              <h2 className="text-sm font-bold text-[#0B3B70]">Asignar Ticket</h2>

              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Miembro a asignar *
                </label>
                {opcionesMiembros.length > 0 ? (
                  <select
                    required
                    value={asignadoId}
                    onChange={(e) => setAsignadoId(e.target.value)}
                    className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg bg-white"
                  >
                    <option value="">Seleccionar miembro...</option>
                    {opcionesMiembros.map((m) => (
                      <option key={m.id} value={m.usuario?.id ?? m.usuarioId ?? m.id}>
                        #{m.usuario?.id ?? m.usuarioId ?? m.id} —{' '}
                        {leerTexto(m.usuario ?? m.usuarioNombre ?? m.nombre)}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    type="number"
                    min="1"
                    required
                    value={asignadoId}
                    onChange={(e) => setAsignadoId(e.target.value)}
                    placeholder="ID del miembro (asignadoId)"
                    className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg"
                  />
                )}
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="block text-[11px] font-medium text-slate-600 mb-1">
                    Fecha *
                  </label>
                  <input
                    type="date"
                    required
                    value={fechaProgramada}
                    onChange={(e) => setFechaProgramada(e.target.value)}
                    className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded-lg"
                  />
                </div>
                <div>
                  <label className="block text-[11px] font-medium text-slate-600 mb-1">
                    Hora *
                  </label>
                  <input
                    type="time"
                    required
                    value={horaProgramada}
                    onChange={(e) => setHoraProgramada(e.target.value)}
                    className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded-lg"
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Duración estimada (minutos) *
                </label>
                <input
                  type="number"
                  min="1"
                  required
                  value={duracionMinutos}
                  onChange={(e) => setDuracionMinutos(e.target.value)}
                  className="w-full px-3 py-1.5 text-xs border border-slate-300 rounded-lg"
                />
              </div>

              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Instrucciones (opcional)
                </label>
                <textarea
                  rows={2}
                  maxLength={3000}
                  value={instrucciones}
                  onChange={(e) => setInstrucciones(e.target.value)}
                  placeholder="Indicaciones para el técnico..."
                  className="w-full px-3 py-1.5 text-xs border border-slate-300 rounded-lg"
                />
              </div>

              <button
                type="submit"
                disabled={guardandoAsignacion}
                className="w-full py-2 px-4 rounded-lg bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
              >
                {guardandoAsignacion ? 'Asignando...' : 'Asignar ticket'}
              </button>
            </form>
          )}

          {/* Reasignar Ticket: solo cuando ya está asignado (ASIGNADO o EN_PROGRESO) y tiene permiso */}
          {mostrarReasignar && (
            <form
              onSubmit={handleReasignar}
              className="bg-white border border-slate-200 rounded-xl p-5 space-y-3"
            >
              <h2 className="text-sm font-bold text-[#0B3B70]">Reasignar Ticket</h2>

              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Nuevo encargado *
                </label>
                {opcionesMiembros.length > 0 ? (
                  <select
                    required
                    value={nuevoEncargado}
                    onChange={(e) => setNuevoEncargado(e.target.value)}
                    className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg bg-white"
                  >
                    <option value="">Seleccionar nuevo encargado...</option>
                    {opcionesMiembros.map((m) => (
                      <option key={m.id} value={m.usuario?.id ?? m.usuarioId ?? m.id}>
                        #{m.usuario?.id ?? m.usuarioId ?? m.id} —{' '}
                        {leerTexto(m.usuario ?? m.usuarioNombre ?? m.nombre)}
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    type="number"
                    min="1"
                    required
                    value={nuevoEncargado}
                    onChange={(e) => setNuevoEncargado(e.target.value)}
                    placeholder="ID nuevo encargado"
                    className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg"
                  />
                )}
              </div>

              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Motivo (opcional)
                </label>
                <input
                  type="text"
                  maxLength={1000}
                  value={motivoReasignacion}
                  onChange={(e) => setMotivoReasignacion(e.target.value)}
                  placeholder="Motivo de la reasignación..."
                  className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg"
                />
              </div>

              <button
                type="submit"
                disabled={guardandoReasignacion}
                className="w-full py-2 px-4 rounded-lg bg-slate-800 hover:bg-slate-900 disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
              >
                {guardandoReasignacion ? 'Reasignando...' : 'Reasignar ticket'}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}