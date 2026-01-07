package cl.iplacex.translator.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Traductor de mensajes del formato Marketplace al Modelo Canónico.
 *
 * Realiza la transformación de estructura de datos entre dos formatos JSON diferentes,
 * mapeando campos y restructurando la información según el esquema canónico definido.
 *
 * Mapeo de campos:
 * - Marketplace.id → Canónico.metadatos.idOriginal
 * - Marketplace.fecha → Canónico.fechaPedido
 * - Marketplace.cliente → Canónico.cliente (con separación nombre/apellido)
 * - Marketplace.direccion → Canónico.direccionEntrega
 * - Marketplace.items → Canónico.items (con cálculo de subtotales)
 * - Marketplace.montoTotal + costoEnvio → Canónico.montos
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class MessageTranslator {
    private static final Logger logger = LoggerFactory.getLogger(MessageTranslator.class);
    private final ObjectMapper objectMapper;

    public MessageTranslator() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * Traduce un mensaje JSON del Marketplace al Modelo Canónico.
     *
     * @param marketplaceJson JSON del pedido del Marketplace (enriquecido)
     * @return JSON en formato del Modelo Canónico
     * @throws Exception Si hay error en la transformación
     */
    public String translateToCanonical(String marketplaceJson) throws Exception {
        logger.debug("Iniciando traducción de mensaje");

        // Parse JSON de entrada
        JsonNode input = objectMapper.readTree(marketplaceJson);

        // Crear objeto canónico
        ObjectNode canonical = objectMapper.createObjectNode();

        // 1. ID del pedido (generar nuevo UUID)
        String idPedido = UUID.randomUUID().toString();
        canonical.put("idPedido", idPedido);

        // 2. Fecha del pedido
        String fechaOriginal = input.get("fecha").asText();
        canonical.put("fechaPedido", fechaOriginal);

        // 3. Origen
        canonical.put("origen", "MARKETPLACE");

        // 4. Cliente
        ObjectNode cliente = canonical.putObject("cliente");
        JsonNode clienteInput = input.get("cliente");
        cliente.put("nombre", clienteInput.get("nombre").asText());
        cliente.put("apellido", clienteInput.get("apellido").asText());
        cliente.put("rut", clienteInput.get("rut").asText());
        cliente.putNull("telefono"); // Marketplace no tiene teléfono

        // 5. Dirección de entrega
        ObjectNode direccion = canonical.putObject("direccionEntrega");
        JsonNode direccionInput = input.get("direccion");
        direccion.put("calle", direccionInput.get("calle").asText());
        direccion.put("numero", direccionInput.get("numero").asText());
        direccion.put("comuna", direccionInput.get("comuna").asText());

        if (direccionInput.has("ciudad")) {
            direccion.put("ciudad", direccionInput.get("ciudad").asText());
        }

        // 6. Items
        ArrayNode items = canonical.putArray("items");
        JsonNode itemsInput = input.get("items");

        for (JsonNode itemInput : itemsInput) {
            ObjectNode item = items.addObject();
            item.putNull("sku"); // Marketplace no tiene SKU
            item.put("nombreProducto", itemInput.get("producto").asText());
            item.put("cantidad", itemInput.get("cantidad").asInt());
            item.put("precioUnitario", itemInput.get("precioUnitario").asDouble());

            // Calcular subtotal
            int cantidad = itemInput.get("cantidad").asInt();
            double precioUnitario = itemInput.get("precioUnitario").asDouble();
            double subtotal = cantidad * precioUnitario;
            item.put("subtotal", subtotal);
        }

        // 7. Montos
        ObjectNode montos = canonical.putObject("montos");

        double subtotal = input.get("montoTotal").asDouble();
        double costoEnvio = input.has("costoEnvio") ? input.get("costoEnvio").asDouble() : 0.0;
        double comisionMarketplace = input.has("comisionMarketplace") ? input.get("comisionMarketplace").asDouble() : 0.0;
        double total = subtotal + costoEnvio;

        montos.put("subtotal", subtotal);
        montos.put("costoEnvio", costoEnvio);
        montos.put("comisionMarketplace", comisionMarketplace);
        montos.put("total", total);
        montos.put("moneda", "CLP");

        // 8. Metadatos
        ObjectNode metadatos = canonical.putObject("metadatos");
        metadatos.put("idOriginal", input.get("id").asText());
        metadatos.put("fechaProcesamiento", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // Convertir a JSON string
        String result = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(canonical);

        logger.debug("Traducción completada. ID canónico: {}", idPedido);

        return result;
    }
}
