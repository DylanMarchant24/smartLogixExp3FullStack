package cl.duocuc.smartlogix.notificaciones.consumer;

import cl.duocuc.smartlogix.notificaciones.dto.NotificacionRequestDTO;
import cl.duocuc.smartlogix.notificaciones.event.EnvioTrackingKafkaEvent;
import cl.duocuc.smartlogix.notificaciones.model.TipoNotificacion;
import cl.duocuc.smartlogix.notificaciones.service.NotificacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka para notificaciones de tracking de envíos.
 * Pertenece al Consumer Group 'smartlogix-notificaciones-group', independiente de 'smartlogix-auditoria-group'.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvioTrackingKafkaConsumer {

    private final NotificacionService notificacionService;

    @KafkaListener(
            topics = "${mensajeria.kafka.topics.envios-tracking:smartlogix.envios.tracking}",
            groupId = "${spring.kafka.consumer.group-id:smartlogix-notificaciones-group}",
            containerFactory = "envioTrackingKafkaListenerContainerFactory"
    )
    public void consumirTrackingEnvio(
            @Payload EnvioTrackingKafkaEvent event,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, required = false, defaultValue = "0") int partition,
            @Header(name = KafkaHeaders.OFFSET, required = false, defaultValue = "0") long offset) {

        if (event == null || (event.getCodigoSeguimiento() == null && event.getPedidoId() == null)) {
            throw new IllegalArgumentException("Payload de tracking de envío inválido o incompleto");
        }

        log.info("[Kafka Consumer - ms-notificaciones] Tracking recibido (partición={}, offset={}): {}",
                partition, offset, event);

        String asunto = "Actualización de envío " + (event.getCodigoSeguimiento() != null ? event.getCodigoSeguimiento() : "#" + event.getPedidoId());
        String detalle = event.getMensaje() != null
                ? event.getMensaje()
                : "Estado actual de despacho: " + event.getEstado();

        NotificacionRequestDTO request = new NotificacionRequestDTO(
                "tracking@smartlogix.cl",
                TipoNotificacion.ALERTA,
                asunto,
                detalle
        );
        notificacionService.crearYEnviar(request);
        log.info("[Kafka Consumer - ms-notificaciones] Alerta de tracking generada para pedido={}", event.getPedidoId());
    }
}
