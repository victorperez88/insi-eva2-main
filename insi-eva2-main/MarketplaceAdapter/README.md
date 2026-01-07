# Marketplace Adapter - Content Enricher

## Descripción

Aplicación de consola Java 21 que actúa como **Adapter** y **Content Enricher** para integrar el Marketplace externo con el bus de mensajería de la empresa.

## Responsabilidades

1. **Consumir servicio REST del Marketplace** para obtener los pedidos del día (`GET /orders/today`)
2. **Enriquecer cada pedido** consultando el costo de envío (`GET /orders/{id}/shipping-cost`)
3. **Publicar mensajes enriquecidos** en la cola JMS `vpe_mkp_pedidos`

## Patrones de Integración Implementados

- **Adapter Pattern**: Adapta la interfaz REST del Marketplace al bus de mensajería JMS
- **Content Enricher**: Enriquece los mensajes con información adicional (costo de envío)

## Tecnologías

- **Java 21**
- **Jakarta Messaging API 3.1** (JMS)
- **ActiveMQ Artemis 2.x** (Broker de mensajes)
- **Apache HttpClient 5** (Cliente REST)
- **Jackson** (Procesamiento JSON)
- **Maven** (Gestión de dependencias)

## Estructura del Proyecto

```
MarketplaceAdapter/
├── pom.xml
├── README.md
└── src/main/java/cl/iplacex/marketplace/adapter/
    ├── MarketplaceAdapterApp.java    # Aplicación principal
    ├── MarketplaceClient.java         # Cliente HTTP REST
    ├── ContentEnricher.java           # Enriquecedor de contenido
    └── JmsProducer.java               # Productor JMS
```

## Compilación

```bash
cd MarketplaceAdapter
mvn clean package
```

Esto generará:
- `target/marketplace-adapter-1.0.0-SNAPSHOT.jar`
- `target/marketplace-adapter-1.0.0-SNAPSHOT-jar-with-dependencies.jar` (ejecutable con dependencias)

## Ejecución

### Requisitos previos

1. **Marketplace** ejecutándose en `http://localhost:8091`
2. **ActiveMQ Artemis** ejecutándose en `tcp://localhost:61616`
3. Cola `vpe_mkp_pedidos` configurada en el broker

### Ejecutar con configuración por defecto

```bash
java -jar target/marketplace-adapter-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

### Ejecutar con parámetros personalizados

```bash
java -Dmarketplace.url=http://localhost:8091 \
     -Dbroker.url=tcp://localhost:61616 \
     -jar target/marketplace-adapter-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

## Flujo de Procesamiento

```
1. Marketplace REST API (/orders/today)
   │
   v
2. MarketplaceClient obtiene lista de pedidos
   │
   v
3. Para cada pedido:
   │
   ├─> MarketplaceClient obtiene costo de envío (/orders/{id}/shipping-cost)
   │
   ├─> ContentEnricher enriquece el pedido con costoEnvio
   │
   └─> JmsProducer publica mensaje en vpe_mkp_pedidos
```

## Formato del Mensaje Enriquecido

Entrada (Marketplace):
```json
{
  "id": "17e67d82-8064-4075-b1fd-06b1265adc0a",
  "fecha": "2026-01-05T15:32:20",
  "cliente": {...},
  "items": [...],
  "montoTotal": 926142.00,
  "comisionMarketplace": 92614.20
}
```

Salida (Enriquecido):
```json
{
  "id": "17e67d82-8064-4075-b1fd-06b1265adc0a",
  "fecha": "2026-01-05T15:32:20",
  "cliente": {...},
  "items": [...],
  "montoTotal": 926142.00,
  "comisionMarketplace": 92614.20,
  "costoEnvio": 4000.00,
  "monedaEnvio": "CLP"
}
```

## Logs

La aplicación genera logs detallados usando SLF4J:

```
[INFO] Marketplace Adapter - Content Enricher
[INFO] Obteniendo pedidos del día desde Marketplace...
[INFO] Se obtuvieron 3 pedidos
[INFO] Procesando pedido ID: 17e67d82-8064-4075-b1fd-06b1265adc0a
[INFO] Pedido 17e67d82-... enriquecido con costo de envío: 4000.0 CLP
[INFO] Mensaje enviado exitosamente
[INFO] Proceso completado
[INFO] Pedidos procesados: 3
[INFO] Errores: 0
```

## Autor

**Victor Pérez** - Evaluación INSI EVA2

## Versión

1.0.0-SNAPSHOT
