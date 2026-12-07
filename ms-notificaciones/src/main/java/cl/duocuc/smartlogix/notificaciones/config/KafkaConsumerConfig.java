package cl.duocuc.smartlogix.notificaciones.config;

import cl.duocuc.smartlogix.notificaciones.event.EnvioTrackingKafkaEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuración del consumidor Apache Kafka en ms-notificaciones.
 * Utiliza su propio Consumer Group ('smartlogix-notificaciones-group') para procesar
 * alertas de tracking de envíos de forma desacoplada respecto a ms-auditoria.
 */
@Slf4j
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092,localhost:9093}")
    private String bootstrapServers = "localhost:9092,localhost:9093";

    @Value("${spring.kafka.consumer.group-id:smartlogix-notificaciones-group}")
    private String groupId = "smartlogix-notificaciones-group";

    @Bean
    public ConsumerFactory<String, EnvioTrackingKafkaEvent> envioTrackingConsumerFactory() {
        JsonDeserializer<EnvioTrackingKafkaEvent> jsonDeserializer =
                new JsonDeserializer<>(EnvioTrackingKafkaEvent.class, false);
        jsonDeserializer.addTrustedPackages("*");

        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);

        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, EnvioTrackingKafkaEvent> envioTrackingKafkaListenerContainerFactory(
            ConsumerFactory<String, EnvioTrackingKafkaEvent> envioTrackingConsumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, EnvioTrackingKafkaEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(envioTrackingConsumerFactory);
        factory.setCommonErrorHandler(new DefaultErrorHandler((record, ex) ->
                log.error("[Kafka ErrorHandler - ms-notificaciones] Error procesando tracking tras reintentos. topic={}, partition={}, offset={}, causa={}",
                        record.topic(), record.partition(), record.offset(), ex.getMessage()),
                new FixedBackOff(2000L, 2L)
        ));
        factory.setConcurrency(2);
        return factory;
    }
}
