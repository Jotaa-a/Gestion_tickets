import axios from 'axios';

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://172.16.10.63:8080/api',
  timeout: 15000,
});

// Antes de cada petición: adjuntar el JWT si existe
httpClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('es_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

httpClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (!error.response) {
      return Promise.reject({
        status: 0,
        title: 'No se pudo conectar con el servidor',
        detail: 'Verifica que Spring Boot esté corriendo en el puerto 8080.',
      });
    }

    const { status, data } = error.response;

    if (status === 401) {
      localStorage.removeItem('es_token');
      localStorage.removeItem('es_user');
      if (!window.location.pathname.includes('/login')) {
        window.dispatchEvent(new Event('auth:unauthorized'));
      }
    }

    return Promise.reject({
      status,
      title: data?.title || 'Error en la solicitud',
      detail: data?.detail || 'Ocurrió un problema al procesar la operación.',
      errores: data?.errores || null,
    });
  }
);

export default httpClient;