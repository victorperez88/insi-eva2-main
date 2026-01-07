package cl.iplacex.translator.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Traductor de mensajes XML de TiendaWeb al Modelo Canónico JSON.
 *
 * Parsea el XML generado por TiendaWeb y lo transforma al formato JSON
 * del Modelo Canónico unificado de la empresa.
 *
 * Mapeo de campos:
 * - XML.pedido.fecha → Canónico.fechaPedido
 * - XML.pedido.comprador → Canónico.cliente (separando nombre completo en nombre/apellido)
 * - XML.pedido.direccionDespacho → Canónico.direccionEntrega
 * - XML.pedido.items.item → Canónico.items
 * - XML.pedido.total → Canónico.montos.total
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
public class XmlToCanonicalTranslator {
    private static final Logger logger = LoggerFactory.getLogger(XmlToCanonicalTranslator.class);
    private final ObjectMapper objectMapper;
    private final DocumentBuilderFactory documentBuilderFactory;

    public XmlToCanonicalTranslator() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.documentBuilderFactory = DocumentBuilderFactory.newInstance();
    }

    /**
     * Traduce un mensaje XML de TiendaWeb al Modelo Canónico JSON.
     *
     * @param xml XML del pedido de TiendaWeb
     * @return JSON en formato del Modelo Canónico
     * @throws Exception Si hay error en el parseo o transformación
     */
    public String translateToCanonical(String xml) throws Exception {
        logger.debug("Iniciando traducción XML → JSON Canónico");

        // Parsear XML
        DocumentBuilder builder = documentBuilderFactory.newDocumentBuilder();
        ByteArrayInputStream input = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
        Document doc = builder.parse(input);
        doc.getDocumentElement().normalize();

        Element root = doc.getDocumentElement(); // <pedido>

        // Crear objeto canónico
        ObjectNode canonical = objectMapper.createObjectNode();

        // 1. ID del pedido (generar nuevo UUID)
        String idPedido = UUID.randomUUID().toString();
        canonical.put("idPedido", idPedido);

        // 2. Fecha del pedido
        String fecha = getTextContent(root, "fecha");
        canonical.put("fechaPedido", fecha);

        // 3. Origen
        canonical.put("origen", "TIENDAWEB");

        // 4. Cliente (del nodo comprador)
        ObjectNode cliente = canonical.putObject("cliente");
        Element compradorElement = (Element) root.getElementsByTagName("comprador").item(0);

        if (compradorElement != null) {
            String nombreCompleto = getTextContent(compradorElement, "nombre");
            String[] partes = nombreCompleto.split("\\s+", 2); // Separar en máximo 2 partes

            cliente.put("nombre", partes.length > 0 ? partes[0] : nombreCompleto);
            cliente.put("apellido", partes.length > 1 ? partes[1] : "");
            cliente.put("rut", getTextContent(compradorElement, "rut"));
            cliente.put("telefono", getTextContent(compradorElement, "telefono"));
        }

        // 5. Dirección de entrega
        ObjectNode direccion = canonical.putObject("direccionEntrega");
        Element direccionElement = (Element) root.getElementsByTagName("direccionDespacho").item(0);

        if (direccionElement != null) {
            String calleYNumero = getTextContent(direccionElement, "calleYNumero");
            String[] partesDir = calleYNumero.split("\\s+");

            // Intentar separar calle y número (último token como número)
            if (partesDir.length > 1) {
                String numero = partesDir[partesDir.length - 1];
                String calle = calleYNumero.substring(0, calleYNumero.lastIndexOf(" ")).trim();
                direccion.put("calle", calle);
                direccion.put("numero", numero);
            } else {
                direccion.put("calle", calleYNumero);
                direccion.put("numero", "S/N");
            }

            direccion.put("comuna", getTextContent(direccionElement, "comuna"));
            direccion.putNull("ciudad"); // TiendaWeb no tiene ciudad
        }

        // 6. Items
        ArrayNode items = canonical.putArray("items");
        NodeList itemsNodeList = root.getElementsByTagName("item");

        double subtotalAcumulado = 0;

        for (int i = 0; i < itemsNodeList.getLength(); i++) {
            Element itemElement = (Element) itemsNodeList.item(i);
            ObjectNode item = items.addObject();

            // Obtener datos del producto
            Element productoElement = (Element) itemElement.getElementsByTagName("producto").item(0);

            if (productoElement != null) {
                item.put("sku", getTextContent(productoElement, "sku"));
                item.put("nombreProducto", getTextContent(productoElement, "nombre"));

                double precioUnitario = getDoubleContent(productoElement, "precioFinal");
                int cantidad = getIntContent(itemElement, "cantidad");
                double subtotal = precioUnitario * cantidad;

                item.put("cantidad", cantidad);
                item.put("precioUnitario", precioUnitario);
                item.put("subtotal", subtotal);

                subtotalAcumulado += subtotal;
            }
        }

        // 7. Montos
        ObjectNode montos = canonical.putObject("montos");

        double total = getDoubleContent(root, "total");

        montos.put("subtotal", total);
        montos.put("costoEnvio", 0.0); // TiendaWeb no tiene costo de envío explícito
        montos.put("comisionMarketplace", 0.0);
        montos.put("total", total);
        montos.put("moneda", "CLP");

        // 8. Metadatos
        ObjectNode metadatos = canonical.putObject("metadatos");
        metadatos.put("idOriginal", "N/A"); // TiendaWeb no tiene ID en el XML
        metadatos.put("fechaProcesamiento", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // Convertir a JSON string
        String result = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(canonical);

        logger.debug("Traducción completada. ID canónico: {}", idPedido);

        return result;
    }

    /**
     * Obtiene el contenido de texto de un elemento hijo.
     */
    private String getTextContent(Element parent, String tagName) {
        NodeList nodeList = parent.getElementsByTagName(tagName);
        if (nodeList.getLength() > 0) {
            Node node = nodeList.item(0);
            return node.getTextContent().trim();
        }
        return "";
    }

    /**
     * Obtiene el contenido numérico (double) de un elemento hijo.
     */
    private double getDoubleContent(Element parent, String tagName) {
        String text = getTextContent(parent, tagName);
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            logger.warn("Error parseando double para {}: {}", tagName, text);
            return 0.0;
        }
    }

    /**
     * Obtiene el contenido numérico (int) de un elemento hijo.
     */
    private int getIntContent(Element parent, String tagName) {
        String text = getTextContent(parent, tagName);
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            logger.warn("Error parseando int para {}: {}", tagName, text);
            return 0;
        }
    }
}
