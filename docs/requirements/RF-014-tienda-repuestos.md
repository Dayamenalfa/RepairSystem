# RF-014 — Tienda de Repuestos (Enlaces por Marca)

| Campo | Detalle |
|---|---|
| **ID** | RF-014 |
| **Módulo** | Tienda |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-003 |
| **Relacionado con** | RF-005 |
| **Pantallas del frontend** | `/cliente/tienda` |

---

## 1. Descripción

La tienda no vende: es un directorio de **enlaces a repuestos y accesorios** de tiendas externas, organizado por marca, modelo y categoría (controles, cables, cabezales, kits de limpieza, pantallas, baterías u otros). El técnico administra los enlaces y el cliente los consulta; cada uno se abre en una pestaña nueva.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Administra los enlaces |
| Cliente | Busca y abre enlaces |
| Sistema (RepairSystem) | Valida las direcciones y filtra |

---

## 3. Criterios de Aceptación

### CA-014-1: Consulta
1. El sistema debe devolver el listado de marcas con su cantidad de enlaces; `Samsung` y `samsung` cuentan como la misma marca.
2. Los enlaces deben poder filtrarse por marca, modelo, categoría y texto libre, sin distinguir mayúsculas.
3. Al filtrar por modelo, el sistema debe incluir también los enlaces generales de la marca (sin modelo).

### CA-014-2: Administración
4. El técnico debe poder crear y editar enlaces con marca, modelo opcional, categoría, nombre, dirección y tienda.
5. La dirección debe empezar por `http://` o `https://` y no llevar espacios (`400` si no).
6. Borrar debe desactivar el enlace (`204`).

### CA-014-3: Apertura
7. El frontend debe abrir los enlaces en una pestaña nueva con `rel="noopener noreferrer"`.

---

## 4. Flujo del proceso

```
[Cliente]  Abre /cliente/tienda → elige marca → filtra por modelo/categoría/texto
           │
[Sistema]  Devuelve enlaces (modelo + generales de la marca), ordenados por marca y nombre
           ▼
[Cliente]  Abre el enlace en otra pestaña
[Técnico]  Crea / edita / desactiva enlaces
```

---

## 5. Reglas de negocio

- Solo enlaces externos, sin compra en el sistema (D-10).
- Categorías: `CONTROLES`, `CABLES`, `CABEZALES`, `KITS_LIMPIEZA`, `PANTALLAS`, `BATERIAS`, `OTROS`.
- Las listas son arreglos (D-31).

---

## 6. Modelo de datos

```
EnlaceTienda
├── id, tecnico (FK)
├── marca, modelo (nullable)
├── categoria  ENUM
├── nombre, url, tienda
└── activo BOOLEAN
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/tienda/marcas` | Marcas con cantidad de enlaces | 200 | `CLIENTE`, `TECNICO` |
| `GET` | `/api/tienda/enlaces` | Enlaces (`marca`, `modelo`, `categoria`, `q`) | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/tienda/enlaces` | Crea un enlace | 201 | `TECNICO` |
| `PUT` | `/api/tienda/enlaces/{id}` | Edita | 200 | `TECNICO` |
| `DELETE` | `/api/tienda/enlaces/{id}` | Desactiva | 204 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `TiendaController`, `TiendaDtos` |
| Servicio | `TiendaService` |
| Repositorio | `EnlaceTiendaRepository` |
| Dominio | `EnlaceTienda`, `CategoriaTienda` |
