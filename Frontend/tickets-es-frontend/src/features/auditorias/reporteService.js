import httpClient from '../../api/httpClient';

export async function descargarAuditoriaExcel(filtros = {}, token) {
  const tokenActual = token || localStorage.getItem('es_token');
  if (!tokenActual) {
    throw new Error('No hay token de sesión disponible (es_token).');
  }

  const params = new URLSearchParams();
  if (filtros.period) params.set('period', filtros.period);
  if (filtros.from) params.set('from', filtros.from);
  if (filtros.to) params.set('to', filtros.to);
  if (filtros.areaId) params.set('areaId', filtros.areaId);
  if (filtros.userId) params.set('userId', filtros.userId);
  if (filtros.sortDuration) params.set('sortDuration', filtros.sortDuration);

  const baseUrl = (httpClient.defaults.baseURL || 'http://172.16.10.63:8080/api').replace(/\/+$/, '');
  const queryString = params.toString();
  const urlEndpoint = `${baseUrl}/reports/tickets/excel${queryString ? `?${queryString}` : ''}`;

  const response = await fetch(urlEndpoint, {
    method: 'GET',
    headers: {
      Authorization: tokenActual.startsWith('Bearer ') ? tokenActual : `Bearer ${tokenActual}`,
    },
  });

  if (!response.ok) {
    let mensaje = `Error ${response.status} al descargar el Excel.`;
    try {
      const errBody = await response.json();
      mensaje = errBody?.detail || errBody?.message || mensaje;
    } catch {
      // Respuesta sin cuerpo JSON
    }
    throw new Error(mensaje);
  }

  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `informe-tickets-${new Date().toISOString().slice(0, 10)}.xlsx`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
}