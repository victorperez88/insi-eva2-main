# Marketplace Translator

## Descripción

Servicio que consume mensajes de la cola `vpe_mkp_pedidos` (formato JSON del Marketplace enriquecido) y los transforma al **Modelo Canónico** unificado de la empresa, publicando el resultado en la cola `vpe_pedidos`.

## Responsabilidades

1. **Consumir mensajes JMS** de la cola `vpe_mkp_pedidos`
2. **Transformar estructura JSON** del Marketplace al Modelo Canónico
3. **Publicar mensajes transformados** en la cola `vpe_pedidos`

## Patrón de Integración

**Message Translator** (Enterprise Integration Patterns)
- Traduce mensajes entre diferentes formatos de datos
- Actúa como intermediario entre sistemas con esquemas diferentes

## Tecnologías

- Java 21
- Jakarta Messaging API 3.1 (JMS)
- ActiveMQ Artemis 2.x
- Jackson (JSON processing)
- Maven

## Compilación

```bash
cd MarketplaceTranslator
mvn clean package
```

## Ejecución

```bash
java -jar target/marketplace-translator-1.0.0-SNAPSHOT-jar-with-dependencies.jar
```

Este servicio queda **ejecutándose continuamente**, esperando mensajes en la cola de entrada.

## Transformación de Datos

### Entrada (Marketplace enriquecido):
```json
{
  "id": "17e67d82-8064-4075-b1fd-06b1265adc0a",
  "fecha": "2026-01-05T15:32:20",
  "cliente": {
    "nombre": "Sofía",
    "apellido": "Salazar",
    "rut": "10.107.669-5"
  },
  "direccion": {
    "calle": "Merced",
    "numero": "3122",
    "comuna": "Vitacura",
    "ciudad": "Región Metropolitana"
  },
  "items": [{
    "producto": "Lavadora Carga Frontal",
    "cantidad": 3,
    "precioUnitario": 308714.00
  }],
  "montoTotal": 926142.00,
  "comisionMarketplace": 92614.20,
  "costoEnvio": 4000.00
}
```

### Salida (Modelo Canónico):
```json
{
  "idPedido": "550e8400-e29b-41d4-a716-446655440000",
  "fechaPedido": "2026-01-05T15:32:20",
  "origen": "MARKETPLACE",
  "cliente": {
    "nombre": "Sofía",
    "apellido": "Salazar",
    "rut": "10.107.669-5",
    "telefono": null
  },
  "direccionEntrega": {
    "calle": "Merced",
    "numero": "3122",
    "comuna": "Vitacura",
    "ciudad": "Región Metropolitana"
  },
  "items": [{
    "sku": null,
    "nombreProducto": "Lavadora Carga Frontal",
    "cantidad": 3,
    "precioUnitario": 308714.00,
    "subtotal": 926142.00
  }],
  "montos": {
    "subtotal": 926142.00,
    "costoEnvio": 4000.00,
    "comisionMarketplace": 92614.20,
    "total": 930142.00,
    "moneda": "CLP"
  },
  "metadatos": {
    "idOriginal": "17e67d82-8064-4075-b1fd-06b1265adc0a",
    "fechaProcesamiento": "2026-01-05T15:35:00"
  }
}
```

## Flujo de Procesamiento

```
vpe_mkp_pedidos (entrada)
   │
   v
JMS Consumer recibe mensaje
   │
   v
MessageTranslator transforma JSON
   │
   v
JMS Producer envía mensaje
   │
   v
vpe_pedidos (salida - Modelo Canónico)
```

## Autor

Victor Pérez - Evaluación INSI EVA2
