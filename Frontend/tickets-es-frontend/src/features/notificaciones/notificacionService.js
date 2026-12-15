import httpClient from '../../api/httpClient';

function normalizarLista(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.notificaciones)) return data.notificaciones;
  return [];
}

export const notificacionService = {
  async listarPorUsuario(usuarioId, { soloNoLeidas = false, page = 0, size = 10 } = {}) {
    const { data } = await httpClient.get(`/notificaciones/usuario/${usuarioId}`, {
      params: { soloNoLeidas, page, size },
    });
    return normalizarLista(data);
  },

  async contarNoLeidas(usuarioId) {
    const { data } = await httpClient.get(
      `/notificaciones/usuario/${usuarioId}/no-leidas/count`
    );
    return Number(data?.noLeidas ?? 0);
  },

  async marcarLeida(notificacionId) {
    const { data } = await httpClient.patch(`/notificaciones/${notificacionId}/leer`);
    return data;
  },

  async marcarTodasLeidas(usuarioId, { page = 0, size = 10 } = {}) {
    const { data } = await httpClient.patch(
      `/notificaciones/usuario/${usuarioId}/leer-todas`,
      null,
      { params: { page, size } }
    );
    return data;
  },
};
