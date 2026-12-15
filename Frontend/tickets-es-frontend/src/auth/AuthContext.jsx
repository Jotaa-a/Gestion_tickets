import { createContext, useContext, useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import httpClient from '../api/httpClient';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('es_token'));
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('es_user');
    return saved ? JSON.parse(saved) : null;
  });

  const navigate = useNavigate();

  useEffect(() => {
    const onUnauthorized = () => {
      setToken(null);
      setUser(null);
      navigate('/login', { replace: true, state: { expired: true } });
    };
    window.addEventListener('auth:unauthorized', onUnauthorized);
    return () => window.removeEventListener('auth:unauthorized', onUnauthorized);
  }, [navigate]);

  const login = async (email, password) => {
    // Llama exactamente a tu AuthRestController (/api/auth/login)
    const { data } = await httpClient.post('/auth/login', { email, password });

    const usuario = {
      id: data.usuarioId,
      nombre: data.nombre,
      email: data.email,
      rol: data.rol?.toUpperCase(), // 'ADMIN' o 'USUARIO'
    };

    localStorage.setItem('es_token', data.token);
    localStorage.setItem('es_user', JSON.stringify(usuario));
    setToken(data.token);
    setUser(usuario);
    navigate('/dashboard', { replace: true });
  };

  const logout = () => {
    localStorage.removeItem('es_token');
    localStorage.removeItem('es_user');
    setToken(null);
    setUser(null);
    navigate('/login', { replace: true });
  };

  const isAdmin = user?.rol === 'ADMIN';

  return (
    <AuthContext.Provider value={{ user, token, isAuthenticated: !!token, isAdmin, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);