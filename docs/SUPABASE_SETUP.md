# Configurar Supabase para RECICLASH (desde cero)

> Los nombres de los menús pueden cambiar un poco según la versión del panel de Supabase.

## 1. Crear el proyecto
1. Entra a <https://supabase.com> e inicia sesión (puedes usar tu cuenta de GitHub).
2. **New project**.
3. Elige un nombre (por ejemplo `reciclash`), escribe una **contraseña de base de datos**
   (guárdala en un lugar seguro; la app no la necesita) y la **región** más cercana a tus usuarios.
4. Espera 1–2 minutos a que el proyecto termine de crearse.

## 2. Correr la migración
1. En el menú izquierdo abre **SQL Editor → New query**.
2. Abre el archivo `supabase/migrations/001_init.sql` del proyecto, copia **todo** su contenido y pégalo.
3. Pulsa **Run**. Debe terminar con "Success. No rows returned".
4. Comprueba que se creó todo:
   - **Table Editor**: `profiles`, `scans`, `material_points`, `levels`, `daily_bonus_rules`, `app_settings`.
   - **Storage**: el bucket `scan-images` (privado).
   - **Authentication → Policies**: cada tabla aparece con "RLS enabled".

> La migración se corre **una sola vez**. Si necesitas empezar de nuevo, lo más sencillo es
> crear otro proyecto (o borrar las tablas, la vista, las funciones y el bucket antes de repetirla).

## 3. Activar el inicio de sesión con correo
1. **Authentication → Sign In / Providers → Email**: verifica que esté **habilitado** (viene así por defecto).
2. **Longitud mínima de contraseña**: ponla en **8** para que coincida con la regla de la app
   (8 caracteres con letras y números).
3. **Confirm email** (confirmar correo):
   - **Mientras pruebas: desactívalo.** Así, al registrarte, entras de inmediato.
     Además, el servicio de correo integrado de Supabase solo envía unos pocos correos por hora,
     y con varias cuentas de prueba llegarías rápido a ese límite.
   - **Antes de publicar la app: actívalo** y configura un servicio de correo propio
     (**Authentication → Emails → SMTP Settings**). Con la confirmación activa, la app muestra
     "Te enviamos un correo para confirmarla" y la persona inicia sesión después de confirmar.

## 4. Llenar el `.env`
1. En Supabase abre **Project Settings → API** (o **Data API / API Keys**).
2. Copia la **Project URL** (algo como `https://abcdefgh.supabase.co`).
3. Copia la clave **anon public** (o la **publishable key**, que empieza con `sb_publishable_`).
4. En la carpeta del proyecto, copia `.env.example` y nombra la copia `.env`. Llénala así:
   ```
   SUPABASE_URL=https://abcdefgh.supabase.co
   SUPABASE_ANON_KEY=eyJhbGciOi...   (o sb_publishable_...)
   ```
5. **Nunca** pongas la **service_role** / **secret key**: da acceso total a la base de datos
   y cualquiera podría sacarla del APK. `.env` ya está en `.gitignore`, así que no se sube a GitHub.
6. En Android Studio: **File → Sync Project with Gradle Files** y luego **Run 'app'**.
   (Los valores se copian a la app al compilar; si cambias el `.env`, vuelve a compilar.)

## 5. Cambiar puntos, niveles o bonus (sin tocar la app)
En **Table Editor**:
- `material_points`: puntos por pieza de cada material (y su nombre y orden en la app).
- `levels`: puntos mínimos de cada nivel. **Debe existir siempre un nivel con `min_points = 0`.**
- `daily_bonus_rules`: bonus del 1er, 2º, 3er… escaneo de cada día.
- `app_settings`: meta de la barra de bonus (`bonus_goal`) y zona horaria que define "el día".

Los cambios se ven la próxima vez que la app pide los datos. Los escaneos que ya existen
**conservan** los puntos con los que se guardaron; el nivel se recalcula con los umbrales nuevos.

---

# Checklist de pruebas manuales

Prepara dos correos a los que tengas acceso (o desactiva "Confirm email").

### Registro e inicio de sesión
- [ ] Registra al **Usuario A** (alumno) con nombre, nombre de usuario, carrera y grado.
      Entra directo al inicio y ves **su nombre**, "0 EXP", "Nivel 1" y "Aún no tienes escaneos".
- [ ] En **Table Editor → profiles** aparece A con los datos que escribiste.
- [ ] Intenta registrar otra cuenta con el **mismo correo** → "Este correo ya está registrado".
- [ ] Intenta registrar otra cuenta con el **mismo nombre de usuario** → "Ese nombre de usuario ya está en uso".
- [ ] Intenta registrarte con la contraseña `abc` → la app pide 8 caracteres con letras y números.
- [ ] Cierra sesión e inicia con una contraseña equivocada → "Correo o contraseña incorrectos".

### Sesión
- [ ] Inicia sesión con A, **cierra la app por completo** (quítala de recientes) y ábrela de nuevo:
      entras directo al inicio, sin volver a escribir la contraseña.
- [ ] **Cerrar sesión** (perfil → botón rojo) te lleva al login; al reabrir la app sigues en el login.
- [ ] Con el modo avión activado, intenta iniciar sesión → "Sin conexión…".

### Escaneos con el Usuario A
- [ ] Escáner → toma una foto → elige **Plástico**, cantidad **2** → "Registrar residuo".
      Ves "+20 EXP" y "+8 pts bonus" (primer escaneo del día).
- [ ] Sin foto o sin material, el botón muestra el aviso correspondiente y no guarda nada.
- [ ] Registra un **Electrónico** (+25 EXP, +4 bonus) y un **Vidrio** (+12 EXP, +2 bonus).
- [ ] El inicio muestra **57 EXP**, "Te faltan 43 EXP para el Nivel 2", bonus **14 / 100** y los 3 escaneos.
- [ ] El perfil muestra 3 escaneos totales y una fila por material.
- [ ] En Supabase: **scans** tiene 3 filas con el `user_id` de A y **Storage → scan-images** tiene
      una carpeta con el id de A y 3 fotos.

### Aislamiento entre usuarios (lo más importante)
- [ ] Cierra sesión y registra al **Usuario B**. Su inicio debe mostrar **0 EXP y ningún escaneo**:
      no aparece nada de A.
- [ ] Registra 1 escaneo con B. Su historial muestra **solo** ese escaneo.
- [ ] Vuelve a entrar con A: sigue viendo **solo sus 3** escaneos y sus 57 EXP.
- [ ] (Opcional, avanzado) En **SQL Editor** puedes comprobar que el filtro lo hace la base de datos:
      ```sql
      select user_id, count(*), sum(points) from scans group by user_id;
      ```
      Como administrador ves a los dos usuarios; desde la app cada uno solo ve su fila.

### Configuración editable
- [ ] Cambia en `material_points` los puntos de Plástico a 20, registra otro plástico con A:
      gana 20 EXP por pieza; los escaneos anteriores no cambian.
- [ ] Cambia en `levels` el nivel 2 a 50 puntos: el inicio de A ahora muestra "Nivel 2".
