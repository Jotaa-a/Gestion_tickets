import { useEffect, useState } from 'react';
import { ClipboardList, Search, RefreshCw, Download, ChevronLeft, ChevronRight } from 'lucide-react';
import { auditoriaService } from './auditoriaService';
import { descargarAuditoriaExcel } from './reporteService';
import { useAuth } from '../../auth/AuthContext';

function leerValor(obj, claves, fallback = '—') {
  for (const clave of claves) {
    const partes = clave.split('.');
    let actual = obj;
    for (const p of partes) {
      actual = actual?.[p];
    }
    if (actual !== undefined && actual !== null && actual !== '') {
      if (typeof actual === 'object') {
        return actual.nombre ?? actual.email ?? actual.codigo ?? JSON.stringify(actual);
      }
      return String(actual);
    }
  }
  return fallback;
}

function formatearFechaAuditoria(reg) {
  const raw = reg?.createdAt ?? reg?.created_at ?? reg?.fechaCreacion ?? reg?.fecha;
  if  (!raw) return '-';
  const fecha = new Date(raw);
  if  (Number.isNaN(fecha.getTime())) return String(raw);
  return fecha.toLocaleString('es-CO', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

function formatearDetalleAuditoria(reg) {
  const raw = reg?.detalles ?? reg?.detalle ?? reg?.descripcion ?? reg?.mensaje;
  if (!raw) return '—';
  if (typeof raw === 'string') return raw.trim() || '—';
  if (typeof raw === 'object') {
    const entries = Object.entries(raw).filter(([, v]) => v !== null && v !== undefined && v !== '');
    if (entries.length === 0) return '—';
    return entries.map(([k, v]) => `${k}: ${typeof v === 'object' ? JSON.stringify(v) : v}`).join(' · ');
  }
  return String(raw);
}

export default function AuditPage() {
  const { token } = useAuth();

  const [registros, setRegistros] = useState([]);
  const [page, setPage] = useState(0);
  const [size] = useState(20);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  const [accionFiltro, setAccionFiltro] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [loading, setLoading] = useState(true);
  const [descargandoExcel, setDescargandoExcel] = useState(false);
  const [error, setError] = useState(null);

  const cargarAuditoria = async (paginaObjetivo = page) => {
    setLoading(true);
    setError(null);
    try {
      const res = await auditoriaService.listar({
        page: paginaObjetivo,
        size,
        accion: accionFiltro,
        q: busqueda,
      });
      setRegistros(res.items);
      setTotalPages(Math.max(1, res.totalPages));
      setTotalElements(res.totalElements);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarAuditoria(page);
  }, [page, accionFiltro]);

  const handleBuscar = (e) => {
    e.preventDefault();
    setPage(0);
    cargarAuditoria(0);
  };

  const handleDescargarExcel = async () => {
    setDescargandoExcel(true);
    setError(null);
    try {
      await descargarAuditoriaExcel({ busqueda, accion: accionFiltro }, token);
    } catch (err) {
      setError({ message: err.message || 'Error al descargar el Excel.' });
    } finally {
      setDescargandoExcel(false);
    }
  };

  const termino = busqueda.trim().toLowerCase();
  const registrosFiltrados = termino
    ? registros.filter((r) => JSON.stringify(r).toLowerCase().includes(termino))
    : registros;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-[#0B3B70] flex items-center gap-2">
            <ClipboardList className="w-5 h-5" />
            Auditoría del Sistema
          </h1>
          <p className="text-xs text-slate-500">
            Historial de eventos y cambios registrados en TicketsES ({totalElements} registro(s))
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={handleDescargarExcel}
            disabled={descargandoExcel || loading}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-50 text-xs font-semibold text-slate-700 transition cursor-pointer"
          >
            <Download className="w-4 h-4 text-[#0B3B70]" />
            {descargandoExcel ? 'Generando...' : 'Descargar Excel'}
          </button>

          <button
            type="button"
            onClick={() => cargarAuditoria(page)}
            disabled={loading || descargandoExcel}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 disabled:opacity-50 text-xs font-medium text-slate-700 cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            Actualizar
          </button>
        </div>
      </div>

      {/* Filtros */}
      <form
        onSubmit={handleBuscar}
        className="bg-white border border-slate-200 rounded-xl p-4 grid grid-cols-1 sm:grid-cols-12 gap-3"
      >
        <div className="sm:col-span-6 relative">
          <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            placeholder="Buscar por usuario, ticket, detalle o valor..."
            className="w-full pl-8 pr-3 py-2 text-xs border border-slate-300 rounded-lg"
          />
        </div>

        <div className="sm:col-span-4">
          <select
            value={accionFiltro}
            onChange={(e) => {
              setPage(0);
              setAccionFiltro(e.target.value);
            }}
            className="w-full px-3 py-2 text-xs border border-slate-300 rounded-lg bg-white"
          >
            <option value="">Todas las acciones</option>
            <option value="CREAR_TICKET">CREAR_TICKET</option>
            <option value="ASIGNAR_TICKET">ASIGNAR_TICKET</option>
            <option value="REASIGNAR_TICKET">REASIGNAR_TICKET</option>
            <option value="CAMBIAR_ESTADO_TICKET">CAMBIAR_ESTADO_TICKET</option>
          </select>
        </div>

        <div className="sm:col-span-2">
          <button
            type="submit"
            className="w-full py-2 px-3 rounded-lg bg-[#0B3B70] hover:bg-blue-950 text-white text-xs font-semibold cursor-pointer"
          >
            Filtrar
          </button>
        </div>
      </form>

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs">
          <p className="font-bold">{error.title ?? 'Error al cargar auditoría'}</p>
          <p className="mt-1">{error.detail ?? error.message}</p>
        </div>
      )}

      {/* Tabla de registros */}
      <div className="bg-white border border-slate-200 rounded-xl overflow-hidden">
        {loading ? (
          <p className="p-8 text-xs text-slate-500 text-center">
            Cargando registros de auditoría...
          </p>
        ) : registrosFiltrados.length === 0 ? (
          <p className="p-8 text-xs text-slate-500 text-center">
            No hay registros de auditoría para mostrar.
          </p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
                  <th className="py-3 px-4 font-semibold">Fecha</th>
                  <th className="py-3 px-4 font-semibold">Acción</th>
                  <th className="py-3 px-4 font-semibold">Actor / Usuario</th>
                  <th className="py-3 px-4 font-semibold">Entidad / Referencia</th>
                  <th className="py-3 px-4 font-semibold">Detalle</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {registrosFiltrados.map((reg, idx) => (
                  <tr key={reg.id ?? idx} className="hover:bg-slate-50/70">
                    <td className="py-3 px-4 font-mono text-[11px] text-slate-500 whitespace-nowrap">
                      {formatearFechaAuditoria(reg)}
                    </td>
                    <td className="py-3 px-4 whitespace-nowrap">
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#0B3B70]/10 text-[#0B3B70]">
                        {leerValor(reg, ['accion', 'evento', 'tipoAccion', 'tipo'])}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-slate-700 font-medium whitespace-nowrap">
                      {leerValor(reg, ['usuario', 'actor', 'usuarioNombre', 'email'])}
                    </td>
                    <td className="py-3 px-4 text-slate-600 whitespace-nowrap">
                      {leerValor(reg, ['entidad', 'recurso', 'ticketCodigo', 'ticketId', 'entidadId'])}
                    </td>
                    <td className="py-3 px-4 text-slate-700 max-w-md">
                      {formatearDetalleAuditoria(reg)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Paginación */}
        <div className="px-4 py-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
          <span>
            Página {page + 1} de {totalPages}
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={page <= 0 || loading}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-200 hover:bg-slate-50 disabled:opacity-50 cursor-pointer"
            >
              <ChevronLeft className="w-3.5 h-3.5" />
              Anterior
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages || loading}
              onClick={() => setPage((p) => p + 1)}
              className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-200 hover:bg-slate-50 disabled:opacity-50 cursor-pointer"
            >
              Siguiente
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}