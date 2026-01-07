package cl.iplacex.marketplace.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Content Enricher - Patrón de integración empresarial.
 *
 * Enriquece los mensajes de pedidos del Marketplace agregando
 * información adicional (costo de envío) obtenida de otro servicio.
 *
 * Patrón: Content Enricher (Enterprise Integration Patterns)
 * - Recibe un mensaje con información básica
 * - Consulta servicios externos para obtener datos adicionales
 * - Retorna el mensaje enriquecido con la información completa
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class ContentEnricher {
    private static final Logger logger = LoggerFactory.getLogger(ContentEnricher.class);

    private final MarketplaceClient client;
    private final ObjectMapper objectMapper;

    public ContentEnricher(MarketplaceClient client) {
        this.client = client;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Enriquece un pedido agregando el costo de envío.
     *
     * Proceso:
     * 1. Extrae el ID del pedido
     * 2. Consulta el servicio de costo de envío
     * 3. Agrega el campo 'costoEnvio' al pedido original
     * 4. Retorna el pedido enriquecido
     *
     * @param pedido Pedido original del Marketplace
     * @return Pedido enriquecido con costo de envío
     * @throws IOException Si hay error consultando el servicio
     */
    public JsonNode enriquecerConCostoEnvio(JsonNode pedido) throws IOException {
        String idPedido = pedido.get("id").asText();

        logger.debug("Enriqueciendo pedido: {}", idPedido);

        // Obtener costo de envío desde el servicio
        JsonNode costoEnvioResponse = client.obtenerCostoEnvio(idPedido);

        // Crear una copia mutable del pedido original
        ObjectNode pedidoEnriquecido = pedido.deepCopy();

        // Agregar el costo de envío al pedido
        double costoEnvio = costoEnvioResponse.get("costoEnvio").asDouble();
        String moneda = costoEnvioResponse.get("moneda").asText();

        pedidoEnriquecido.put("costoEnvio", costoEnvio);
        pedidoEnriquecido.put("monedaEnvio", moneda);

        logger.info("Pedido {} enriquecido con costo de envío: {} {}", idPedido, costoEnvio, moneda);

        return pedidoEnriquecido;
    }
}
