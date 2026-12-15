import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, Layers, AlertCircle, Clock, CheckCircle2 } from 'lucide-react';
import { ticketService, ESTADOS_TICKET, ESTADOS_ACTIVOS } from '../tickets/ticketService';
import { areaService } from '../areas/areaService';
import { useAuth } from '../../auth/AuthContext';

const FILTROS_TICKET = ['TODOS', 'CREADO', ...ESTADOS_TICKET];

const BADGE_ESTADO = {
  PENDIENTE: 'bg-amber-50 text-amber-800 border-amber-200',
  ASIGNADO: 'bg-sky-50 text-sky-800 border-sky-200',
  EN_PROGRESO: 'bg-blue-50 text-blue-900 border-blue-200',
  RESUELTO: 'bg-[#8CC63F]/25 text-emerald-950 border-[#8CC63F]/60',
  CERRADO: 'bg-slate-100 text-slate-700 border-slate-200',
  CANCELADO: 'bg-rose-50 text-rose-700 border-rose-200',
};

function leerTexto(valor, fallback = '—') {
  if (valor === null || valor === undefined) return fallback;
  if (typeof valor === 'string' || typeof valor === 'number') return String(valor);
  if (typeof valor === 'object') {
    return valor.nombre ?? valor.titulo ?? valor.codigo ?? fallback;
  }
  return fallback;
}

function esCreadoPorUsuario(ticket, userId) {
  if (userId == null) return false;
  const uid = Number(userId);
  const idsCreador = [
    ticket.creadoPor?.id,
    ticket.creadoPorId,
    ticket.solicitante?.id,
    ticket.solicitanteId,
  ]
    .filter((val) => val != null)
    .map((val) => Number(val));

  return idsCreador.includes(uid);
}

export default function DashboardPage() {
  const { user, isAdmin } = useAuth();

  const [tickets, setTickets] = useState([]);
  const [areas, setAreas] = useState([]);
  const [misMembresias, setMisMembresias] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [estadoFiltro, setEstadoFiltro] = useState('TODOS');
  const [areaFiltro, setAreaFiltro] = useState('TODAS');
  const [busqueda, setBusqueda] = useState('');

  useEffect(() => {
    let activo = true;
    async function cargar() {
      setLoading(true);
      setError(null);
      try {
        const [listaTickets, listaAreas, listaMiembros] = await Promise.all([
          ticketService.listar(),
          areaService.listar().catch(() => []),
          areaService.listarMiembros().catch(() => []),
        ]);

        if (!activo) return;
        setTickets(listaTickets);
        setAreas(listaAreas);

        // Filtrar las membresías que pertenecen al usuario autenticado
        const propias = listaMiembros.filter((m) => {
          const miembroUserId = m.usuario?.id ?? m.usuarioId;
          return user?.id != null && Number(miembroUserId) === Number(user.id);
        });
        setMisMembresias(propias);
      } catch (err) {
        if (activo) setError(err);
      } finally {
        if (activo) setLoading(false);
      }
    }
    cargar();
    return () => {
      activo = false;
    };
  }, [user?.id]);

  // Detectar IDs de áreas donde el usuario es encargado
  const areasEncargadoIds = useMemo(() => {
    return misMembresias
      .filter(
        (m) =>
          m.esEncargado === true ||
          m.encargado === true ||
          String(m.rolArea ?? m.rol ?? '').toUpperCase() === 'ENCARGADO'
      )
      .map((m) => Number(m.area?.id ?? m.areaId))
      .filter((id) => !Number.isNaN(id));
  }, [misMembresias]);

  const esEncargado = !isAdmin && areasEncargadoIds.length > 0;

  const ticketsPermitidos = useMemo(() => {
    if (isAdmin) {
      return tickets;
    }

    if (esEncargado) {
      return tickets.filter((t) => {
        const tAreaId = Number(t.area?.id ?? t.areaId);
        return areasEncargadoIds.includes(tAreaId);
      });
    }

    return tickets.filter((t) => {
      if (user?.id == null) return false;
      const uid = Number(user.id);
      const idsRelacionados = [
        t.asignadoA?.id,
        t.asignadoA?.id,
        t.asignadoId,
        t.creadoPor?.id,
        t.creadoPorId,
        t.solicitante?.id,
        t.solicitanteId,
      ]
        .filter((val) => val != null)
        .map((val) => Number(val));

      return idsRelacionados.includes(uid);
    });
  }, [tickets, isAdmin, esEncargado, areasEncargadoIds, user?.id]);

  // 2. Filtro por área (para ADMIN o encargado de varias áreas)
  const ticketsPorArea = useMemo(() => {
    if (areaFiltro === 'TODAS') return ticketsPermitidos;
    return ticketsPermitidos.filter(
      (t) => Number(t.area?.id ?? t.areaId) === Number(areaFiltro)
    );
  }, [ticketsPermitidos, areaFiltro]);

  // 3. KPIs calculados sobre los tickets visibles en el área seleccionada
  const kpis = useMemo(() => {
    return {
      activos: ticketsPorArea.filter((t) => ESTADOS_ACTIVOS.includes(t.estado)).length,
      pendientes: ticketsPorArea.filter((t) => t.estado === 'PENDIENTE').length,
      enProgreso: ticketsPorArea.filter((t) => t.estado === 'EN_PROGRESO').length,
      resueltos: ticketsPorArea.filter((t) => ['RESUELTO', 'CERRADO'].includes(t.estado))
        .length,
    };
  }, [ticketsPorArea]);

  // 4. Filtro por vista/estado y texto de búsqueda
  const filtrados = useMemo(() => {
    return ticketsPorArea.filter((t) => {
      const okEstado =
        estadoFiltro === 'TODOS' ||
        (estadoFiltro === 'CREADO'
          ? esCreadoPorUsuario(t, user?.id)
          : t.estado === estadoFiltro);

      const q = busqueda.trim().toLowerCase();
      const titulo = leerTexto(t.titulo ?? t.asunto, '');
      const area = leerTexto(t.areaNombre ?? t.area, '');
      const codigo = leerTexto(t.codigo, '');
      const okTexto =
        !q ||
        String(t.id ?? '').toLowerCase().includes(q) ||
        codigo.toLowerCase().includes(q) ||
        titulo.toLowerCase().includes(q) ||
        area.toLowerCase().includes(q);
      return okEstado && okTexto;
    });
  }, [ticketsPorArea, estadoFiltro, busqueda, user?.id]);

  // Áreas disponibles en el selector (todas para ADMIN, o solo las suyas para encargado)
  const areasSelector = useMemo(() => {
    if (isAdmin) return areas;
    if (esEncargado) {
      return areas.filter((a) => areasEncargadoIds.includes(Number(a.id)));
    }
    return [];
  }, [areas, isAdmin, esEncargado, areasEncargadoIds]);

  const subtituloVista = isAdmin
    ? 'Vista Administrador — Todos los tickets con filtro por área'
    : esEncargado
    ? 'Vista Encargado — Tickets de tus áreas asignadas'
    : 'Mis Tickets Asignados y Creados — Electro Software';

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-[#0B3B70]">Dashboard de Tickets</h1>
          <p className="text-sm text-slate-600">{subtituloVista}</p>
        </div>

        {(isAdmin || areasSelector.length > 1) && (
          <div className="w-full sm:w-64">
            <label className="block text-[11px] font-semibold uppercase tracking-wide text-slate-500 mb-1">
              Filtrar por Área
            </label>
            <select
              value={areaFiltro}
              onChange={(e) => setAreaFiltro(e.target.value)}
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
            >
              <option value="TODAS">Todas las áreas</option>
              {areasSelector.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.nombre}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      {/* 4 tarjetas de métricas */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <KpiCard
          title="Activos"
          value={kpis.activos}
          icon={Layers}
          border="border-l-[#0B3B70]"
          onClick={() => setEstadoFiltro('TODOS')}
        />
        <KpiCard
          title="Pendientes"
          value={kpis.pendientes}
          icon={AlertCircle}
          border="border-l-[#F58220]"
          onClick={() => setEstadoFiltro('PENDIENTE')}
        />
        <KpiCard
          title="En Progreso"
          value={kpis.enProgreso}
          icon={Clock}
          border="border-l-sky-600"
          onClick={() => setEstadoFiltro('EN_PROGRESO')}
        />
        <KpiCard
          title="Resueltos / Cerrados"
          value={kpis.resueltos}
          icon={CheckCircle2}
          border="border-l-[#8CC63F]"
          onClick={() => setEstadoFiltro('RESUELTO')}
        />
      </div>

      {/* Filtros y buscador */}
      <div className="bg-white border border-slate-200 rounded-xl p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="flex flex-wrap gap-1.5">
          {FILTROS_TICKET.map((est) => (
            <button
              key={est}
              type="button"
              onClick={() => setEstadoFiltro(est)}
              className={`px-3 py-1.5 rounded-full text-xs font-medium transition cursor-pointer ${
                estadoFiltro === est
                  ? 'bg-[#0B3B70] text-white'
                  : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              {est.replace('_', ' ')}
            </button>
          ))}
        </div>

        <div className="relative w-full md:w-72">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            placeholder="Buscar por ID, código, asunto o área..."
            className="w-full pl-9 pr-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
          />
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-sm">
          <p className="font-semibold">{error.title}</p>
          <p className="mt-1">{error.detail}</p>
        </div>
      )}

      {/* Tabla de acción rápida */}
      <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Cargando tickets...</div>
        ) : filtrados.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">
            No tienes tickets visibles con ese filtro.
          </div>
        ) : (
          <table className="w-full text-left border-collapse text-sm">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 text-xs uppercase">
              <tr>
                <th className="py-3 px-4">ID / Código</th>
                <th className="py-3 px-4">Asunto</th>
                <th className="py-3 px-4">Área</th>
                <th className="py-3 px-4">Asignado</th>
                <th className="py-3 px-4">Estado</th>
                <th className="py-3 px-4 text-right">Acción</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filtrados.map((ticket) => (
                <tr key={ticket.id} className="hover:bg-slate-50">
                  <td className="py-3 px-4 font-mono font-medium text-[#0B3B70]">
                    {leerTexto(ticket.codigo, `#${ticket.id}`)}
                  </td>
                  <td className="py-3 px-4 font-medium text-slate-900">
                    {leerTexto(ticket.titulo ?? ticket.asunto, `Ticket #${ticket.id}`)}
                  </td>
                  <td className="py-3 px-4 text-slate-600">
                    {leerTexto(ticket.areaNombre ?? ticket.area, '—')}
                  </td>
                  <td className="py-3 px-4 text-slate-600">
                    {leerTexto(ticket.asignadoA ?? ticket.asignadoA, 'Sin asignar')}
                  </td>
                  <td className="py-3 px-4">
                    <span
                      className={`inline-flex px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                        BADGE_ESTADO[ticket.estado] ??
                        'bg-slate-100 text-slate-700 border-slate-200'
                      }`}
                    >
                      {ticket.estado}
                    </span>
                  </td>
                  <td className="py-3 px-4 text-right">
                    <Link
                      to={`/tickets/${ticket.id}`}
                      className="inline-flex px-3 py-1.5 rounded-md text-xs font-medium text-[#0B3B70] bg-blue-50 hover:bg-blue-100"
                    >
                      Ver detalle
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

function KpiCard({ title, value, icon: Icon, border, onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`text-left bg-white border border-slate-200 border-l-4 ${border} rounded-xl p-4 hover:shadow-xs transition cursor-pointer`}
    >
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">
          {title}
        </span>
        <Icon className="w-4 h-4 text-[#0B3B70]" />
      </div>
      <div className="mt-2 text-2xl font-bold text-slate-900">{value}</div>
    </button>
  );
}
