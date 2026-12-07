package cl.duocuc.smartlogix.notificaciones;

import cl.duocuc.smartlogix.notificaciones.consumer.EnvioTrackingKafkaConsumer;
import cl.duocuc.smartlogix.notificaciones.dto.NotificacionRequestDTO;
import cl.duocuc.smartlogix.notificaciones.event.EnvioTrackingKafkaEvent;
import cl.duocuc.smartlogix.notificaciones.model.TipoNotificacion;
import cl.duocuc.smartlogix.notificaciones.service.NotificacionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EnvioTrackingKafkaConsumerTest {

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private EnvioTrackingKafkaConsumer consumer;

    @Test
    void consumirTrackingEnvio_valido_generaAlertaNotificacion() {
        EnvioTrackingKafkaEvent event = EnvioTrackingKafkaEvent.builder()
                .envioId(10L)
                .pedidoId(55L)
                .codigoSeguimiento("SL-998877")
                .estado("EN_TRANSITO")
                .tipoEvento("ENVIO_ESTADO_ACTUALIZADO")
                .mensaje("Despacho en ruta a destino")
                .build();

        consumer.consumirTrackingEnvio(event, 1, 4L);

        ArgumentCaptor<NotificacionRequestDTO> captor = ArgumentCaptor.forClass(NotificacionRequestDTO.class);
        verify(notificacionService, times(1)).crearYEnviar(captor.capture());

        NotificacionRequestDTO req = captor.getValue();
        assertEquals(TipoNotificacion.ALERTA, req.getTipo());
        assertTrue(req.getAsunto().contains("SL-998877"));
        assertEquals("Despacho en ruta a destino", req.getMensaje());
    }

    @Test
    void consumirTrackingEnvio_invalido_lanzaExcepcionParaErrorHandler() {
        EnvioTrackingKafkaEvent invalido = new EnvioTrackingKafkaEvent();
        assertThrows(IllegalArgumentException.class,
                () -> consumer.consumirTrackingEnvio(invalido, 0, 0L));
    }
}
