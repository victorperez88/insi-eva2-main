# Web Translator (XML → JSON Canónico)

## Descripción

Servicio que consume mensajes XML de la cola `vpe_web_pedidos` (TiendaWeb) y los transforma al **Modelo Canónico JSON** unificado, publicando el resultado en la cola `vpe_pedidos`.

## Responsabilidades

1. **Consumir mensajes JMS** de la cola `vpe_web_pedidos`
2. **Parsear XML** usando DOM Parser
3. **Transformar a JSON** del Modelo Canónico
4. **Publicar mensajes** en la cola `vpe_pedidos`

## Patrón de Integración

**Message Translator** (Enterprise Integration Patterns)
- Convierte mensajes XML a JSON
- Normaliza estructura de datos entre formatos diferentes

## Tecnologías

- Java 21
- Jakarta Messaging API 3.1 (JMS)
- ActiveMQ Artemis 2.x
- JAXB / DOM Parser (XML)
- Jackson (JSON)
- Maven

## Compilación

```bash
cd WebTranslator
mvn clean package
```

## Ejecución

```bash
java -jar target/web-translator-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

Servicio ejecutándose continuamente, esperando mensajes XML.

## Transformación de Datos

### Entrada (XML de TiendaWeb):
```xml
<pedido>
  <fecha>2026-01-05T15:17:20</fecha>
  <items>
    <item>
      <producto>
        <sku>LAP-001</sku>
        <nombre>Laptop HP</nombre>
        <precioFinal>500000</precioFinal>
      </producto>
      <cantidad>2</cantidad>
    </item>
  </items>
  <comprador>
    <nombre>Juan Pérez</nombre>
    <rut>12.345.678-9</rut>
    <telefono>+56912345678</telefono>
  </comprador>
  <direccionDespacho>
    <comuna>Santiago</comuna>
    <calleYNumero>Av. Principal 123</calleYNumero>
  </direccionDespacho>
  <total>1000000</total>
</pedido>
```

### Salida (Modelo Canónico JSON):
```json
{
  "idPedido": "a3f12b89-c456-41e8-b123-456789abcdef",
  "fechaPedido": "2026-01-05T15:17:20",
  "origen": "TIENDAWEB",
  "cliente": {
    "nombre": "Juan",
    "apellido": "Pérez",
    "rut": "12.345.678-9",
    "telefono": "+56912345678"
  },
  "direccionEntrega": {
    "calle": "Av. Principal",
    "numero": "123",
    "comuna": "Santiago",
    "ciudad": null
  },
  "items": [{
    "sku": "LAP-001",
    "nombreProducto": "Laptop HP",
    "cantidad": 2,
    "precioUnitario": 500000.0,
    "subtotal": 1000000.0
  }],
  "montos": {
    "subtotal": 1000000.0,
    "costoEnvio": 0.0,
    "comisionMarketplace": 0.0,
    "total": 1000000.0,
    "moneda": "CLP"
  },
  "metadatos": {
    "idOriginal": "N/A",
    "fechaProcesamiento": "2026-01-05T15:40:00"
  }
}
```

## Flujo de Procesamiento

```
vpe_web_pedidos (entrada XML)
   │
   v
JMS Consumer recibe mensaje
   │
   v
DOM Parser parsea XML
   │
   v
XmlToCanonicalTranslator transforma a JSON
   │
   v
JMS Producer envía mensaje
   │
   v
vpe_pedidos (salida - Modelo Canónico)
```

## Autor

Victor Pérez - Evaluación INSI EVA2
