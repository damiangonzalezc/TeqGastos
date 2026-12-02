package cl.duoc.teqgastos.gastos.model;

/** Enumeraciones del dominio de gastos (mismos nombres que en la app Android). */
public final class Enums {

    private Enums() {
    }

    /** Categorías con su tope por comprobante en pesos chilenos. */
    public enum Categoria {
        COMBUSTIBLE("Combustible", 60_000),
        PEAJE("Peaje", 15_000),
        ESTACIONAMIENTO("Estacionamiento", 10_000),
        ALIMENTACION("Alimentación", 12_000),
        ALOJAMIENTO("Alojamiento", 70_000),
        INSUMOS("Insumos urgentes", 50_000);

        private final String etiqueta;
        private final int tope;

        Categoria(String etiqueta, int tope) {
            this.etiqueta = etiqueta;
            this.tope = tope;
        }

        public String getEtiqueta() { return etiqueta; }
        public int getTope() { return tope; }
    }

    public enum MedioPago {
        FONDO_POR_RENDIR,
        TARJETA_CORPORATIVA,
        DINERO_PROPIO
    }

    public enum EstadoGasto {
        PENDIENTE,
        APROBADO,
        OBSERVADO,
        RECHAZADO,
        PAGADO
    }

    public enum Rol {
        TECNICO,
        JEFATURA,
        FINANZAS
    }
}
