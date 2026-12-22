package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.reports.AreaReporteItem;
import com.ES.tickets.dto.reports.TicketDurationItem;
import com.ES.tickets.dto.reports.TicketReporteResponse;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.enums.PeriodoInforme;
import com.ES.tickets.mapper.ItemsMapper;
import com.ES.tickets.repository.TicketReporteRepository;
import com.ES.tickets.service.TicketReporteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TicketReportServiceImpl implements TicketReporteService {

    private final TicketReporteRepository reporteRepo;

    @Override
    @PreAuthorize("@adminSecurity.isAdmin(authentication)")
    public TicketReporteResponse generarInforme (
            PeriodoInforme period, LocalDateTime from,
            LocalDateTime to, Long areaId,
            Long userId, String sortDuration
    ) {
        PeriodoInforme periodoEfectivo = period != null ? period : PeriodoInforme.LAST_MONTH;

        LocalDateTime hasta = (periodoEfectivo == PeriodoInforme.CUSTOM && to != null)
                ? to
                : LocalDateTime.now();

        LocalDateTime desde = periodoEfectivo.calcularDesde(hasta, from);

        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Debe indicar las fechas 'from' y 'to' para el periodo CUSTOM.");
        }
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial ('from') no puede ser posterior a la final ('to').");
        }

        List<Ticket> tickets = reporteRepo.buscarParaInforme(desde, hasta, areaId, userId);

        List<TicketDurationItem> items = tickets.stream()
                .map(ItemsMapper::mapearItem)
                .toList();

        boolean ascendente = "ASC".equalsIgnoreCase(sortDuration);

        Comparator<Double> comparadorHoras = ascendente
                ? Double::compareTo
                : (a, b) -> b.compareTo(a);

        Comparator<TicketDurationItem> comparadorDuracion = Comparator.comparing(
                TicketDurationItem::duracionSolucionHoras,
                Comparator.nullsLast(comparadorHoras)
        );

        List<TicketDurationItem> ticketsOrdenados = items.stream()
                .sorted(comparadorDuracion)
                .toList();

        List<Double> duracionesValidas = items.stream()
                .map(TicketDurationItem::duracionSolucionHoras)
                .filter(Objects::nonNull)
                .toList();

        Double tiempoMedioGlobal = calcularPromedio(duracionesValidas);

        Map<Long, List<TicketDurationItem>> porAreaMap = items.stream()
                .collect(Collectors.groupingBy(TicketDurationItem::areaId));

        List<AreaReporteItem> porArea = porAreaMap.entrySet().stream()
                .map(entry -> {
                    List<TicketDurationItem> listaArea = entry.getValue();
                    String nombreArea = listaArea.isEmpty() ? "Sin área" : listaArea.get(0).areaNombre();
                    long resueltosArea = listaArea.stream()
                            .filter(t -> t.duracionSolucionHoras() != null)
                            .count();
                    Double promedioArea = calcularPromedio(
                            listaArea.stream()
                                    .map(TicketDurationItem::duracionSolucionHoras)
                                    .filter(Objects::nonNull)
                                    .toList()
                    );
                    return new AreaReporteItem(
                            entry.getKey(),
                            nombreArea,
                            listaArea.size(),
                            resueltosArea,
                            promedioArea
                    );
                })
                .sorted(Comparator.comparing(AreaReporteItem::totalTickets).reversed())
                .toList();

        return new TicketReporteResponse(
                desde,
                hasta,
                tickets.size(),
                duracionesValidas.size(),
                tiempoMedioGlobal,
                porArea,
                ticketsOrdenados
        );
    }

    private Double calcularPromedio(List<Double> valores) {
        if (valores == null || valores.isEmpty()) {
            return null;
        }

        double suma = valores.stream().mapToDouble(Double::doubleValue).sum();
        return Math.round((suma / valores.size()) * 100.0) / 100.0;
    }
}
