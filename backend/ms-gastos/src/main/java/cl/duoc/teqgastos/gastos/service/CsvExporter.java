package cl.duoc.teqgastos.gastos.service;

import cl.duoc.teqgastos.gastos.model.Gasto;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Genera el CSV que Finanzas carga en el sistema contable (separador ";"). */
public final class CsvExporter {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private CsvExporter() {
    }

    public static String generar(List<Gasto> gastos) {
        StringBuilder sb = new StringBuilder("id;fecha;tecnico;categoria;medio_pago;proveedor;n_comprobante;monto_clp;estado\n");
        for (Gasto g : gastos) {
            sb.append(g.getId()).append(';')
                    .append(g.getFecha().format(FMT)).append(';')
                    .append(g.getTecnicoEmail()).append(';')
                    .append(g.getCategoria()).append(';')
                    .append(g.getMedioPago()).append(';')
                    .append(g.getProveedor().replace(';', ',')).append(';')
                    .append(g.getNumeroComprobante()).append(';')
                    .append(g.getMonto()).append(';')
                    .append(g.getEstado()).append('\n');
        }
        return sb.toString();
    }
}
