import { useEffect, useState } from 'react';
import { Building2, Users, Plus, Pencil, UserCheck, UserX, Power } from 'lucide-react';
import { areaService } from './areaService';

function estaAreaActiva(area) {
  if (typeof area?.activa === 'boolean') return area.activa;
  if (typeof area?.activo === 'boolean') return area.activo;
  if (typeof area?.estado === 'string') return area.estado.toUpperCase() === 'ACTIVA';
  return true;
}

function estaMiembroActivo(m) {
  if (typeof m?.activo === 'boolean') return m.activo;
  if (typeof m?.activa === 'boolean') return m.activa;
  if (typeof m?.estado === 'string') return m.estado.toUpperCase() === 'ACTIVO';
  return true;
}

function esEncargadoMiembro(m) {
  const rol = String(m?.rolArea ?? m?.rol ?? '').toUpperCase();
  return Boolean(m?.esEncargado ?? m?.encargado ?? rol === 'ENCARGADO');
}

function nombreUsuarioMiembro(m) {
  return (
    m?.usuario?.nombre ??
    m?.usuarioNombre ??
    m?.nombreUsuario ??
    m?.nombre ??
    `Usuario #${m?.usuario?.id ?? m?.usuarioId ?? m?.id ?? '?'}`
  );
}

export default function AreasPage() {
  const [areas, setAreas] = useState([]);
  const [miembros, setMiembros] = useState([]);
  const [areaSeleccionadaId, setAreaSeleccionadaId] = useState(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [mensaje, setMensaje] = useState('');

  // Formulario de Área (crear / editar)
  const [editandoAreaId, setEditandoAreaId] = useState(null);
  const [nombreArea, setNombreArea] = useState('');
  const [codigoArea, setCodigoArea] = useState('');
  const [descripcionArea, setDescripcionArea] = useState('');
  const [activaArea, setActivaArea] = useState(true);
  const [guardandoArea, setGuardandoArea] = useState(false);

  // Formulario de Miembro (agregar al área seleccionada)
  const [usuarioIdInput, setUsuarioIdInput] = useState('');
  const [rolAreaInput, setRolAreaInput] = useState('MIEMBRO');
  const [guardandoMiembro, setGuardandoMiembro] = useState(false);

  const cargarDatos = async (mantenerAreaId = null) => {
    setLoading(true);
    setError(null);
    try {
      const [listaAreas, listaMiembros] = await Promise.all([
        areaService.listar(),
        areaService.listarMiembros().catch(() => []),
      ]);
      setAreas(listaAreas);
      setMiembros(listaMiembros);

      const idObjetivo = mantenerAreaId ?? areaSeleccionadaId;
      if (idObjetivo && listaAreas.some((a) => Number(a.id) === Number(idObjetivo))) {
        setAreaSeleccionadaId(Number(idObjetivo));
      } else if (listaAreas.length > 0) {
        setAreaSeleccionadaId(Number(listaAreas[0].id));
      } else {
        setAreaSeleccionadaId(null);
      }
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarDatos();
  }, []);

  const limpiarFormArea = () => {
    setEditandoAreaId(null);
    setNombreArea('');
    setCodigoArea('');
    setDescripcionArea('');
    setActivaArea(true);
  };

  const iniciarEdicionArea = (area) => {
    setEditandoAreaId(area.id);
    setNombreArea(area.nombre ?? '');
    setCodigoArea(area.codigo ?? '');
    setDescripcionArea(area.descripcion ?? '');
    setActivaArea(estaAreaActiva(area));
    setError(null);
    setMensaje('');
  };

  const handleGuardarArea = async (e) => {
    e.preventDefault();
    const nombreLimpio = nombreArea.trim();
    const codigoLimpio = codigoArea.trim().toUpperCase();
    if (!nombreLimpio || !codigoLimpio) return;

    setError(null);
    setMensaje('');
    setGuardandoArea(true);

    try {
      if (editandoAreaId) {
        const payloadActualizar = {
          nombre: nombreLimpio,
          codigo: codigoLimpio,
          descripcion: descripcionArea.trim() || null,
          activa: Boolean(activaArea),
        };
        const actualizada = await areaService.actualizar(editandoAreaId, payloadActualizar);
        setMensaje('Área actualizada correctamente.');
        limpiarFormArea();
        await cargarDatos(actualizada?.id ?? editandoAreaId);
      } else {
        const payloadCrear = {
          nombre: nombreLimpio,
          codigo: codigoLimpio,
          descripcion: descripcionArea.trim() || null,
        };
        const creada = await areaService.crear(payloadCrear);
        setMensaje('Área creada correctamente.');
        limpiarFormArea();
        await cargarDatos(creada?.id ?? null);
      }
    } catch (err) {
      setError(err);
    } finally {
      setGuardandoArea(false);
    }
  };

  const handleToggleEstadoArea = async (area) => {
    setError(null);
    setMensaje('');
    try {
      if (estaAreaActiva(area)) {
        await areaService.desactivar(area.id);
        setMensaje(`Área "${area.nombre}" desactivada.`);
      } else {
        await areaService.activar(area.id);
        setMensaje(`Área "${area.nombre}" activada.`);
      }
      await cargarDatos(area.id);
    } catch (err) {
      setError(err);
    }
  };

  const miembrosArea = areaSeleccionadaId
    ? miembros.filter(
        (m) => Number(m.area?.id ?? m.areaId) === Number(areaSeleccionadaId)
      )
    : [];

  const areaActual =
    areas.find((a) => Number(a.id) === Number(areaSeleccionadaId)) ?? null;

  const handleAgregarMiembro = async (e) => {
    e.preventDefault();
    if (!areaSeleccionadaId || !usuarioIdInput) return;
    setError(null);
    setMensaje('');
    setGuardandoMiembro(true);

    const payload = {
      areaId: Number(areaSeleccionadaId),
      usuarioId: Number(usuarioIdInput),
      rolArea: rolAreaInput,
    };

    try {
      await areaService.agregarMiembro(payload);
      setUsuarioIdInput('');
      setRolAreaInput('MIEMBRO');
      setMensaje('Miembro agregado al área.');
      await cargarDatos(areaSeleccionadaId);
    } catch (err) {
      setError(err);
    } finally {
      setGuardandoMiembro(false);
    }
  };

  const handleAlternarEncargado = async (miembro) => {
    setError(null);
    setMensaje('');
    const siguienteRol = esEncargadoMiembro(miembro) ? 'MIEMBRO' : 'ENCARGADO';

    try {
      await areaService.actualizarMiembro(miembro.id, {
        areaId: Number(areaSeleccionadaId),
        usuarioId: Number(miembro.usuario?.id ?? miembro.usuarioId),
        rolArea: siguienteRol,
        activo: estaMiembroActivo(miembro),
      });
      setMensaje('Rol del miembro actualizado.');
      await cargarDatos(areaSeleccionadaId);
    } catch (err) {
      setError(err);
    }
  };

  const handleToggleEstadoMiembro = async (miembro) => {
    setError(null);
    setMensaje('');
    try {
      if (estaMiembroActivo(miembro)) {
        await areaService.desactivarMiembro(miembro.id);
        setMensaje('Miembro desactivado en el área.');
      } else {
        await areaService.activarMiembro(miembro.id);
        setMensaje('Miembro activado en el área.');
      }
      await cargarDatos(areaSeleccionadaId);
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-xl font-bold text-[#0B3B70]">Áreas y Miembros</h1>
          <p className="text-xs text-slate-500">
            Administra las áreas de operación y sus responsables/miembros
          </p>
        </div>
      </div>

      {mensaje && (
        <div className="p-3 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium">
          {mensaje}
        </div>
      )}

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs">
          <p className="font-bold">{error.title ?? 'Error'}</p>
          <p className="mt-1">{error.detail ?? error.message}</p>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Columna izquierda: Crear/editar área + listado de áreas */}
        <div className="lg:col-span-5 space-y-5">
          <form
            onSubmit={handleGuardarArea}
            className="bg-white border border-slate-200 rounded-xl p-5 space-y-3"
          >
            <h2 className="text-sm font-bold text-[#0B3B70] flex items-center gap-2">
              <Building2 className="w-4 h-4" />
              {editandoAreaId ? `Editar Área #${editandoAreaId}` : 'Nueva Área'}
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
              <div className="sm:col-span-2">
                <label className="block text-xs font-medium text-slate-700 mb-1">
                  Nombre del área *
                </label>
                <input
                  type="text"
                  required
                  maxLength={120}
                  value={nombreArea}
                  onChange={(e) => setNombreArea(e.target.value)}
                  placeholder="Ej. Soporte Técnico"
                  className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">
                  Código *
                </label>
                <input
                  type="text"
                  required
                  maxLength={32}
                  value={codigoArea}
                  onChange={(e) => setCodigoArea(e.target.value)}
                  placeholder="Ej. SOP"
                  className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg uppercase"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">
                Descripción (opcional)
              </label>
              <textarea
                rows={2}
                maxLength={255}
                value={descripcionArea}
                onChange={(e) => setDescripcionArea(e.target.value)}
                placeholder="Responsabilidades principales del área..."
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"
              />
            </div>

            {editandoAreaId && (
              <label className="inline-flex items-center gap-2 text-xs font-medium text-slate-700 cursor-pointer">
                <input
                  type="checkbox"
                  checked={activaArea}
                  onChange={(e) => setActivaArea(e.target.checked)}
                  className="rounded border-slate-300"
                />
                Área activa
              </label>
            )}

            <div className="flex items-center justify-end gap-2 pt-1">
              {editandoAreaId && (
                <button
                  type="button"
                  onClick={limpiarFormArea}
                  className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-600 bg-slate-100 hover:bg-slate-200 cursor-pointer"
                >
                  Cancelar
                </button>
              )}
              <button
                type="submit"
                disabled={guardandoArea}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold text-white bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 cursor-pointer"
              >
                <Plus className="w-3.5 h-3.5" />
                {guardandoArea
                  ? 'Guardando...'
                  : editandoAreaId
                  ? 'Guardar cambios'
                  : 'Crear área'}
              </button>
            </div>
          </form>

          <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3">
            <h2 className="text-sm font-bold text-[#0B3B70]">Áreas ({areas.length})</h2>

            {loading ? (
              <p className="text-xs text-slate-500">Cargando áreas...</p>
            ) : areas.length === 0 ? (
              <p className="text-xs text-slate-500">No hay áreas registradas.</p>
            ) : (
              <div className="space-y-2">
                {areas.map((area) => {
                  const seleccionada = Number(area.id) === Number(areaSeleccionadaId);
                  const activa = estaAreaActiva(area);
                  return (
                    <div
                      key={area.id}
                      onClick={() => setAreaSeleccionadaId(Number(area.id))}
                      className={`p-3 rounded-lg border transition cursor-pointer flex items-center justify-between gap-2 ${
                        seleccionada
                          ? 'bg-blue-50/60 border-[#0B3B70]'
                          : 'bg-white border-slate-200 hover:bg-slate-50'
                      }`}
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="text-sm font-semibold text-slate-800 truncate">
                            {area.nombre}
                          </span>
                          {area.codigo && (
                            <span className="px-1.5 py-0.5 rounded text-[10px] font-mono bg-slate-100 text-slate-600">
                              {area.codigo}
                            </span>
                          )}
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                              activa
                                ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                                : 'bg-slate-100 text-slate-500 border border-slate-200'
                            }`}
                          >
                            {activa ? 'ACTIVA' : 'INACTIVA'}
                          </span>
                        </div>
                        {area.descripcion && (
                          <p className="text-xs text-slate-500 truncate mt-0.5">
                            {area.descripcion}
                          </p>
                        )}
                      </div>

                      <div
                        className="flex items-center gap-1 shrink-0"
                        onClick={(e) => e.stopPropagation()}
                      >
                        <button
                          type="button"
                          onClick={() => iniciarEdicionArea(area)}
                          title="Editar área"
                          className="p-1.5 rounded-lg text-slate-600 hover:bg-slate-200/70 cursor-pointer"
                        >
                          <Pencil className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleToggleEstadoArea(area)}
                          title={activa ? 'Desactivar área' : 'Activar área'}
                          className="p-1.5 rounded-lg text-slate-600 hover:bg-slate-200/70 cursor-pointer"
                        >
                          <Power className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>

        {/* Columna derecha: Miembros del área seleccionada */}
        <div className="lg:col-span-7 bg-white border border-slate-200 rounded-xl p-5 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div>
              <h2 className="text-sm font-bold text-[#0B3B70] flex items-center gap-2">
                <Users className="w-4 h-4" />
                Miembros del Área {areaActual ? `— ${areaActual.nombre}` : ''}
              </h2>
              <p className="text-xs text-slate-500 mt-0.5">
                {miembrosArea.length} miembro(s) asociados
              </p>
            </div>
          </div>

          {areaSeleccionadaId ? (
            <>
              <form
                onSubmit={handleAgregarMiembro}
                className="grid grid-cols-1 sm:grid-cols-12 gap-2.5 bg-slate-50 p-3.5 rounded-xl border border-slate-200/80"
              >
                <div className="sm:col-span-5">
                  <label className="block text-[11px] font-medium text-slate-600 mb-1">
                    ID de Usuario *
                  </label>
                  <input
                    type="number"
                    min="1"
                    required
                    value={usuarioIdInput}
                    onChange={(e) => setUsuarioIdInput(e.target.value)}
                    placeholder="Ej. 2"
                    className="w-full px-3 py-1.5 text-xs border border-slate-300 rounded-lg bg-white"
                  />
                </div>

                <div className="sm:col-span-4">
                  <label className="block text-[11px] font-medium text-slate-600 mb-1">
                    Rol en el área *
                  </label>
                  <select
                    value={rolAreaInput}
                    onChange={(e) => setRolAreaInput(e.target.value)}
                    className="w-full px-3 py-1.5 text-xs border border-slate-300 rounded-lg bg-white"
                  >
                    <option value="MIEMBRO">MIEMBRO</option>
                    <option value="ENCARGADO">ENCARGADO</option>
                  </select>
                </div>

                <div className="sm:col-span-3 flex items-end">
                  <button
                    type="submit"
                    disabled={guardandoMiembro}
                    className="w-full py-1.5 px-3 rounded-lg bg-[#F58220] hover:bg-orange-600 disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
                  >
                    {guardandoMiembro ? 'Agregando...' : 'Agregar'}
                  </button>
                </div>
              </form>

              {miembrosArea.length === 0 ? (
                <p className="text-xs text-slate-500 py-6 text-center">
                  Este área todavía no tiene miembros asignados.
                </p>
              ) : (
                <div className="divide-y divide-slate-100">
                  {miembrosArea.map((m) => {
                    const encargado = esEncargadoMiembro(m);
                    const activo = estaMiembroActivo(m);
                    const uid = m.usuario?.id ?? m.usuarioId ?? m.id;
                    return (
                      <div
                        key={m.id}
                        className="py-3 flex flex-wrap items-center justify-between gap-2"
                      >
                        <div>
                          <div className="flex items-center gap-2 flex-wrap">
                            <span className="text-xs font-semibold text-slate-800">
                              #{uid} — {nombreUsuarioMiembro(m)}
                            </span>
                            {encargado && (
                              <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#0B3B70]/10 text-[#0B3B70]">
                                ENCARGADO
                              </span>
                            )}
                            <span
                              className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                                activo
                                  ? 'bg-emerald-50 text-emerald-700'
                                  : 'bg-slate-100 text-slate-500'
                              }`}
                            >
                              {activo ? 'ACTIVO' : 'INACTIVO'}
                            </span>
                          </div>
                        </div>

                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => handleAlternarEncargado(m)}
                            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[11px] font-medium border border-slate-200 hover:bg-slate-50 text-slate-700 cursor-pointer"
                          >
                            {encargado ? (
                              <>
                                <UserX className="w-3.5 h-3.5" />
                                Quitar encargado
                              </>
                            ) : (
                              <>
                                <UserCheck className="w-3.5 h-3.5" />
                                Hacer encargado
                              </>
                            )}
                          </button>

                          <button
                            type="button"
                            onClick={() => handleToggleEstadoMiembro(m)}
                            className="px-2.5 py-1 rounded-lg text-[11px] font-medium border border-slate-200 hover:bg-slate-50 text-slate-700 cursor-pointer"
                          >
                            {activo ? 'Desactivar' : 'Activar'}
                          </button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </>
          ) : (
            <p className="text-xs text-slate-500 py-8 text-center">
              Selecciona o crea un área para gestionar sus miembros.
            </p>
          )}
        </div>
      </div>
    </div>
  );
}

