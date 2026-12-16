import { useState } from 'react';
import { useLocation } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const location = useLocation();
  const sessionExpired = location.state?.expired;

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault(); // Evita que el navegador recargue la página
    setError(null);
    setLoading(true);
    try {
      await login(email, password);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  const [idleExpired] = useState(() => {
  const expired = sessionStorage.getItem('session_idle_expired') === '1';
  if (expired) {
    sessionStorage.removeItem('session_idle_expired');
  }
    return expired;
  });

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-white border border-slate-200 rounded-2xl shadow-sm p-8">
        <div className="flex flex-col items-center text-center mb-6">
          <img
            src="/logo-electro-software.png"
            alt="Electro Software"
            className="h-16 object-contain mb-3"
          />
          <h1 className="text-xl font-bold text-[#0B3B70]">Sistema de Tickets</h1>
          <p className="text-sm text-slate-500">Ingresa tus credenciales para continuar</p>
        </div>

        {sessionExpired && (
          <div className="mb-4 p-3 rounded-lg bg-amber-50 border border-amber-200 text-amber-800 text-xs">
            Tu sesión ha expirado. Por favor, inicia sesión nuevamente.
          </div>
        )}

        {idleExpired && (
          <div className="mb-4 p-3 rounded-lg bg-amber-50 border border-amber-200 text-amber-800 text-xs font-medium">
            Tu sesión se cerró por inactividad. Vuelve a iniciar sesión para continuar.
          </div>
        )}

        {error && (
          <div className="mb-4 p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs">
            <p className="font-semibold">{error.title}</p>
            <p className="mt-0.5">{error.detail}</p>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Correo electrónico
            </label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="usuario@electrosoftware.com"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">
              Contraseña
            </label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0B3B70]/30"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-2.5 px-4 rounded-lg bg-[#0B3B70] hover:bg-blue-950 disabled:opacity-60 text-white font-medium text-sm transition cursor-pointer"
          >
            {loading ? 'Ingresando...' : 'Iniciar sesión'}
          </button>
        </form>
      </div>
    </div>
  );
}