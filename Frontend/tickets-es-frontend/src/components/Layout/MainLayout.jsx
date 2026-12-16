import { Link, useLocation } from 'react-router-dom';
import {
  LayoutDashboard,
  Ticket,
  Users,
  Building2,
  ClipboardList,
  LogOut,
  ShieldCheck,
} from 'lucide-react';
import { useAuth } from '../../auth/AuthContext';
import { useInactivityLogout } from '../../hooks/useInactivityLogout';
import NotificationBell from '../../features/notificaciones/NotificationBell';

const INACTIVITY_TIMEOUT_MS = 5 * 60 * 1000; 

export default function MainLayout({ children, onOpenCreateModal }) {
  const { user, isAdmin, logout } = useAuth();
  const location = useLocation();

  const handleInactivityLogout = () => {
    sessionStorage.setItem('session_idle_expired', '1');
    logout();
  };

  useInactivityLogout(INACTIVITY_TIMEOUT_MS, handleInactivityLogout);

  const navOperacion = [
    { label: 'Dashboard', to: '/dashboard', icon: LayoutDashboard },
    { label: 'Tickets', to: '/tickets', icon: Ticket },
  ];

  const navAdmin = [
    { label: 'Usuarios', to: '/admin/usuarios', icon: Users },
    { label: 'Áreas y Miembros', to: '/admin/areas', icon: Building2 },
    { label: 'Auditoría', to: '/admin/auditoria', icon: ClipboardList },
  ];

  const isActive = (path) => location.pathname.startsWith(path);

  return (
    <div className="min-h-screen bg-slate-50 flex">
      {/* Sidebar izquierdo */}
      <aside className="w-64 bg-white border-r border-slate-200 flex flex-col justify-between shrink-0">
        <div>
          {/* Logo Electro Software */}
          <div className="h-16 px-4 border-b border-slate-100 flex items-center gap-3">
            <img
              src="/logo-electro-software.png"
              alt="Electro Software"
              className="h-9 w-auto object-contain"
            />
            <span className="font-bold text-sm text-[#0B3B70] tracking-tight">
              TicketsES
            </span>
          </div>

          {/* Navegación Operación */}
          <div className="p-3">
            <p className="px-3 mb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
              Operación
            </p>
            <nav className="space-y-1">
              {navOperacion.map((item) => {
                const Icon = item.icon;
                const active = isActive(item.to);
                return (
                  <Link
                    key={item.to}
                    to={item.to}
                    className={`flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition ${
                      active
                        ? 'bg-[#0B3B70] text-white'
                        : 'text-slate-700 hover:bg-slate-100'
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                    {item.label}
                  </Link>
                );
              })}
            </nav>

            {/* Navegación Administración (solo ADMIN) */}
            {isAdmin && (
              <div className="mt-6">
                <p className="px-3 mb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400 flex items-center gap-1">
                  <ShieldCheck className="w-3.5 h-3.5 text-[#F58220]" />
                  Administración
                </p>
                <nav className="space-y-1">
                  {navAdmin.map((item) => {
                    const Icon = item.icon;
                    const active = isActive(item.to);
                    return (
                      <Link
                        key={item.to}
                        to={item.to}
                        className={`flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition ${
                          active
                            ? 'bg-[#0B3B70] text-white'
                            : 'text-slate-700 hover:bg-slate-100'
                        }`}
                      >
                        <Icon className="w-4 h-4" />
                        {item.label}
                      </Link>
                    );
                  })}
                </nav>
              </div>
            )}
          </div>
        </div>

        {/* Pie del Sidebar: Usuario logueado + Salir */}
        <div className="p-3 border-t border-slate-200 bg-slate-50/60">
          <div className="px-2 py-1.5 mb-2">
            <p className="text-xs font-semibold text-slate-800 truncate">
              {user?.nombre || 'Usuario'}
            </p>
            <p className="text-[11px] text-slate-500 truncate">{user?.email}</p>
            <span className="inline-block mt-1 px-2 py-0.5 text-[10px] font-bold rounded bg-[#0B3B70]/10 text-[#0B3B70]">
              {user?.rol || 'USUARIO'}
            </span>
          </div>
          <button
            type="button"
            onClick={logout}
            className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-lg text-xs font-medium text-rose-700 bg-rose-50 hover:bg-rose-100 transition cursor-pointer"
          >
            <LogOut className="w-3.5 h-3.5" />
            Cerrar sesión
          </button>
        </div>
      </aside>

      {/* Área principal (Topbar + Contenido) */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-white border-b border-slate-200 px-6 flex items-center justify-between">
          <span className="text-xs font-medium text-slate-500">
            Entorno conectado: <strong className="text-slate-700"> {import.meta.env.VITE_API_URL} </strong>
          </span>

          <div className="flex items-center gap-10">
            <NotificationBell usuarioId={user?.id} />

            {onOpenCreateModal && (
              <button
                type="button"
                onClick={onOpenCreateModal}
                className="px-3.5 py-2 rounded-lg bg-[#F58220] hover:bg-orange-600 text-white text-xs font-semibold transition cursor-pointer"
              >
                + Nuevo Ticket
              </button>
            )}
          </div>
        </header>

        <main className="flex-1 p-6">{children}</main>
      </div>
    </div>
  );
}