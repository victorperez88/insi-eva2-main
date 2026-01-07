package cl.iplacex.translator.marketplace;

import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Aplicación Translator para convertir pedidos del Marketplace al Modelo Canónico.
 *
 * Responsabilidades:
 * 1. Consumir mensajes de la cola vpe_mkp_pedidos (JSON enriquecido del Marketplace)
 * 2. Transformar el formato JSON del Marketplace al Modelo Canónico
 * 3. Publicar el mensaje transformado en la cola vpe_pedidos
 *
 * Patrón: Message Translator (Enterprise Integration Patterns)
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class MarketplaceTranslatorApp {
    private static final Logger logger = LoggerFactory.getLogger(MarketplaceTranslatorApp.class);

    private static volatile boolean running = true;

    public static void main(String[] args) {
        logger.info("=== Marketplace Translator ===");
        logger.info("Iniciando servicio de traducción Marketplace → Modelo Canónico");

        String brokerUrl = System.getProperty("broker.url", "tcp://localhost:61616");
        String inputQueue = "vpe_mkp_pedidos";
        String outputQueue = "vpe_pedidos";

        logger.info("Broker URL: {}", brokerUrl);
        logger.info("Cola entrada: {}", inputQueue);
        logger.info("Cola salida: {}", outputQueue);

        // Agregar shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Recibida señal de apagado...");
            running = false;
        }));

        Connection connection = null;

        try {
            // Crear connection factory
            ActiveMQConnectionFactory connectionFactory = new ActiveMQConnectionFactory(brokerUrl);

            // Crear conexión
            connection = connectionFactory.createConnection();
            connection.start();

            // Crear sesión
            Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);

            // Crear colas
            Queue inputQueueObj = session.createQueue(inputQueue);
            Queue outputQueueObj = session.createQueue(outputQueue);

            // Crear consumidor y productor
            MessageConsumer consumer = session.createConsumer(inputQueueObj);
            MessageProducer producer = session.createProducer(outputQueueObj);
            producer.setDeliveryMode(DeliveryMode.PERSISTENT);

            // Crear translator
            MessageTranslator translator = new MessageTranslator();

            logger.info("Translator iniciado. Esperando mensajes...");

            int procesados = 0;

            // Loop principal
            while (running) {
                try {
                    // Recibir mensaje (timeout de 1 segundo para permitir shutdown graceful)
                    Message message = consumer.receive(1000);

                    if (message instanceof TextMessage textMessage) {
                        String inputJson = textMessage.getBody(String.class);
                        logger.info("Mensaje recibido. JMS ID: {}", message.getJMSMessageID());
                        logger.debug("Contenido: {}", inputJson);

                        // Traducir al modelo canónico
                        String canonicalJson = translator.translateToCanonical(inputJson);

                        // Crear mensaje de salida
                        TextMessage outputMessage = session.createTextMessage(canonicalJson);
                        outputMessage.setStringProperty("origen", "MARKETPLACE");
                        outputMessage.setStringProperty("tipo", "PEDIDO_CANONICO");

                        // Enviar mensaje traducido
                        producer.send(outputMessage);

                        procesados++;
                        logger.info("Mensaje traducido y enviado. Total procesados: {}", procesados);

                    } else if (message != null) {
                        logger.warn("Mensaje recibido no es TextMessage: {}", message.getClass().getName());
                    }

                } catch (Exception e) {
                    logger.error("Error procesando mensaje: {}", e.getMessage(), e);
                }
            }

            logger.info("Finalizando translator. Total mensajes procesados: {}", procesados);

            // Cerrar recursos
            consumer.close();
            producer.close();
            session.close();

        } catch (Exception e) {
            logger.error("Error fatal en translator: {}", e.getMessage(), e);
            System.exit(1);
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                    logger.info("Conexión cerrada");
                } catch (JMSException e) {
                    logger.warn("Error cerrando conexión: {}", e.getMessage());
                }
            }
        }
    }
}
