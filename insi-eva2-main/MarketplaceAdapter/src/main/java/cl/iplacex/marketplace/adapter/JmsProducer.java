package cl.iplacex.marketplace.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Productor JMS para enviar mensajes a ActiveMQ Artemis.
 *
 * Utiliza Jakarta Messaging API 3.1 para publicar mensajes
 * de texto (JSON) en la cola especificada.
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class JmsProducer {
    private static final Logger logger = LoggerFactory.getLogger(JmsProducer.class);

    private final Connection connection;
    private final Session session;
    private final MessageProducer producer;
    private final ObjectMapper objectMapper;

    /**
     * Constructor que inicializa la conexión JMS.
     *
     * @param brokerUrl URL del broker ActiveMQ Artemis (ej: tcp://localhost:61616)
     * @param queueName Nombre de la cola de destino
     * @throws JMSException Si hay error en la conexión
     */
    public JmsProducer(String brokerUrl, String queueName) throws JMSException {
        logger.info("Inicializando JMS Producer...");
        logger.info("Broker URL: {}", brokerUrl);
        logger.info("Queue: {}", queueName);

        // Crear connection factory
        ActiveMQConnectionFactory connectionFactory = new ActiveMQConnectionFactory(brokerUrl);

        // Crear conexión
        this.connection = connectionFactory.createConnection();
        this.connection.start();

        // Crear sesión (no transaccional, auto-acknowledge)
        this.session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

        // Crear cola
        Queue queue = session.createQueue(queueName);

        // Crear productor
        this.producer = session.createProducer(queue);
        this.producer.setDeliveryMode(DeliveryMode.PERSISTENT); // Mensajes persistentes

        this.objectMapper = new ObjectMapper();

        logger.info("JMS Producer inicializado correctamente");
    }

    /**
     * Envía un mensaje JSON a la cola JMS.
     *
     * @param mensaje Objeto JSON a enviar
     * @throws JMSException Si hay error enviando el mensaje
     */
    public void enviarMensaje(JsonNode mensaje) throws JMSException {
        try {
            // Convertir JsonNode a String
            String mensajeTexto = objectMapper.writeValueAsString(mensaje);

            // Crear mensaje de texto JMS
            TextMessage textMessage = session.createTextMessage(mensajeTexto);

            // Agregar propiedades personalizadas para filtrado
            textMessage.setStringProperty("origen", "MARKETPLACE");
            textMessage.setStringProperty("tipo", "PEDIDO");

            if (mensaje.has("id")) {
                textMessage.setStringProperty("idPedido", mensaje.get("id").asText());
            }

            // Enviar mensaje
            producer.send(textMessage);

            logger.info("Mensaje enviado exitosamente. ID: {}", textMessage.getJMSMessageID());

        } catch (Exception e) {
            logger.error("Error enviando mensaje: {}", e.getMessage(), e);
            throw new JMSException("Error al enviar mensaje: " + e.getMessage());
        }
    }

    /**
     * Cierra los recursos JMS.
     */
    public void cerrar() {
        try {
            if (producer != null) producer.close();
            if (session != null) session.close();
            if (connection != null) connection.close();
            logger.info("Recursos JMS cerrados correctamente");
        } catch (JMSException e) {
            logger.warn("Error cerrando recursos JMS: {}", e.getMessage());
        }
    }
}
