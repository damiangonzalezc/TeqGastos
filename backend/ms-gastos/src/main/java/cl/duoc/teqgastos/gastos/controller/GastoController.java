package cl.duoc.teqgastos.gastos.controller;

import cl.duoc.teqgastos.gastos.dto.Dtos.CambioEstadoRequest;
import cl.duoc.teqgastos.gastos.dto.Dtos.GastoRequest;
import cl.duoc.teqgastos.gastos.dto.Dtos.GastoResponse;
import cl.duoc.teqgastos.gastos.dto.Dtos.HistorialResponse;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.service.CsvExporter;
import cl.duoc.teqgastos.gastos.service.GastoService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/gastos")
public class GastoController {

    private final GastoService service;

    public GastoController(GastoService service) {
        this.service = service;
    }

    @Operation(summary = "Lista gastos. Filtros opcionales: tecnico (correo) o estado (uno o varios)")
    @GetMapping
    public List<GastoResponse> listar(@RequestParam(required = false) String tecnico,
                                      @RequestParam(name = "estado", required = false) List<EstadoGasto> estados) {
        return service.listar(tecnico, estados).stream().map(GastoResponse::de).toList();
    }

    @Operation(summary = "Obtiene un gasto")
    @GetMapping("/{id}")
    public GastoResponse obtener(@PathVariable Long id) {
        return GastoResponse.de(service.obtener(id));
    }

    @Operation(summary = "Historial de auditoría de un gasto")
    @GetMapping("/{id}/historial")
    public List<HistorialResponse> historial(@PathVariable Long id) {
        return service.historial(id).stream().map(HistorialResponse::de).toList();
    }

    @Operation(summary = "Registra un gasto (valida tope, plazo y comprobante duplicado)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GastoResponse crear(@Valid @RequestBody GastoRequest req) {
        return GastoResponse.de(service.crear(req));
    }

    @Operation(summary = "El técnico corrige un gasto observado; vuelve a Pendiente")
    @PutMapping("/{id}")
    public GastoResponse corregir(@PathVariable Long id, @RequestParam String autor,
                                  @Valid @RequestBody GastoRequest req) {
        return GastoResponse.de(service.corregir(id, req, autor));
    }

    @Operation(summary = "Aprobar, observar, rechazar (jefatura) o registrar pago (finanzas)")
    @PatchMapping("/{id}/estado")
    public GastoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest req) {
        return GastoResponse.de(service.cambiarEstado(id, req));
    }

    @Operation(summary = "El técnico elimina un gasto pendiente u observado")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @RequestParam String autor) {
        service.eliminar(id, autor);
    }

    @Operation(summary = "CSV con gastos aprobados y pagados para el ERP")
    @GetMapping(value = "/exportar", produces = "text/csv")
    public ResponseEntity<String> exportar() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=teqgastos_erp.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(CsvExporter.generar(service.exportables()));
    }
}
