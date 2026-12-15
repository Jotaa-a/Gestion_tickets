import httpClient from '../../api/httpClient';

function normalizarLista(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.usuarios)) return data.usuarios;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

export const usuarioService = {
  async listar() {
    const { data } = await httpClient.get('/usuarios');
    return normalizarLista(data);
  },

  async obtenerPorId(id) {
    const { data } = await httpClient.get(`/usuarios/${id}`);
    return data;
  },

  async crear(payload) {
    const { data } = await httpClient.post('/usuarios/crear', payload);
    return data;
  },

  async actualizar(id, payload) {
    const { data } = await httpClient.put(`/usuarios/actualizar/${id}`, payload);
    return data;
  },

  async desactivar(id) {
    await httpClient.delete(`/usuarios/desactivar/${id}`);
  },

  async activar(id) {
    await httpClient.put(`/usuarios/activar/${id}`);
  },
};