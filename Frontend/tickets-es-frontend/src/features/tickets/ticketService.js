import httpClient from '../../api/httpClient';

export const ESTADOS_TICKET = [
  'PENDIENTE',
  'ASIGNADO',
  'EN_PROGRESO',
  'RESUELTO',
  'CERRADO',
  'CANCELADO',
];

export const ESTADOS_ACTIVOS = ['PENDIENTE', 'ASIGNADO', 'EN_PROGRESO'];

export const PRIORIDADES_TICKET = ['BAJA', 'MEDIA', 'ALTA', 'CRITICA'];

export const ticketService = {
  async listar(params = {}) {
    const { data } = await httpClient.get('/tickets', { params });
    return Array.isArray(data) ? data : data?.content ?? [];
  },

  async obtenerPorId(id) {
    const { data } = await httpClient.get(`/tickets/${id}`);
    return data;
  },

  async crear(datosObj, archivoFile) {
    const formData = new FormData();

    // TicketController recibe @RequestPart("datos") String datosJson
    formData.append(
      'datos',
      new Blob([JSON.stringify(datosObj)], { type: 'application/json' })
    );

    if (archivoFile) {
      formData.append('archivo', archivoFile);
    }

    const { data } = await httpClient.post('/tickets/nuevo-ticket', formData);
    return data;
  },

  async cambiarEstado(ticketId, payload) {
    const { data } = await httpClient.patch(`/tickets/${ticketId}/estado`, payload);
    return data;
  },

  async asignar(ticketId, payload) {
    const { data } = await httpClient.put(`/tickets/${ticketId}/asignar`, payload);
    return data;
  },

  async reasignar(ticketId, payload) {
    const { data } = await httpClient.patch(`/tickets/${ticketId}/reasignar`, payload);
    return data;
  },

  async listarComentarios(ticketId) {
    const { data } = await httpClient.get(`/tickets/${ticketId}/comentarios`);
    return Array.isArray(data) ? data : data?.content ?? [];
  },

  async agregarComentario(ticketId, payload) {
    const { data } = await httpClient.post(`/tickets/${ticketId}/comentarios`, payload);
    return data;
  },

  async listarAdjuntos(ticketId) {
    const { data } = await httpClient.get(`/tickets/${ticketId}/adjuntos`);
    return Array.isArray(data) ? data : data?.content ?? [];
  },

  async subirAdjunto(ticketId, archivoFile) {
    const formData = new FormData();
    formData.append('archivo', archivoFile);
    const { data } = await httpClient.post(`/tickets/${ticketId}/adjuntos`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  async descargarAdjunto(ticketId, adjuntoId, fallbackName = 'adjunto') {
    const response = await httpClient.get(
      `/tickets/${ticketId}/adjuntos/${adjuntoId}/descargar`,
      { responseType: 'blob' }
    );

    const disposition = response.headers['content-disposition'];
    let filename = fallbackName;
    if (disposition && disposition.includes('filename=')) {
      filename = disposition.split('filename=')[1].replace(/["']/g, '').trim();
    }

    const url = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};

