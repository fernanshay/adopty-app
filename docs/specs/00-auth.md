# [00] Autenticación (login y registro)

| Campo | Valor |
|---|---|
| Estado | Borrador — **sin diseño en Figma** |
| Sprint | S2 |
| Figma | No existe. Diseñar con el mismo estilo (tarjetas blancas, botón degradado naranja). |
| Endpoints | A1, A2, U1 |

## Objetivo
Permitir crear una cuenta e iniciar sesión para obtener el token que exigen los demás endpoints.

## Elementos
- **Login:** logo, correo, contraseña (con mostrar/ocultar), botón "Ingresar", enlace "Crear cuenta".
- **Registro:** nombre completo, correo, teléfono, distrito, contraseña, confirmar contraseña, botón "Crear cuenta".
- Splash inicial que decide: si hay token guardado → Feed; si no → Login.

## Criterios de aceptación
- **AUTH_CA01** — El botón "Ingresar" está deshabilitado si el correo no es válido o la contraseña está vacía.
- **AUTH_CA02** — Con credenciales correctas, se guarda el token en DataStore y se navega al Feed sin poder volver atrás al Login.
- **AUTH_CA03** — Con 401, se muestra "Correo o contraseña incorrectos".
- **AUTH_CA04** — En registro, las contraseñas deben coincidir y tener mínimo 8 caracteres.
- **AUTH_CA05** — Todas las peticiones posteriores llevan `Authorization: Bearer <token>` (interceptor).
- **AUTH_CA06** — Si cualquier endpoint devuelve 401, se borra el token y se vuelve al Login.
- **AUTH_CA07** — "Cerrar sesión" (en Perfil) borra el token y vuelve al Login.

## Tests previstos
`LoginViewModelTest`, `RegisterViewModelTest`, `EmailValidatorTest`, `AuthInterceptorTest` (MockWebServer).

## Preguntas abiertas
- ¿El backend usa JWT con Spring Security? ¿Cuánto dura el token? ¿Hay refresh token?
- ¿Roles: ADOPTER, RESCUER, SHELTER?

## Notas de la revisión del backend (9 nov 2026)
- No hay diseño. Se propondrá en S2 con el estilo del prototipo y se mostrará antes de programar.
- Backend real: el registro es `POST /api/users` y además pide `hoursAwayPerDay`, `hasChildren`, `hasOtherPets`, `housingType`, `activityLevel` (propuesta: registro en 2 pasos: cuenta + estilo de vida). No pide distrito. El login devuelve `{tokenType, accessToken, expiresIn}`; el token dura 15 min y no hay refresh.
- Roles reales: `ADMIN`, `SHELTER`, `USER` (no `ADOPTER`/`RESCUER`).
- AUTH_CA04 coincide con el backend (mínimo 8 caracteres).
