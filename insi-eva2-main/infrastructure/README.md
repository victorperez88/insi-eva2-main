# Infraestructura - ActiveMQ Artemis

## Instalación de ActiveMQ Artemis 2.x

### 1. Descargar ActiveMQ Artemis

Descarga la versión 2.37.0 desde:
https://activemq.apache.org/components/artemis/download/

Archivo: `apache-artemis-2.37.0-bin.zip`

### 2. Extraer el archivo

Extrae el contenido en este directorio:
```
c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\
```

Deberías tener:
```
infrastructure/
├── apache-artemis-2.37.0/
│   ├── bin/
│   ├── lib/
│   ├── schema/
│   └── web/
├── broker-config.xml
└── README.md
```

### 3. Crear instancia del broker

Abre CMD y ejecuta:

```cmd
cd c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\apache-artemis-2.37.0\bin

artemis create c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker
```

Durante la creación te pedirá:

- **Username**: `admin`
- **Password**: `admin`
- **Allow anonymous access**: `Y` (Sí)

### 4. Configurar las colas

Copia el archivo de configuración:

```cmd
copy c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker-config.xml c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker\etc\broker.xml
```

**IMPORTANTE**: Este paso reemplaza la configuración por defecto con la configuración que define las colas `vpe_*`.

### 5. Iniciar el broker

```cmd
cd c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker\bin

artemis run
```

O para ejecutar en segundo plano (Windows):

```cmd
artemis-service.exe start
```

### 6. Verificar instalación

1. **Consola Web**: http://localhost:8161/console
   - Usuario: `admin`
   - Contraseña: `admin`

2. **Verificar colas creadas**:
   - `vpe_web_pedidos` (Pedidos TiendaWeb)
   - `vpe_mkp_pedidos` (Pedidos Marketplace)
   - `vpe_pedidos` (Modelo Canónico)

3. **Puerto TCP**: `tcp://localhost:61616`

---

## Colas Configuradas

| Cola | Propósito | Formato | Productor | Consumidor |
|------|-----------|---------|-----------|------------|
| `vpe_web_pedidos` | Pedidos de TiendaWeb | XML | TiendaWeb (Spring Boot) | WebTranslator |
| `vpe_mkp_pedidos` | Pedidos de Marketplace enriquecidos | JSON | MarketplaceAdapter | MarketplaceTranslator |
| `vpe_pedidos` | Pedidos en Modelo Canónico | JSON | WebTranslator + MarketplaceTranslator | Sistema destino |

---

## Comandos Útiles

### Detener el broker
```cmd
cd c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker\bin
artemis stop
```

### Ver estado
```cmd
artemis-service.exe status
```

### Ver logs
```cmd
cd c:\Users\josel\Documents\insi-eva2-main\insi-eva2-main\infrastructure\broker\log
type artemis.log
```

### Purgar una cola (desde consola web o CLI)
```cmd
artemis queue purge --name vpe_web_pedidos
```

---

## Solución de Problemas

### El broker no inicia
- Verifica que el puerto 61616 no esté en uso
- Revisa los logs en `broker/log/artemis.log`

### Las colas no aparecen
- Verifica que copiaste correctamente `broker-config.xml` a `broker/etc/broker.xml`
- Reinicia el broker

### Error de conexión desde Java
- Verifica que el broker esté corriendo: `artemis-service.exe status`
- Verifica la URL: `tcp://localhost:61616`

---

## Autor

Victor Pérez - Evaluación INSI EVA2
