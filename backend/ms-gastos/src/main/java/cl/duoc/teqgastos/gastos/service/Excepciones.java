package cl.duoc.teqgastos.gastos.service;

public final class Excepciones {

    private Excepciones() {
    }

    /** 404 */
    public static class NoEncontrado extends RuntimeException {
        public NoEncontrado(String mensaje) { super(mensaje); }
    }

    /** 409: comprobante repetido. */
    public static class Duplicado extends RuntimeException {
        public Duplicado(String mensaje) { super(mensaje); }
    }

    /** 400: regla de negocio no cumplida. */
    public static class ReglaNegocio extends RuntimeException {
        public ReglaNegocio(String mensaje) { super(mensaje); }
    }

    /** 403: el usuario no puede hacer esa acción. */
    public static class NoPermitido extends RuntimeException {
        public NoPermitido(String mensaje) { super(mensaje); }
    }

    /** 503: ms-usuarios no responde. */
    public static class ServicioNoDisponible extends RuntimeException {
        public ServicioNoDisponible(String mensaje) { super(mensaje); }
    }
}
