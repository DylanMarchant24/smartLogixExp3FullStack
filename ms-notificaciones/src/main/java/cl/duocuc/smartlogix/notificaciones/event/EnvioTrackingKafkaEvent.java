package cl.duocuc.smartlogix.notificaciones.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO tipado para eventos recibidos desde el tópico Kafka 'smartlogix.envios.tracking'.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvioTrackingKafkaEvent {

    private Long envioId;
    private Long pedidoId;
    private String codigoSeguimiento;
    private String transportista;
    private String direccionDestino;
    private String estado;
    private String tipoEvento;
    private String fechaHora;
    private String mensaje;
}
