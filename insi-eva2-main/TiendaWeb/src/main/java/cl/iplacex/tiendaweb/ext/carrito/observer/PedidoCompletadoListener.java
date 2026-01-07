package cl.iplacex.tiendaweb.ext.carrito.observer;

import cl.iplacex.tiendaweb.ext.carrito.domain.LineaPedidoImpl;
import cl.iplacex.tiendaweb.ext.carrito.domain.Pedido;
import cl.iplacex.tiendaweb.ext.carrito.event.PedidoCompletadoEvent;
import cl.iplacex.tiendaweb.ext.jms.JmsProducerService;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.StringWriter;

/**
 * Listener de eventos de pedidos completados.
 *
 * Cuando se completa un pedido:
 * 1. Serializa el pedido a XML usando JAXB
 * 2. Publica el XML en la cola JMS vpe_web_pedidos
 *
 * Patrón: Observer + Event-Driven Architecture
 *
 * @author Victor Pérez
 * @version 1.0.0
 */
@Component
public class PedidoCompletadoListener {
    private final Logger logger = LoggerFactory.getLogger(PedidoCompletadoListener.class);
    private final JmsProducerService jmsProducerService;

    @Autowired
    public PedidoCompletadoListener(JmsProducerService jmsProducerService) {
        this.jmsProducerService = jmsProducerService;
    }

    @EventListener
    public void gestionarPedidoCompletado(PedidoCompletadoEvent event) {
        var pedido = event.getPedido();
        try {
            // Convertir pedido a XML usando JAXB
            JAXBContext context = JAXBContext.newInstance(Pedido.class, LineaPedidoImpl.class);
            Marshaller marshaller = context.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            StringWriter writer = new StringWriter();
            marshaller.marshal(pedido, writer);
            var xml = writer.toString();

            logger.info("Pedido completado. Convertido a XML.");
            logger.debug("XML generado: {}", xml);

            // Publicar en JMS
            jmsProducerService.publicarPedido(xml);
            logger.info("Pedido publicado exitosamente en cola JMS vpe_web_pedidos");

        } catch (JAXBException e) {
            logger.error("Error al convertir pedido a XML: {}", e.getMessage(), e);
            throw new RuntimeException("Error convirtiendo pedido a XML", e);
        } catch (Exception e) {
            logger.error("Error al publicar pedido en JMS: {}", e.getMessage(), e);
            throw new RuntimeException("Error publicando pedido en JMS", e);
        }
    }
}
