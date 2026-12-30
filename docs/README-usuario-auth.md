# API — Usuario y Autenticación

Documentación de los endpoints de los módulos `auth` y `user`.

- **Base URL:** `http://localhost:8080`
- **Formato:** JSON (`Content-Type: application/json`)
- **Errores:** [ProblemDetail (RFC 9457)](#formato-de-errores)

---

## Índice

| Método | Ruta | Auth | Descripción |
|---|---|---|---|
| POST | [`/api/auth/register`](#post-apiauthregister) | Pública | Registrar una cuenta |
| POST | [`/api/auth/login`](#post-apiauthlogin) | Pública | Iniciar sesión |
| GET | [`/api/auth/me`](#get-apiauthme) | Token | Datos de la cuenta logueada |
| POST | [`/api/auth/email/verify`](#post-apiauthemailverify) | Pública | Verificar el email con el token del mail |
| POST | [`/api/auth/email/verify/request`](#post-apiauthemailverifyrequest) | Pública | Reenviar el mail de verificación |
| POST | [`/api/auth/password/forgot`](#post-apiauthpasswordforgot) | Pública | Pedir el mail para resetear la contraseña |
| POST | [`/api/auth/password/reset`](#post-apiauthpasswordreset) | Pública | Resetear la contraseña con el token del mail |
| POST | [`/api/auth/password/change`](#post-apiauthpasswordchange) | Token | Cambiar la contraseña estando logueado |
| PATCH | [`/api/users/me`](#patch-apiusersme) | Token | Editar los datos del perfil |
| DELETE | [`/api/users/me`](#delete-apiusersme) | Token | Dar de baja la cuenta (baja lógica) |

---

## Autenticación

Los endpoints marcados como **Token** requieren el JWT que devuelve el login:

```
Authorization: Bearer <token>
```

- El token vence según `JWT_EXPIRATION` (en milisegundos). La fecha exacta llega en `expiresAt` del login.
- **Cambiar o resetear la contraseña y dar de baja la cuenta invalidan todos los tokens emitidos** (se incrementa `tokenVersion`). Después de esas operaciones el front tiene que volver a loguear.
- Un token inválido, vencido o invalidado devuelve `401`.

> ⚠️ **Importante** el filtro JWT funciona en **todas** las rutas, incluyendo las públicas. Si se manda un token viejo a `/api/auth/login` (u otra ruta pública), la respuesta es `401` aunque el endpoint sea público. **No mandar el header `Authorization` a `/api/auth/*` salvo `/me` y `/password/change`.**

---

## Modelos

### `AccountResponseDTO`
Es la representación de la cuenta que devuelven `/auth/me`, `/auth/login` y `PATCH /users/me`.

```json
{
  "uuid": "6f1c2e3a-8b4d-4f1e-9a2b-1c3d4e5f6a7b",
  "firstName": "Juan",
  "lastName": "Pérez",
  "email": "juan@mail.com",
  "documentType": "DNI",
  "documentNumber": "12345678",
  "address": { "...": "ver AddressDTO" },
  "status": "ACTIVE",
  "emailVerified": true,
  "phoneNumber": "+54 11 1234-5678",
  "createdAt": "2026-12-16T13:45:00Z"
}
```

| Campo | Tipo | Notas |
|---|---|---|
| `uuid` | UUID | Identificador público del usuario |
| `firstName` / `lastName` | string | Nombre y apellido completo.|
| `email` | string | Email del usuario|
| `documentType` | [`SocialNumberType`](#enums) | Numero de documento, cuil o cuit.|
| `documentNumber` | string | Solo dígitos |
| `address` | [`AddressDTO`](#addressdto) \| null | Dirección legal|
| `status` | [`AccountStatus`](#enums) | |
| `emailVerified` | boolean | Sin verificar se puede loguear, pero **no** publicar productos, ofertar ni comprar (`403`) |
| `phoneNumber` | string \| null | Numero de telefono|
| `createdAt` | ISO-8601 (UTC) | |

### `AddressDTO`

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `street` | string | Si| máx. 100 |
| `streetNumber` | string | No| máx. 20 |
| `floor` | string | No| máx. 10 |
| `apartment` | string | No| máx. 10 |
| `crossStreetOne` | string | No| máx. 100 |
| `crossStreetTwo` | string | No| máx. 100 |
| `city` | string | Si| máx. 100 |
| `province` | [`Provinces`](#enums) | Si | |
| `postalCode` | string | Si | 4 dígitos (`7600`) o CPA (`B7600ABC`) |
| `additionalInformation` | string | No| máx. 255 |

> La dirección es opcional, pero **si se envía tiene que ir completa** (con `street`, `city`, `province` y `postalCode`).

### Enums

| Enum | Valores |
|---|---|
| `SocialNumberType` | `DNI`, `CUIL`, `CUIT` |
| `AccountStatus` | `ACTIVE`, `INACTIVE`, `SUSPENDED` |
| `Provinces` | `BUENOS_AIRES`, `CABA`, `CATAMARCA`, `CHACO`, `CHUBUT`, `CORDOBA`, `CORRIENTES`, `ENTRE_RIOS`, `FORMOSA`, `JUJUY`, `LA_PAMPA`, `LA_RIOJA`, `MENDOZA`, `MISIONES`, `NEUQUEN`, `RIO_NEGRO`, `SALTA`, `SAN_JUAN`, `SAN_LUIS`, `SANTA_CRUZ`, `SANTA_FE`, `SANTIAGO_DEL_ESTERO`, `TIERRA_DEL_FUEGO`, `TUCUMAN` |

### Reglas de contraseña
Aplican a `register.password`, `reset.newPassword` y `change.newPassword`:

- Entre 8 y 64 caracteres.
- Al menos una mayúscula, un número y un carácter especial.

---

## Endpoints de `auth`

### `POST /api/auth/register`
Crea el usuario y su credencial, y envía el mail de verificación.

**Body**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `firstName` | string | Si | máx. 50 |
| `lastName` | string | Si | máx. 50 |
| `email` | string | Si | formato email, máx. 100 |
| `password` | string | Si | [reglas de contraseña](#reglas-de-contraseña) |
| `documentType` | `SocialNumberType` | Si | |
| `documentNumber` | string | Si | solo dígitos. DNI: 8 dígitos. CUIT/CUIL: 11 dígitos |
| `phoneNumber` | string | No| máx. 20. Dígitos, espacios, guiones y `+` opcional al inicio (6 a 20 caracteres) |
| `address` | `AddressDTO` | No| ver [AddressDTO](#addressdto) |

```json
{
  "firstName": "Juan",
  "lastName": "Pérez",
  "email": "juan@mail.com",
  "password": "Secreta#123",
  "documentType": "DNI",
  "documentNumber": "12345678",
  "phoneNumber": "+54 11 1234-5678",
  "address": {
    "street": "Av. Siempre Viva",
    "streetNumber": "742",
    "city": "Mar del Plata",
    "province": "BUENOS_AIRES",
    "postalCode": "7600"
  }
}
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `202 Accepted` (sin body) | Siempre que el body sea válido |
| `400` | Validación fallida (`errors` / `globalErrors`) |

> **Anti-enumeración:** si el email **ya existe**, también responde `202`, no se crea nada y al dueño del email le llega un aviso de "intento de registro". Así no se puede averiguar qué emails están registrados. El front tiene que mostrar siempre el mismo mensaje: *"Si los datos son correctos, te enviamos un mail para verificar tu cuenta"*.

---

### `POST /api/auth/login`

**Body**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `email` | string | Si | formato email, máx. 100 |
| `password` | string | Si | 8 a 64 caracteres |

**Respuesta `200 OK`** — `LoginResponseDTO`
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresAt": "2026-12-16T15:45:00Z",
  "account": { "...": "AccountResponseDTO" }
}
```

**Errores**

| Status | Cuándo |
|---|---|
| `400` | Validación fallida |
| `401` | Email o contraseña incorrectos, o cuenta dada de baja. Siempre el mismo mensaje: *"Email o contraseña incorrectos."* |
| `423 Locked` | Login bloqueado por repetidos intentos fallidos. |

**Bloqueo por intentos fallidos**
- Al **3er** intento fallido la cuenta se bloquea **15 minutos** (`app.auth.max-failed-attempts`, `app.auth.lockout-duration-minutes`).
- Mientras está bloqueada, el login responde `423` **aunque la contraseña sea correcta**.
- Se envía un mail avisando el bloqueo, como máximo uno cada **48 h** (`app.auth.lock-notification-throttle-hours`).
- Un login exitoso reinicia el contador.

---

### `GET /api/auth/me`
Devuelve la cuenta del usuario logueado. Es el endpoint para refrescar los datos del usuario en el front (no existe `GET /api/users/me`).

**Respuesta `200 OK`** — `AccountResponseDTO`

| Status | Cuándo |
|---|---|
| `401` | Sin token, o token inválido, vencido o invalidado |

---

### `POST /api/auth/email/verify`
Marca el email como verificado. El front recibe el token desde el link del mail (`{APP_FRONTEND_URL}/verify-email?token=...`) y lo envía acá.

**Body**
```json
{ "token": "x9Fk2...base64url" }
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Email verificado |
| `400` | Token vacío, o el token es de otro tipo. |
| `404` | El token no existe |
| `409` | El token ya se usó, o es invalido porque se pidió uno nuevo |
| `410 Gone` | El token venció (dura **24 h**) |

---

### `POST /api/auth/email/verify/request`
Reenvía el mail de verificación. Invalida los tokens de verificación anteriores.

**Body**
```json
{ "email": "juan@mail.com" }
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Siempre que el body sea válido |
| `400` | Email vacío o con formato inválido |

> **Anti-enumeración:** responde `204` aunque el email no exista o ya esté verificado. En esos casos no se envía nada.

---

### `POST /api/auth/password/forgot`
Envía el mail con el link para resetear la contraseña (`{APP_FRONTEND_URL}/reset-password?token=...`). Invalida los tokens de reset anteriores.

**Body**
```json
{ "email": "juan@mail.com" }
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Siempre que el body sea válido |
| `400` | Email vacío o con formato inválido |

> **Anti-enumeración:** responde `204` aunque el email no exista.

---

### `POST /api/auth/password/reset`
Cambia la contraseña usando el token del mail.

**Body**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `token` | string | Si| |
| `newPassword` | string | Si | [reglas de contraseña](#reglas-de-contraseña) |
| `confirmPassword` | string | Si | igual a `newPassword` |

```json
{
  "token": "x9Fk2...base64url",
  "newPassword": "Nueva#1234",
  "confirmPassword": "Nueva#1234"
}
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Contraseña cambiada |
| `400` | Validación fallida, o el token es de otro tipo |
| `404` | El token no existe |
| `409` | El token ya se usó o fue invalidado |
| `410 Gone` | El token venció (dura **1 h**) |

**Efectos**
- Cierra todas las sesiones abiertas (invalida todos los JWT).
- Reinicia el contador de intentos de `/password/change`.
- Envía un mail avisando que la contraseña cambió.

---

### `POST /api/auth/password/change`
Cambia la contraseña estando logueado.

**Body**

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `currentPassword` | string | Si | |
| `newPassword` | string | Si | [reglas de contraseña](#reglas-de-contraseña), distinta de `currentPassword` |
| `confirmPassword` | string | Si | igual a `newPassword` |

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Contraseña cambiada |
| `400` | Validación fallida, o **contraseña actual incorrecta** (error en el campo `currentPassword`, código `InvalidPassword`) |
| `401` | Sin token o token inválido |
| `429 Too Many Requests` | Se superaron los intentos permitidos |

> La contraseña actual incorrecta devuelve `400` y **no** `401` a propósito: con `401` el interceptor del front cerraría la sesión.

**Límite de intentos**
- Máximo **3** intentos fallidos dentro de una ventana de **24 h** que empieza con el primer fallo (`app.auth.password-change-max-attempts`, `app.auth.password-change-window-hours`).
- Alcanzado el límite, responde `429` **aunque la contraseña sea correcta**, hasta que pase la ventana.
- Un cambio exitoso o un reset por mail reinician el contador.
- Este límite es independiente, el usuario sigue logueado y puede usar el resto de la app.

**Efectos de un cambio exitoso**
- Cierra todas las sesiones abiertas, **incluida la actual**. El front tiene que volver a loguear.
- Envía un mail avisando que la contraseña cambió.

---

## Endpoints de `user`

### `PATCH /api/users/me`
Edición parcial del perfil. **Solo se modifican los campos enviados**: un campo ausente o en `null` no se toca.

**Body** (todos opcionales)

| Campo | Tipo | Validación |
|---|---|---|
| `firstName` | string | máx. 50 |
| `lastName` | string | máx. 50 |
| `phoneNumber` | string | igual que en el registro |
| `address` | `AddressDTO` | si se envía, va **completa** y reemplaza a la anterior |

No se pueden editar el email, el documento ni el estado. Cualquier otro campo del body se ignora.

```json
{
  "phoneNumber": "+54 223 555-1234",
  "address": {
    "street": "San Martín",
    "streetNumber": "2500",
    "city": "Mar del Plata",
    "province": "BUENOS_AIRES",
    "postalCode": "7600"
  }
}
```

**Respuestas**

| Status | Cuándo |
|---|---|
| `200 OK` | `AccountResponseDTO` con los datos actualizados |
| `400` | Validación fallida |
| `401` | Sin token o token inválido |

---

### `DELETE /api/users/me`
Baja lógica: el usuario pasa a `INACTIVE`. No se borra nada de la base.

**Respuestas**

| Status | Cuándo |
|---|---|
| `204 No Content` | Cuenta dada de baja |
| `401` | Sin token o token inválido |
| `409` | La cuenta ya estaba inactiva |

**Efectos**
- Invalida todos los JWT. El front tiene que borrar el token y redirigir.
- Un login posterior responde `401` *"Email o contraseña incorrectos."*
- Registrarse de nuevo con el mismo email responde `202`, pero no reactiva la cuenta (ver [register](#post-apiauthregister)).

---

## Formato de errores

Todas las respuestas de error usan `ProblemDetail` (`Content-Type: application/problem+json`).

**Error simple**
```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Email o contraseña incorrectos.",
  "instance": "/api/auth/login"
}
```

**Error de validación (`400`)**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "La solicitud contiene errores.",
  "instance": "/api/auth/register",
  "errors": [
    {
      "field": "email",
      "rejectedValue": "juan@",
      "code": "Email",
      "message": "El formato del email no es valido"
    },
    {
      "field": "longDocumentValid",
      "rejectedValue": false,
      "code": "AssertTrue",
      "message": "El DNI debe tener 7 u 8 digitos; el CUIT/CUIL debe tener exactamente 11"
    }
  ]
}
```

- `errors`: errores de validación. El front puede mostrarlos debajo del input usando `field`.
- Las reglas que cruzan campos llegan también en `errors`, con un `field` que **no es un input** del formulario:

  | `field` | Endpoint | Regla | Input sugerido |
  |---|---|---|---|
  | `longDocumentValid` | register | Largo del documento según el tipo | `documentNumber` |
  | `passwordsMatch` | reset, change | `confirmPassword` igual a `newPassword` | `confirmPassword` |
  | `newPasswordDifferent` | change | La nueva distinta de la actual | `newPassword` |

- `globalErrors`: reservado para validaciones a nivel de clase. Hoy ningún DTO de usuario o auth las genera.
- Cada propiedad aparece solo si tiene contenido.
- En los campos sensibles (`password`, `currentPassword`, `newPassword`, `token`) `rejectedValue` llega como `"****"`.

### Resumen de status

| Status | Significado en esta API |
|---|---|
| `400` | Body inválido, o contraseña actual incorrecta en `/password/change` |
| `401` | Sin autenticación, token inválido, o credenciales incorrectas en el login |
| `403` | Acción que requiere el email verificado |
| `404` | Token de verificación o reset inexistente |
| `409` | Token ya usado, o cuenta ya inactiva |
| `410` | Token de verificación o reset vencido |
| `423` | Login bloqueado por intentos fallidos |
| `429` | Cambio de contraseña bloqueado por intentos fallidos |
| `500` | Error inesperado o falla al enviar el mail |

---

## Links que se envían por mail

Todos usan `APP_FRONTEND_URL` como base. **El front tiene que tener estas rutas.**

| Mail | Link |
|---|---|
| Verificación de email | `/verify-email?token=...` |
| Reset de contraseña | `/reset-password?token=...` |
| Intento de registro con email existente | `/login` y `/forgot-password` |
| Aviso de cuenta bloqueada | `/forgot-password` |

---

## Configuración

| Propiedad | Valor | Descripción |
|---|---|---|
| `app.jwt.expiration-ms` | `${JWT_EXPIRATION}` | Duración del JWT |
| `app.auth.max-failed-attempts` | `3` | Intentos de login antes del bloqueo |
| `app.auth.lockout-duration-minutes` | `15` | Duración del bloqueo de login |
| `app.auth.lock-notification-throttle-hours` | `48` | Frecuencia máxima del mail de bloqueo |
| `app.auth.email-verification-token-expiration-hours` | `24` | Duración del token de verificación |
| `app.auth.password-reset-token-expiration-hours` | `1` | Duración del token de reset |
| `app.auth.password-change-max-attempts` | `3` | Intentos de cambio de contraseña |
| `app.auth.password-change-window-hours` | `24` | Ventana del límite de cambio de contraseña |

---

## Comportamientos conocidos (pendientes)

| # | Comportamiento actual | Esperado |
|---|---|---|
| 1 | DNI: se exige **exactamente 8** dígitos, pero el mensaje dice "7 u 8" | Aceptar 7 u 8 |
| 2 | Registrar un documento que ya existe responde `500` | `202` como con el email, o `409` |
| 3 | `PATCH` acepta `firstName: ""` y `lastName: ""` | Rechazar con `400` |
| 4 | `PATCH` no permite borrar el teléfono (`null` se ignora; `""` lo guarda vacío) | Definir cómo se borra |
| 5 | Un conflicto de concurrencia (`OptimisticLockingFailureException`) responde `401` *"Email o contraseña incorrectos."* | `409` |
| 6 | En los errores de validación, `confirmPassword` se devuelve sin ocultar en `rejectedValue` | Ocultarlo (`"****"`) |
| 7 | Mandar un token viejo a una ruta pública (por ejemplo, el login) responde `401` | Ignorar el token en rutas públicas, o que el front no lo mande |
| 8 | Los mails linkean a `/login`; el front usa `/sign-in` | Unificar |
| 9 | Las reglas entre campos llegan con `field` = nombre del método (`passwordsMatch`, `longDocumentValid`) | Usar validaciones a nivel de clase (`globalErrors`) o asociarlas al input real |
