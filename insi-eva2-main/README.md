# Evaluación INSI EVA2 - Integración de Sistemas con Mensajería

**Autor**: Victor Pérez
**Fecha**: Enero 2026
**Tecnologías**: Java 21, Jakarta Messaging 3.1, ActiveMQ Artemis 2.37

---

## 📋 Descripción del Proyecto

Sistema de integración empresarial que unifica pedidos provenientes de dos fuentes heterogéneas:

1. **TiendaWeb** (Spring Boot) - Genera pedidos en formato XML
2. **Marketplace** (Quarkus REST API) - Expone pedidos en formato JSON

Ambos sistemas publican sus pedidos en un **bus de mensajería** (ActiveMQ Artemis), donde son transformados a un **Modelo Canónico JSON** unificado mediante componentes de traducción.

---

## 🏗️ Arquitectura del Sistema

```
┌──────────────┐                          ┌──────────────────┐
│  TiendaWeb   │──── XML ───>│  vpe_web_pedidos (Cola)  │
│ (Spring Boot)│                          └──────────────────┘
└──────────────┘                                    │
                                                    ▼
                                          ┌──────────────────┐
                                          │  WebTranslator   │
                                          │   (XML → JSON)   │
                                          └──────────────────┘
                                                    │
┌──────────────┐          ┌─────────────────┐      │
│  Marketplace │─ JSON ──>│ Marketplace     │      │
│  (REST API)  │          │ Adapter         │      │
└──────────────┘          │ (Content        │      │
       │                  │  Enricher)      │      │
       ▼                  └─────────────────┘      │
┌──────────────┐                  │                │
│ /orders/{id}/│         ┌──────────────────┐      │
│ shipping-cost│         │ vpe_mkp_pedidos  │      │
└──────────────┘         │     (Cola)       │      │
                         └──────────────────┘      │
                                  │                 │
                                  ▼                 │
                        ┌──────────────────┐       │
                        │  Marketplace     │       │
                        │  Translator      │       │
                        │  (JSON → JSON)   │       │
                        └──────────────────┘       │
                                  │                 │
                                  ▼                 ▼
                        ┌──────────────────────────────┐
                        │      vpe_pedidos             │
                        │   (Modelo Canónico JSON)     │
                        └──────────────────────────────┘
```

---

## 🚀 Inicio Rápido

### 1. Instalar ActiveMQ Artemis
```cmd
cd infrastructure
REM Ver README.md para instrucciones detalladas
```

### 2. Compilar Proyectos
```cmd
compilar-todo.bat
```

### 3. Ejecutar Sistema Completo
```cmd
ejecutar-sistema.bat
```

### 4. Probar TiendaWeb
- Abrir: http://localhost:8092
- Usuario: `juan` / Contraseña: `1234`
- Realizar una compra
- Verificar logs y consola Artemis (http://localhost:8161/console)

---

## 📂 Estructura del Proyecto

| Directorio | Descripción |
|------------|-------------|
| `TiendaWeb/` | Aplicación Spring Boot (puerto 8092) |
| `Marketplace/` | API REST Quarkus (puerto 8091) |
| `MarketplaceAdapter/` | Adapter + Content Enricher |
| `MarketplaceTranslator/` | Translator JSON → Canónico |
| `WebTranslator/` | Translator XML → Canónico |
| `infrastructure/` | Configuración ActiveMQ Artemis |
| `docs/` | Modelo Canónico y documentación |

---

## 🔧 Componentes y Colas JMS

| Cola | Formato | Productor | Consumidor |
|------|---------|-----------|------------|
| `vpe_web_pedidos` | XML | TiendaWeb | WebTranslator |
| `vpe_mkp_pedidos` | JSON | MarketplaceAdapter | MarketplaceTranslator |
| `vpe_pedidos` | JSON Canónico | Translators | Sistema destino |

---

## 📖 Documentación Completa

- [Instalación ActiveMQ Artemis](infrastructure/README.md)
- [MarketplaceAdapter - Content Enricher](MarketplaceAdapter/README.md)
- [MarketplaceTranslator](MarketplaceTranslator/README.md)
- [WebTranslator](WebTranslator/README.md)
- [Modelo Canónico JSON](docs/modelo-canonico.json)

---

## 🎓 Patrones Implementados

- **Message Channel** (Colas JMS)
- **Message Translator** (WebTranslator, MarketplaceTranslator)
- **Canonical Data Model** (Modelo Canónico JSON)
- **Content Enricher** (MarketplaceAdapter)
- **Adapter Pattern** (REST → JMS)
- **Event-Driven Architecture** (Spring Events)

---

## 👤 Autor

**Victor Pérez**
Evaluación INSI EVA2 - Enero 2026