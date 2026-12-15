import { useEffect, useState } from 'react';
import { Users, Plus, Pencil, Power, Search } from 'lucide-react';
import { usuarioService } from './usuarioService';

function estaUsuarioActivo(u) {
  if (typeof u?.activo === 'boolean') return u.activo;
  if (typeof u?.activa === 'boolean') return u.activa;
  if (typeof u?.estado === 'string') return u.estado.toUpperCase() === 'ACTIVO';
  return true;
}

function obtenerRol(u) {
  return String(u?.rol ?? u?.role ?? 'USUARIO').toUpperCase();
}

export default function UsersPage() {
  const [usuarios, setUsuarios] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [mensaje, setMensaje] = useState('');

  // Formulario crear / editar usuario
  const [editandoId, setEditandoId] = useState(null);
  const [nombre, setNombre] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rol, setRol] = useState('USUARIO');
  const [activo, setActivo] = useState(true);
  const [guardando, setGuardando] = useState(false);

  const cargarUsuarios = async () => {
    setLoading(true);
    setError(null);
    try {
      const lista = await usuarioService.listar();
      setUsuarios(lista);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarUsuarios();
  }, []);

  const limpiarFormulario = () => {
    setEditandoId(null);
    setNombre('');
    setEmail('');
    setPassword('');
    setRol('USUARIO');
    setActivo(true);
  };

  const iniciarEdicion = (u) => {
    setEditandoId(u.id);
    setNombre(u.nombre ?? '');
    setEmail(u.email ?? '');
    setPassword('');
    setRol(obtenerRol(u));
    setActivo(estaUsuarioActivo(u));
    setError(null);
    setMensaje('');
  };

  const handleGuardar = async (e) => {
    e.preventDefault();
    if (!nombre.trim() || !email.trim()) return;
    if (!editandoId && !password.trim()) return;

    setError(null);
    setMensaje('');
    setGuardando(true);

    try {
      if (editandoId) {
        const payloadActualizar = {
          nombre: nombre.trim(),
          email: email.trim(),
          rol,
          activo: Boolean(activo),
        };
        if (password.trim()) {
          payloadActualizar.password = password.trim();
        }
        await usuarioService.actualizar(editandoId, payloadActualizar);
        setMensaje('Usuario actualizado correctamente.');
      } else {
        const payloadCrear = {
          nombre: nombre.trim(),
          email: email.trim(),
          password: password.trim(),
          rol,
        };
        await usuarioService.crear(payloadCrear);
        setMensaje('Usuario creado correctamente.');
      }

      limpiarFormulario();
      await cargarUsuarios();
    } catch (err) {
      setError(err);
    } finally {
      setGuardando(false);
    }
  };

  const handleToggleEstado = async (u) => {
    setError(null);
    setMensaje('');
    try {
      if (estaUsuarioActivo(u)) {
        await usuarioService.desactivar(u.id);
        setMensaje(`Usuario "${u.nombre || u.email}" desactivado.`);
      } else {
        await usuarioService.activar(u.id);
        setMensaje(`Usuario "${u.nombre || u.email}" activado.`);
      }
      await cargarUsuarios();
    } catch (err) {
      setError(err);
    }
  };

  const termino = busqueda.trim().toLowerCase();
  const usuariosFiltrados = termino
    ? usuarios.filter((u) => {
        const texto = `${u.id ?? ''} ${u.nombre ?? ''} ${u.email ?? ''} ${obtenerRol(u)}`.toLowerCase();
        return texto.includes(termino);
      })
    : usuarios;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold text-[#0B3B70]">Gestión de Usuarios</h1>
        <p className="text-xs text-slate-500">
          Administra cuentas, roles globales y estado de acceso en TicketsES
        </p>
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
        {/* Columna izquierda: Crear / Editar usuario */}
        <form
          onSubmit={handleGuardar}
          className="lg:col-span-4 bg-white border border-slate-200 rounded-xl p-5 space-y-3 h-fit"
        >
          <h2 className="text-sm font-bold text-[#0B3B70] flex items-center gap-2">
            <Users className="w-4 h-4" />
            {editandoId ? `Editar Usuario #${editandoId}` : 'Nuevo Usuario'}
          </h2>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Nombre completo *
            </label>
            <input
              type="text"
              required
              value={nombre}
              onChange={(e) => setNombre(e.target.value)}
              placeholder="Ej. Mateo Rodriguez"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Correo electrónico *
            </label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="correo@empresa.com"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              {editandoId ? 'Nueva contraseña (opcional)' : 'Contraseña *'}
            </label>
            <input
              type="password"
              required={!editandoId}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder={editandoId ? 'Dejar vacío para mantener' : 'Contraseña inicial'}
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Rol global *
            </label>
            <select
              value={rol}
              onChange={(e) => setRol(e.target.value)}
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white"
            >
              <option value="USUARIO">USUARIO</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>

          {editandoId && (
            <label className="inline-flex items-center gap-2 text-xs font-medium text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={activo}
                onChange={(e) => setActivo(e.target.checked)}
                className="rounded border-slate-300"
              />
              Usuario activo
            </label>
          )}

          <div className="flex items-center justify-end gap-2 pt-2">
            {editandoId && (
              <button
                type="button"
                onClick={limpiarFormulario}
                className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-600 bg-slate-100 hover:bg-slate-200 cursor-pointer"
              >
                Cancelar
              </button>
            )}
            <button
              type="submit"
              disabled={guardando}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold text-white bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 cursor-pointer"
            >
              <Plus className="w-3.5 h-3.5" />
              {guardando
                ? 'Guardando...'
                : editandoId
                ? 'Guardar cambios'
                : 'Crear usuario'}
            </button>
          </div>
        </form>

        {/* Columna derecha: Listado y búsqueda */}
        <div className="lg:col-span-8 bg-white border border-slate-200 rounded-xl p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
            <h2 className="text-sm font-bold text-[#0B3B70]">
              Usuarios ({usuariosFiltrados.length})
            </h2>

            <div className="relative w-full sm:w-64">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={busqueda}
                onChange={(e) => setBusqueda(e.target.value)}
                placeholder="Buscar por ID, nombre, email o rol..."
                className="w-full pl-8 pr-3 py-1.5 text-xs border border-slate-300 rounded-lg"
              />
            </div>
          </div>

          {loading ? (
            <p className="text-xs text-slate-500 py-6 text-center">Cargando usuarios...</p>
          ) : usuariosFiltrados.length === 0 ? (
            <p className="text-xs text-slate-500 py-6 text-center">
              No se encontraron usuarios.
            </p>
          ) : (
            <div className="divide-y divide-slate-100">
              {usuariosFiltrados.map((u) => {
                const activo = estaUsuarioActivo(u);
                const rolActual = obtenerRol(u);
                return (
                  <div
                    key={u.id}
                    className="py-3 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-xs font-mono text-slate-400">#{u.id}</span>
                        <span className="text-sm font-semibold text-slate-800 truncate">
                          {u.nombre || 'Sin nombre'}
                        </span>
                        <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-[#0B3B70]/10 text-[#0B3B70]">
                          {rolActual}
                        </span>
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-semibold ${
                            activo
                              ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                              : 'bg-slate-100 text-slate-500 border border-slate-200'
                          }`}
                        >
                          {activo ? 'ACTIVO' : 'INACTIVO'}
                        </span>
                      </div>
                      <p className="text-xs text-slate-500 truncate mt-0.5">{u.email}</p>
                    </div>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => iniciarEdicion(u)}
                        title="Editar usuario"
                        className="p-1.5 rounded-lg text-slate-600 hover:bg-slate-100 cursor-pointer"
                      >
                        <Pencil className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleToggleEstado(u)}
                        title={activo ? 'Desactivar usuario' : 'Activar usuario'}
                        className="p-1.5 rounded-lg text-slate-600 hover:bg-slate-100 cursor-pointer"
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
    </div>
  );
}