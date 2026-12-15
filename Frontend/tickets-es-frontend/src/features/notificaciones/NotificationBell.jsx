import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import { notificacionService } from './notificacionService';

function estaLeida(n) {
  return Boolean(n?.leida ?? n?.leido ?? n?.read ?? false);
}

function obtenerTexto(n) {
  return (
    n?.mensaje ??
    n?.titulo ??
    n?.descripcion ??
    'Tienes una actualización en un ticket.'
  );
}

function obtenerTicketId(n) {
  return n?.ticketId ?? n?.ticket?.id ?? n?.referenciaId ?? null;
}

export default function NotificationBell({ usuarioId }) {
  const navigate = useNavigate();
  const contenedorRef = useRef(null);

  const [abierto, setAbierto] = useState(false);
  const [items, setItems] = useState([]);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState(null);

  const cargarNotificaciones = async () => {
    if (!usuarioId) return;
    setCargando(true);
    setError(null);
    try {
      const lista = await notificacionService.listarPorUsuario(usuarioId);
      setItems(lista);
    } catch (err) {
      setError(err);
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (!usuarioId) return;
    cargarNotificaciones();
    const intervalo = setInterval(cargarNotificaciones, 30000);
    return () => clearInterval(intervalo);
  }, [usuarioId]);

  useEffect(() => {
    function manejarClickFuera(e) {
      if (contenedorRef.current && !contenedorRef.current.contains(e.target)) {
        setAbierto(false);
      }
    }
    document.addEventListener('mousedown', manejarClickFuera);
    return () => document.removeEventListener('mousedown', manejarClickFuera);
  }, []);

  const noLeidas = items.filter((n) => !estaLeida(n)).length;

  const handleToggle = () => {
    const siguiente = !abierto;
    setAbierto(siguiente);
    if (siguiente && usuarioId) {
      cargarNotificaciones();
    }
  };

  const handleClickNotificacion = async (n) => {
    const id = n.id ?? n.notificacionId;
    if (!estaLeida(n) && id != null) {
      try {
        await notificacionService.marcarLeida(id);
        setItems((prev) =>
          prev.map((item) =>
            (item.id ?? item.notificacionId) === id
              ? { ...item, leida: true, leido: true }
              : item
          )
        );
      } catch {
        // Si falla marcar como leída, igual permitimos navegar al ticket
      }
    }

    const ticketId = obtenerTicketId(n);
    setAbierto(false);
    if (ticketId) {
      navigate(`/tickets/${ticketId}`);
    }
  };

  const handleMarcarTodas = async () => {
    if (!usuarioId) return;
    try {
      await notificacionService.marcarTodasLeidas(usuarioId);
      setItems((prev) => prev.map((item) => ({ ...item, leida: true, leido: true })));
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="relative" ref={contenedorRef}>
      <button
        type="button"
        onClick={handleToggle}
        aria-label="Notificaciones"
        className="relative p-2 rounded-lg text-slate-600 hover:bg-slate-100 hover:text-[#0B3B70] cursor-pointer"
      >
        <Bell className="w-5 h-5" />
        {noLeidas > 0 && (
          <span className="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#F58220] text-white text-[10px] font-bold flex items-center justify-center">
            {noLeidas > 99 ? '99+' : noLeidas}
          </span>
        )}
      </button>

      {abierto && (
        <div className="absolute right-0 mt-2 w-80 sm:w-96 bg-white border border-slate-200 rounded-xl shadow-lg z-50 overflow-hidden">
          <div className="px-4 py-3 border-b border-slate-100 flex items-center justify-between">
            <span className="text-xs font-bold text-[#0B3B70]">
              Notificaciones {noLeidas > 0 ? `(${noLeidas} sin leer)` : ''}
            </span>
            {noLeidas > 0 && (
              <button
                type="button"
                onClick={handleMarcarTodas}
                className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#0B3B70] hover:underline cursor-pointer"
              >
                <CheckCheck className="w-3.5 h-3.5" />
                Marcar todas leídas
              </button>
            )}
          </div>

          <div className="max-h-80 overflow-y-auto divide-y divide-slate-100">
            {cargando && items.length === 0 ? (
              <p className="p-4 text-xs text-slate-500 text-center">
                Cargando notificaciones...
              </p>
            ) : error ? (
              <p className="p-4 text-xs text-rose-700">
                {error.detail ?? 'No se pudieron cargar las notificaciones.'}
              </p>
            ) : items.length === 0 ? (
              <p className="p-6 text-xs text-slate-500 text-center">
                No tienes notificaciones por ahora.
              </p>
            ) : (
              items.map((n, idx) => {
                const leida = estaLeida(n);
                const ticketId = obtenerTicketId(n);
                return (
                  <button
                    key={n.id ?? n.notificacionId ?? idx}
                    type="button"
                    onClick={() => handleClickNotificacion(n)}
                    className={`w-full text-left px-4 py-3 hover:bg-slate-50 transition-colors cursor-pointer flex items-start gap-2.5 ${
                      leida ? 'bg-white' : 'bg-blue-50/50'
                    }`}
                  >
                    <span
                      className={`mt-1.5 w-2 h-2 rounded-full shrink-0 ${
                        leida ? 'bg-slate-300' : 'bg-[#F58220]'
                      }`}
                    />
                    <div className="min-w-0 flex-1">
                      <p
                        className={`text-xs ${
                          leida
                            ? 'text-slate-600 font-normal'
                            : 'text-slate-900 font-semibold'
                        }`}
                      >
                        {obtenerTexto(n)}
                      </p>
                      <div className="mt-1 flex items-center justify-between text-[11px] text-slate-400">
                        <span>{ticketId ? `Ticket #${ticketId}` : 'Sistema'}</span>
                        <span>{n.fechaCreacion ?? n.creadoEn ?? ''}</span>
                      </div>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
}
