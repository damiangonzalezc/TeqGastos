package cl.duoc.teqgastos.gastos;

import cl.duoc.teqgastos.gastos.controller.GastoController;
import cl.duoc.teqgastos.gastos.model.Enums.Categoria;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.MedioPago;
import cl.duoc.teqgastos.gastos.model.Gasto;
import cl.duoc.teqgastos.gastos.service.Excepciones;
import cl.duoc.teqgastos.gastos.service.GastoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GastoController.class)
class GastoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GastoService service;

    private static String json(String fecha) {
        return """
                {"categoria":"PEAJE","medioPago":"DINERO_PROPIO","monto":3200,"fecha":"%s",
                 "proveedor":"Autopista del Itata","numeroComprobante":"48213","fotoUri":"content://foto",
                 "tecnicoEmail":"tecnico@teqmed.cl"}""".formatted(fecha);
    }

    @Test
    void crearDevuelve201() throws Exception {
        Gasto g = new Gasto();
        g.setId(7L);
        g.setCategoria(Categoria.PEAJE);
        g.setMedioPago(MedioPago.DINERO_PROPIO);
        g.setMonto(3200);
        g.setFecha(LocalDate.now());
        g.setProveedor("AUTOPISTA DEL ITATA");
        g.setNumeroComprobante("48213");
        g.setTecnicoEmail("tecnico@teqmed.cl");
        g.setEstado(EstadoGasto.PENDIENTE);
        g.setCreadoEn(LocalDateTime.now());
        when(service.crear(any())).thenReturn(g);

        mvc.perform(post("/api/gastos").contentType(MediaType.APPLICATION_JSON).content(json(LocalDate.now().toString())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    void comprobanteDuplicadoDevuelve409() throws Exception {
        when(service.crear(any())).thenThrow(new Excepciones.Duplicado("Este comprobante ya fue rendido"));

        mvc.perform(post("/api/gastos").contentType(MediaType.APPLICATION_JSON).content(json(LocalDate.now().toString())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Este comprobante ya fue rendido"));
    }

    @Test
    void sinCamposObligatoriosDevuelve400() throws Exception {
        mvc.perform(post("/api/gastos").contentType(MediaType.APPLICATION_JSON).content("{\"monto\":3200}"))
                .andExpect(status().isBadRequest());
    }
}
