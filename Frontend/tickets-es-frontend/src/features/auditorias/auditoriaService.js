import httpClient from '../../api/httpClient';

function normalizarRespuesta(data) {
  if (Array.isArray(data)) {
    return {
      items: data,
      totalElements: data.length,
      totalPages: 1,
    };
  }
  const items = Array.isArray(data?.content)
    ? data.content
    : Array.isArray(data?.registros)
    ? data.registros
    : Array.isArray(data?.items)
    ? data.items
    : [];

  return {
    items,
    totalElements: Number(data?.totalElements ?? items.length),
    totalPages: Number(data?.totalPages ?? 1),
  };
}

export const auditoriaService = {
  async listar({ page = 0, size = 10, accion = '', q = '' } = {}) {
    const params = { page, size };
    if (accion) params.accion = accion;
    if (q?.trim()) params.q = q.trim();

    try {
      const { data } = await httpClient.get('/auditoria', { params });
      return normalizarRespuesta(data);
    } catch (err) {
      if (err?.status === 404) {
        const { data } = await httpClient.get('/auditorias', { params });
        return normalizarRespuesta(data);
      }
      throw err;
    }
  },
};