import { useEffect, useState } from 'react';
import { X, Paperclip } from 'lucide-react';
import { ticketService, PRIORIDADES_TICKET } from './ticketService';
import { areaService } from '../areas/areaService';
import { useAuth } from '../../auth/AuthContext';

export default function TicketFormModal({ isOpen, onClose, onCreated }) {
  const { user } = useAuth();

  const [areas, setAreas] = useState([]);
  const [areaId, setAreaId] = useState('');
  const [prioridad, setPrioridad] = useState('MEDIA');
  const [titulo, setTitulo] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [archivo, setArchivo] = useState(null);

  const [loadingAreas, setLoadingAreas] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!isOpen) return;

    setError(null);
    let activo = true;

    async function cargarAreas() {
      setLoadingAreas(true);
      try {
        const lista = await areaService.listar();
        if (!activo) return;
        setAreas(lista);
        if (lista.length > 0 && !areaId) {
          setAreaId(String(lista[0].id));
        }
      } catch (err) {
        if (activo) setError(err);
      } finally {
        if (activo) setLoadingAreas(false);
      }
    }

    cargarAreas();
    return () => {
      activo = false;
    };
  }, [isOpen]);

  if (!isOpen) return null;

  const limpiarYcerrar = () => {
    setTitulo('');
    setDescripcion('');
    setPrioridad('MEDIA');
    setArchivo(null);
    setError(null);
    onClose();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    const payload = {
      areaId: areaId ? Number(areaId) : null,
      solicitanteId: user?.id ?? null,
      titulo: titulo.trim(),
      descripcion: descripcion.trim(),
      prioridad,
    };

    try {
      const nuevoTicket = await ticketService.crear(payload, archivo);
      if (onCreated) {
        await onCreated(nuevoTicket);
      }
      limpiarYcerrar();
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/40 flex items-center justify-center p-4">
      <div className="w-full max-w-lg bg-white border border-slate-200 rounded-2xl shadow-lg overflow-hidden">
        {/* Cabecera */}
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
          <div>
            <h2 className="text-base font-bold text-[#0B3B70]">Crear Nuevo Ticket</h2>
            <p className="text-xs text-slate-500">
              Completa los datos de la incidencia para Electro Software
            </p>
          </div>
          <button
            type="button"
            onClick={limpiarYcerrar}
            className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Cuerpo */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-800 text-xs">
              <p className="font-semibold">{error.title}</p>
              <p className="mt-0.5">{error.detail}</p>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Área *
              </label>
              <select
                required
                disabled={loadingAreas}
                value={areaId}
                onChange={(e) => setAreaId(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
              >
                {loadingAreas ? (
                  <option value="">Cargando áreas...</option>
                ) : areas.length === 0 ? (
                  <option value="">Sin áreas disponibles</option>
                ) : (
                  areas.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.nombre}
                    </option>
                  ))
                )}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Prioridad *
              </label>
              <select
                required
                value={prioridad}
                onChange={(e) => setPrioridad(e.target.value)}
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
              >
                {PRIORIDADES_TICKET.map((p) => (
                  <option key={p} value={p}>
                    {p}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Título / Asunto *
            </label>
            <input
              type="text"
              required
              maxLength={180}
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              placeholder="Ej. Error al iniciar sesión en el sistema"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Descripción *
            </label>
            <textarea
              required
              rows={4}
              maxLength={5000}
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              placeholder="Describe el problema, pasos para reproducirlo o detalle de tu solicitud..."
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Archivo adjunto (opcional)
            </label>
            <label className="flex items-center gap-2 px-3 py-2 border border-dashed border-slate-300 rounded-lg text-xs text-slate-600 hover:bg-slate-50 cursor-pointer">
              <Paperclip className="w-4 h-4 text-[#0B3B70]" />
              <span className="truncate">
                {archivo ? archivo.name : 'Seleccionar imagen, PDF o documento...'}
              </span>
              <input
                type="file"
                onChange={(e) => setArchivo(e.target.files?.[0] ?? null)}
                className="hidden"
              />
            </label>
          </div>

          {/* Botones */}
          <div className="pt-2 flex items-center justify-end gap-2 border-t border-slate-100">
            <button
              type="button"
              onClick={limpiarYcerrar}
              className="px-4 py-2 rounded-lg text-xs font-medium text-slate-700 bg-slate-100 hover:bg-slate-200 cursor-pointer"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="px-4 py-2 rounded-lg text-xs font-semibold text-white bg-[#F58220] hover:bg-orange-600 disabled:opacity-60 cursor-pointer"
            >
              {submitting ? 'Creando...' : 'Crear Ticket'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}