package cl.iplacex.tiendaweb.ext.jms;

import jakarta.annotation.PreDestroy;
import jakarta.jms.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Servicio productor JMS para publicar pedidos en ActiveMQ Artemis.
 *
 * Publica mensajes XML de pedidos en la cola vpe_web_pedidos
 * para ser consumidos por el WebTranslator.
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
@Service
public class JmsProducerService {
    private static final Logger logger = LoggerFactory.getLogger(JmsProducerService.class);

    private final ConnectionFactory connectionFactory;
    private final String queueName;
    private Connection connection;
    private Session session;
    private MessageProducer producer;

    @Autowired
    public JmsProducerService(ConnectionFactory connectionFactory, String webPedidosQueueName) {
        this.connectionFactory = connectionFactory;
        this.queueName = webPedidosQueueName;
        initialize();
    }

    /**
     * Inicializa la conexión JMS.
     */
    private void initialize() {
        try {
            logger.info("Inicializando JMS Producer...");

            // Crear conexión
            connection = connectionFactory.createConnection();
            connection.start();

            // Crear sesión
            session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

            // Crear cola
            Queue queue = session.createQueue(queueName);

            // Crear productor
            producer = session.createProducer(queue);
            producer.setDeliveryMode(DeliveryMode.PERSISTENT);

            logger.info("JMS Producer inicializado correctamente en cola: {}", queueName);

        } catch (JMSException e) {
            logger.error("Error inicializando JMS Producer: {}", e.getMessage(), e);
            throw new RuntimeException("No se pudo inicializar el productor JMS", e);
        }
    }

    /**
     * Publica un pedido XML en la cola JMS.
     *
     * @param pedidoXml XML del pedido a publicar
     */
    public void publicarPedido(String pedidoXml) {
        try {
            if (producer == null) {
                logger.warn("Producer no inicializado. Reintentando inicialización...");
                initialize();
            }

            // Crear mensaje de texto
            TextMessage message = session.createTextMessage(pedidoXml);

            // Agregar propiedades
            message.setStringProperty("origen", "TIENDAWEB");
            message.setStringProperty("tipo", "PEDIDO");
            message.setLongProperty("timestamp", System.currentTimeMillis());

            // Enviar mensaje
            producer.send(message);

            logger.info("Pedido publicado en cola JMS. Message ID: {}", message.getJMSMessageID());
            logger.debug("Contenido XML: {}", pedidoXml);

        } catch (JMSException e) {
            logger.error("Error publicando pedido en JMS: {}", e.getMessage(), e);
            throw new RuntimeException("Error al publicar pedido en JMS", e);
        }
    }

    /**
     * Cierra los recursos JMS al destruir el bean.
     */
    @PreDestroy
    public void cleanup() {
        try {
            if (producer != null) {
                producer.close();
                logger.info("Producer cerrado");
            }
            if (session != null) {
                session.close();
                logger.info("Session cerrada");
            }
            if (connection != null) {
                connection.close();
                logger.info("Connection cerrada");
            }
        } catch (JMSException e) {
            logger.warn("Error cerrando recursos JMS: {}", e.getMessage());
        }
    }
}
