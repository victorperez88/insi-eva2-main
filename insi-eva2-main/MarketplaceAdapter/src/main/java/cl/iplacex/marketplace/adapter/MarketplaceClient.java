package cl.iplacex.marketplace.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente HTTP para consumir los servicios REST del Marketplace.
 *
 * Endpoints consumidos:
 * - GET /orders/today: Obtiene los pedidos del día
 * - GET /orders/{id}/shipping-cost: Obtiene el costo de envío de un pedido específico
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class MarketplaceClient {
    private static final Logger logger = LoggerFactory.getLogger(MarketplaceClient.class);

    private final String baseUrl;
    private final ObjectMapper objectMapper;
    private final CloseableHttpClient httpClient;

    public MarketplaceClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.httpClient = HttpClients.createDefault();
        logger.info("MarketplaceClient inicializado con URL: {}", this.baseUrl);
    }

    /**
     * Obtiene todos los pedidos del día desde el Marketplace.
     *
     * @return Lista de pedidos en formato JSON (JsonNode)
     * @throws IOException Si hay error en la comunicación HTTP
     */
    public List<JsonNode> obtenerPedidosDelDia() throws IOException {
        String url = baseUrl + "/orders/today";
        logger.debug("GET {}", url);

        HttpGet request = new HttpGet(url);

        return httpClient.execute(request, response -> {
            int statusCode = response.getCode();
            String body = EntityUtils.toString(response.getEntity());

            if (statusCode != 200) {
                throw new IOException("Error HTTP " + statusCode + ": " + body);
            }

            logger.debug("Response: {}", body);

            // Parse JSON array
            JsonNode arrayNode = objectMapper.readTree(body);
            List<JsonNode> pedidos = new ArrayList<>();

            if (arrayNode.isArray()) {
                arrayNode.forEach(pedidos::add);
            }

            return pedidos;
        });
    }

    /**
     * Obtiene el costo de envío para un pedido específico.
     *
     * @param idPedido ID del pedido
     * @return Objeto JSON con {idVenta, costoEnvio, moneda}
     * @throws IOException Si hay error en la comunicación HTTP
     */
    public JsonNode obtenerCostoEnvio(String idPedido) throws IOException {
        String url = baseUrl + "/orders/" + idPedido + "/shipping-cost";
        logger.debug("GET {}", url);

        HttpGet request = new HttpGet(url);

        return httpClient.execute(request, response -> {
            int statusCode = response.getCode();
            String body = EntityUtils.toString(response.getEntity());

            if (statusCode != 200) {
                throw new IOException("Error HTTP " + statusCode + ": " + body);
            }

            logger.debug("Response: {}", body);
            return objectMapper.readTree(body);
        });
    }

    /**
     * Cierra el cliente HTTP.
     */
    public void cerrar() {
        try {
            httpClient.close();
            logger.info("Cliente HTTP cerrado");
        } catch (IOException e) {
            logger.warn("Error cerrando cliente HTTP: {}", e.getMessage());
        }
    }
}
