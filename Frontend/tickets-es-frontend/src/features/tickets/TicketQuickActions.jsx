export default function TicketQuickActions({
  ticket,
  user,
  isAdmin,
  onChangeEstado,
  loading = false,
}) {
  const encargadoId =
    ticket?.encargadoId ??
    ticket?.assignedToId ??
    ticket?.asignadoA?.id ??
    null;

  const esEncargado =
    user?.id != null &&
    encargadoId != null &&
    Number(user.id) === Number(encargadoId);

  const puedeGestionar = Boolean(isAdmin) || esEncargado;
  const estadoActual = ticket?.estado;
  const esTerminal = estadoActual === 'CANCELADO' || estadoActual === 'CERRADO';

  if (!ticket || !puedeGestionar || esTerminal) {
    return null;
  }

  return (
    <div className="flex flex-wrap items-center gap-2 pt-1">
      {estadoActual !== 'RESUELTO' && (
        <button
          type="button"
          disabled={loading}
          onClick={() => onChangeEstado(ticket.id, 'RESUELTO')}
          className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white transition cursor-pointer"
        >
          Resolver
        </button>
      )}

      <button
        type="button"
        disabled={loading}
        onClick={() => onChangeEstado(ticket.id, 'CERRADO')}
        className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-50 text-white transition cursor-pointer"
      >
        Cerrar
      </button>

      <button
        type="button"
        disabled={loading}
        onClick={() => onChangeEstado(ticket.id, 'CANCELADO')}
        className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 disabled:opacity-50 transition cursor-pointer"
      >
        Cancelar ticket
      </button>
    </div>
  );
}