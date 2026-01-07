package cl.iplacex.tiendaweb.ext.jms;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de JMS para integración con ActiveMQ Artemis.
 *
 * Configura la conexión al broker de mensajería para publicar
 * pedidos de TiendaWeb en la cola vpe_web_pedidos.
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
@Configuration
public class JmsConfig {

    @Value("${jms.broker.url:tcp://localhost:61616}")
    private String brokerUrl;

    /**
     * Crea el ConnectionFactory para ActiveMQ Artemis.
     *
     * @return ConnectionFactory configurado
     * @throws JMSException Si hay error en la configuración
     */
    @Bean
    public ConnectionFactory connectionFactory() throws JMSException {
        ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(brokerUrl);

        // Configuraciones opcionales
        factory.setReconnectAttempts(5);
        factory.setRetryInterval(1000);

        return factory;
    }

    /**
     * Bean para el nombre de la cola de pedidos web.
     *
     * @return Nombre de la cola
     */
    @Bean
    public String webPedidosQueueName() {
        return "vpe_web_pedidos";
    }
}
