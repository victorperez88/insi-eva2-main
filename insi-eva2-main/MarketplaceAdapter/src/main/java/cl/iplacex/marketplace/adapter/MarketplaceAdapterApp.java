package cl.iplacex.marketplace.adapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Aplicación principal del Adapter de Marketplace.
 *
 * Responsabilidades:
 * 1. Consumir servicio REST del Marketplace (/orders/today)
 * 2. Enriquecer cada pedido con el costo de envío (/orders/{id}/shipping-cost)
 * 3. Publicar los mensajes enriquecidos en la cola vpe_mkp_pedidos
 *
 * Este componente actúa como Content Enricher en el patrón de integración empresarial.
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class MarketplaceAdapterApp {
    private static final Logger logger = LoggerFactory.getLogger(MarketplaceAdapterApp.class);

    public static void main(String[] args) {
        logger.info("=== Marketplace Adapter - Content Enricher ===");
        logger.info("Iniciando proceso de extracción y enriquecimiento de pedidos del Marketplace");

        try {
            // Configuración
            String marketplaceUrl = System.getProperty("marketplace.url", "http://localhost:8091");
            String brokerUrl = System.getProperty("broker.url", "tcp://localhost:61616");
            String queueName = "vpe_mkp_pedidos";

            logger.info("Marketplace URL: {}", marketplaceUrl);
            logger.info("Broker URL: {}", brokerUrl);
            logger.info("Cola destino: {}", queueName);

            // Crear instancias de los componentes
            MarketplaceClient marketplaceClient = new MarketplaceClient(marketplaceUrl);
            ContentEnricher enricher = new ContentEnricher(marketplaceClient);
            JmsProducer jmsProducer = new JmsProducer(brokerUrl, queueName);

            // Ejecutar el proceso
            logger.info("Obteniendo pedidos del día desde Marketplace...");
            var pedidos = marketplaceClient.obtenerPedidosDelDia();
            logger.info("Se obtuvieron {} pedidos", pedidos.size());

            int procesados = 0;
            int errores = 0;

            for (var pedido : pedidos) {
                try {
                    logger.info("Procesando pedido ID: {}", pedido.get("id").asText());

                    // Enriquecer con costo de envío
                    var pedidoEnriquecido = enricher.enriquecerConCostoEnvio(pedido);

                    // Publicar en JMS
                    jmsProducer.enviarMensaje(pedidoEnriquecido);

                    procesados++;
                    logger.info("Pedido {} procesado y enviado exitosamente", pedido.get("id").asText());

                } catch (Exception e) {
                    errores++;
                    logger.error("Error procesando pedido {}: {}", pedido.get("id").asText(), e.getMessage(), e);
                }
            }

            // Cerrar recursos
            jmsProducer.cerrar();

            logger.info("=== Proceso completado ===");
            logger.info("Pedidos procesados: {}", procesados);
            logger.info("Errores: {}", errores);

        } catch (Exception e) {
            logger.error("Error fatal en la aplicación: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
