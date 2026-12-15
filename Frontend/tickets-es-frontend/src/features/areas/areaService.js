import httpClient from '../../api/httpClient';

function normalizarLista(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

export const areaService = {
  // Áreas
  async listar() {
    const { data } = await httpClient.get('/areas');
    return normalizarLista(data);
  },

  async obtenerPorId(id) {
    const { data } = await httpClient.get(`/areas/${id}`);
    return data;
  },

  async crear(payload) {
    const { data } = await httpClient.post('/areas/crear', payload);
    return data;
  },

  async actualizar(id, payload) {
    const { data } = await httpClient.put(`/areas/actualizar/${id}`, payload);
    return data;
  },

  async desactivar(id) {
    await httpClient.delete(`/areas/desactivar/${id}`);
  },

  async activar(id) {
    await httpClient.patch(`/areas/activar/${id}`);
  },

  // Miembros de área
  async listarMiembros() {
    const { data } = await httpClient.get('/area-miembros');
    return normalizarLista(data);
  },

  async obtenerMiembroPorId(id) {
    const { data } = await httpClient.get(`/area-miembros/${id}`);
    return data;
  },

  async agregarMiembro(payload) {
    const { data } = await httpClient.post('/area-miembros/crear', payload);
    return data;
  },

  async actualizarMiembro(id, payload) {
    const { data } = await httpClient.put(`/area-miembros/actualizar/${id}`, payload);
    return data;
  },

  async desactivarMiembro(id) {
    await httpClient.delete(`/area-miembros/desactivar/${id}`);
  },

  async activarMiembro(id) {
    await httpClient.patch(`/area-miembros/activar/${id}`);
  },
};